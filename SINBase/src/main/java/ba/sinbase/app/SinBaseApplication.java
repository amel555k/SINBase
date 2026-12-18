package ba.sinbase.app;

import ba.sinbase.app.galerija.GalerijaController;
import ba.sinbase.app.galerija.GalerijaViewModel;
import ba.sinbase.app.navigacija.Navigacija;
import ba.sinbase.app.pomocne.ObradaGresaka;
import ba.sinbase.app.tema.ThemeManager;
import ba.sinbase.app.view.GlavniProzorController;
import ba.sinbase.app.viewmodel.GlavniProzorViewModel;
import ba.sinbase.app.viewmodel.KalkulatorViewModel;
import ba.sinbase.app.viewmodel.EvidencijaViewModel;
import ba.sinbase.app.viewmodel.ObavjestenjaViewModel;
import ba.sinbase.app.viewmodel.ObrasciViewModel;
import ba.sinbase.app.viewmodel.PostavkeViewModel;
import ba.sinbase.app.viewmodel.RezervneKopijeViewModel;
import ba.sinbase.context.SinBaseContext;
import ba.sinbase.context.SinBaseContextException;
import ba.sinbase.core.settings.Postavke;
import ba.sinbase.core.settings.RezimPrikaza;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.Clock;
import java.util.ResourceBundle;

public final class SinBaseApplication extends Application {
    private SinBaseContext context;
    private Stage glavniProzor;
    private ThemeManager themeManager;
    private GalerijaViewModel galerijaViewModel;
    private ObavjestenjaViewModel obavjestenjaViewModel;
    private EvidencijaViewModel evidencijaViewModel;

    @Override
    public void start(Stage stage) {
        glavniProzor = stage;
        try {
            context = SinBaseContext.otvori();
            themeManager = new ThemeManager(RezimPrikaza.DNEVNI);
        } catch (SinBaseContextException greska) {
            ObradaGresaka.prikazi(greska, stage, null);
            Platform.exit();
            return;
        } catch (RuntimeException greska) {
            ObradaGresaka.prikazi(
                    greska, stage, context == null ? null : context.dnevnik(), themeManager);
            Platform.exit();
            return;
        }

        Task<Postavke> ucitavanjePostavki = new Task<>() {
            @Override
            protected Postavke call() {
                return context.postavke().ucitajPostavke();
            }
        };
        ucitavanjePostavki.setOnSucceeded(dogadaj -> {
            themeManager.primijeni(ucitavanjePostavki.getValue().rezimPrikaza());
            try {
                prikaziProzor(stage, ucitavanjePostavki.getValue());
            } catch (IOException | RuntimeException greska) {
                prikaziGresku(greska, stage);
                Platform.exit();
            }
        });
        ucitavanjePostavki.setOnFailed(dogadaj -> {
            prikaziGresku(ucitavanjePostavki.getException(), stage);
            Platform.exit();
        });
        Thread radnik = new Thread(ucitavanjePostavki, "sinbase-ucitavanje-postavki");
        radnik.setDaemon(true);
        radnik.start();
    }

    @Override
    public void stop() {
        if (context == null) {
            return;
        }
        try {
            zatvoriKontekst();
        } catch (RuntimeException greska) {
            prikaziGresku(greska, glavniProzor);
        }
    }

    private void prikaziProzor(Stage stage, Postavke postavke) throws IOException {
        ResourceBundle poruke = ResourceBundle.getBundle("ba.sinbase.app.messages_bs");
        FXMLLoader ucitavac;
        Navigacija navigacija;
        RezervneKopijeViewModel rezervneKopije;
        if (galerijaJeOmogucena()) {
            navigacija = null;
            rezervneKopije = null;
            galerijaViewModel = new GalerijaViewModel(
                    context.postavke(),
                    themeManager,
                    postavke,
                    greska -> prikaziGresku(greska, stage));
            ucitavac = new FXMLLoader(
                    SinBaseApplication.class.getResource("galerija/GalerijaView.fxml"), poruke);
            ucitavac.setControllerFactory(tip -> {
                if (tip == GalerijaController.class) {
                    return new GalerijaController(galerijaViewModel, themeManager, poruke);
                }
                throw new IllegalStateException();
            });
        } else {
            rezervneKopije = new RezervneKopijeViewModel(
                    context.rezervneKopije(), context.dnevnik()::evidentirajGresku);
            obavjestenjaViewModel = new ObavjestenjaViewModel(
                    context.obavjestenja(),
                    context.evidencija(),
                    context.postavke(),
                    Clock.systemDefaultZone(),
                    rezervneKopije.zauzetoProperty()::get,
                    greska -> prikaziGresku(greska, stage));
            evidencijaViewModel = new EvidencijaViewModel(
                    context.evidencija(),
                    obavjestenjaViewModel,
                    poruke,
                    rezervneKopije.zauzetoProperty()::get,
                    greska -> prikaziGresku(greska, stage));
            PostavkeViewModel postavkeViewModel = new PostavkeViewModel(
                    context.postavke(), postavke, greska -> prikaziGresku(greska, stage),
                    obavjestenjaViewModel::osvjezi);
            rezervneKopije.ishodProperty().addListener((prop, prethodni, ishod) -> {
                if (ishod != null && ishod.bazaZamijenjena()) {
                    postavkeViewModel.ponovoUcitaj();
                    evidencijaViewModel.ponovoUcitaj();
                    obavjestenjaViewModel.osvjezi();
                }
            });
            ObrasciViewModel obrasciViewModel = new ObrasciViewModel(
                    context.obrasci(), greska -> prikaziGresku(greska, stage));
            KalkulatorViewModel kalkulatorViewModel = new KalkulatorViewModel(context.kalkulator(), context.ponude());
            navigacija = new Navigacija(poruke, obavjestenjaViewModel, evidencijaViewModel,
                    obrasciViewModel, kalkulatorViewModel, postavkeViewModel, rezervneKopije, themeManager);
            GlavniProzorViewModel viewModel = new GlavniProzorViewModel(
                    poruke.getString("app.naslov"));
            ucitavac = new FXMLLoader(
                    SinBaseApplication.class.getResource("view/GlavniProzor.fxml"), poruke);
            ucitavac.setControllerFactory(tip -> {
                if (tip == GlavniProzorController.class) {
                    return new GlavniProzorController(viewModel, postavkeViewModel, navigacija, themeManager, poruke);
                }
                throw new IllegalStateException();
            });
        }

        Scene scena = new Scene(ucitavac.load(), 1366, 768);
        themeManager.registruj(scena);
        if (rezervneKopije != null) {
            scena.getRoot().disableProperty().bind(rezervneKopije.zauzetoProperty());
        }
        stage.setScene(scena);
        stage.setMinWidth(960);
        stage.setMinHeight(700);
        if (galerijaJeOmogucena()) {
            ucitavac.<GalerijaController>getController().povezi(stage);
        } else {
            ucitavac.<GlavniProzorController>getController().povezi(stage);
        }
        stage.setOnCloseRequest(dogadaj -> {
            if (galerijaViewModel != null && galerijaViewModel.cuvanjeProperty().get()) {
                dogadaj.consume();
                return;
            }
            if (navigacija != null && !navigacija.dozvoliZatvaranje()) {
                dogadaj.consume();
                return;
            }
            try {
                zatvoriKontekst();
            } catch (RuntimeException greska) {
                dogadaj.consume();
                prikaziGresku(greska, stage);
            }
        });
        stage.show();
    }

    private void prikaziGresku(Throwable greska, Stage vlasnik) {
        ObradaGresaka.prikazi(
                greska,
                vlasnik,
                context == null ? null : context.dnevnik(),
                themeManager);
    }

    private void zatvoriKontekst() {
        if (evidencijaViewModel != null) {
            evidencijaViewModel.close();
            evidencijaViewModel = null;
        }
        if (obavjestenjaViewModel != null) {
            obavjestenjaViewModel.close();
            obavjestenjaViewModel = null;
        }
        if (context != null) {
            SinBaseContext aktivniKontekst = context;
            aktivniKontekst.close();
            context = null;
        }
    }

    private static boolean galerijaJeOmogucena() {
        return Boolean.getBoolean("sinbase.dev")
                && Boolean.getBoolean("sinbase.ui.gallery");
    }
}
