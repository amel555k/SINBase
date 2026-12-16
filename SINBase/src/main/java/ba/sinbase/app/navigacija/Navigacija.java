package ba.sinbase.app.navigacija;

import ba.sinbase.app.pomocne.DijalogPotvrde;
import ba.sinbase.app.view.EkranModulaController;
import ba.sinbase.app.view.EvidencijaController;
import ba.sinbase.app.view.GlavniMeniController;
import ba.sinbase.app.view.Obavijesti;
import ba.sinbase.app.view.PostavkeController;
import ba.sinbase.app.tema.ThemeManager;
import ba.sinbase.app.viewmodel.EvidencijaViewModel;
import ba.sinbase.app.viewmodel.ObavjestenjaViewModel;
import ba.sinbase.app.viewmodel.PostavkeViewModel;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.ResourceBundle;

public final class Navigacija {
    private static final String PUTANJA_POGLEDA = "/ba/sinbase/app/view/";

    private final ResourceBundle poruke;
    private final ObavjestenjaViewModel obavjestenjaViewModel;
    private final EvidencijaViewModel evidencijaViewModel;
    private final ThemeManager themeManager;
    private final PostavkeViewModel postavkeViewModel;
    private final Map<Ekran, Parent> prikazi = new EnumMap<>(Ekran.class);
    private StackPane sadrzaj;
    private ToggleGroup grupaNavigacije;
    private Obavijesti obavijesti;
    private Ekran trenutniEkran;

    public Navigacija(
            ResourceBundle poruke,
            ObavjestenjaViewModel obavjestenjaViewModel,
            EvidencijaViewModel evidencijaViewModel,
            PostavkeViewModel postavkeViewModel,
            ThemeManager themeManager) {
        this.poruke = Objects.requireNonNull(poruke, "poruke");
        this.obavjestenjaViewModel =
                Objects.requireNonNull(obavjestenjaViewModel, "obavjestenjaViewModel");
        this.evidencijaViewModel =
                Objects.requireNonNull(evidencijaViewModel, "evidencijaViewModel");
        this.postavkeViewModel = Objects.requireNonNull(postavkeViewModel, "postavkeViewModel");
        this.themeManager = Objects.requireNonNull(themeManager, "themeManager");
    }

    public void povezi(StackPane sadrzaj, ToggleGroup grupaNavigacije, Obavijesti obavijesti)
            throws IOException {
        this.obavijesti = Objects.requireNonNull(obavijesti, "obavijesti");
        this.sadrzaj = Objects.requireNonNull(sadrzaj, "sadrzaj");
        this.grupaNavigacije = Objects.requireNonNull(grupaNavigacije, "grupaNavigacije");
        for (Ekran ekran : Ekran.values()) {
            Parent prikaz = switch (ekran) {
                case GLAVNI_MENI -> ucitajGlavniMeni();
                case EVIDENCIJA -> ucitajEvidenciju();
                case POSTAVKE -> ucitajPostavke();
                default -> ucitajEkranModula(ekran);
            };
            prikazi.put(ekran, prikaz);
        }
        obavjestenjaViewModel.pokreni();
        otvori(Ekran.GLAVNI_MENI);
    }

    public void otvori(String odrediste) {
        otvori(Ekran.valueOf(Objects.requireNonNull(odrediste, "odrediste")));
    }

    public void otvori(Ekran odrediste) {
        Ekran ekran = Objects.requireNonNull(odrediste, "odrediste");
        if (trenutniEkran == ekran) {
            oznaciEkran(ekran);
            return;
        }
        if (trenutniEkran == Ekran.EVIDENCIJA) {
            oznaciEkran(trenutniEkran);
            if (!dozvoliIzlazakIzEvidencije()) {
                return;
            }
            evidencijaViewModel.odbaciPromjene();
        }
        Parent prikaz = Objects.requireNonNull(prikazi.get(ekran), ekran.name());
        sadrzaj.getChildren().setAll(prikaz);
        if (ekran == Ekran.EVIDENCIJA) {
            obavjestenjaViewModel.osvjezi();
            evidencijaViewModel.ucitaj();
        }
        if (ekran == Ekran.GLAVNI_MENI && trenutniEkran != Ekran.GLAVNI_MENI) {
            obavjestenjaViewModel.osvjezi();
        }
        if (ekran == Ekran.POSTAVKE) {
            postavkeViewModel.ucitaj();
        }
        trenutniEkran = ekran;
        oznaciEkran(ekran);
    }

    public boolean dozvoliZatvaranje() {
        return !postavkeViewModel.zauzetoProperty().get() && dozvoliIzlazakIzEvidencije();
    }

    private boolean dozvoliIzlazakIzEvidencije() {
        if (evidencijaViewModel.cuvaProperty().get()) {
            return false;
        }
        return !evidencijaViewModel.imaNesacuvanihIzmjena() || DijalogPotvrde.prikazi(
                sadrzaj.getScene().getWindow(), themeManager, poruke,
                "evidencija.izlaz.naslov", "evidencija.izlaz.opis", "evidencija.odbaci", null);
    }

    private void oznaciEkran(Ekran ekran) {
        for (Toggle toggle : grupaNavigacije.getToggles()) {
            if (ekran.name().equals(toggle.getUserData())) {
                grupaNavigacije.selectToggle(toggle);
                break;
            }
        }
    }

    private Parent ucitajGlavniMeni() throws IOException {
        FXMLLoader ucitavac = new FXMLLoader(
                Navigacija.class.getResource(PUTANJA_POGLEDA + "GlavniMeni.fxml"), poruke);
        ucitavac.setControllerFactory(tip -> {
            if (tip == GlavniMeniController.class) {
                return new GlavniMeniController(this, obavjestenjaViewModel, poruke);
            }
            throw new IllegalStateException();
        });
        return ucitavac.load();
    }

    private Parent ucitajEvidenciju() throws IOException {
        FXMLLoader ucitavac = new FXMLLoader(
                Navigacija.class.getResource(PUTANJA_POGLEDA + "EvidencijaView.fxml"), poruke);
        ucitavac.setControllerFactory(tip -> {
            if (tip == EvidencijaController.class) {
                return new EvidencijaController(evidencijaViewModel, poruke, themeManager, obavijesti);
            }
            throw new IllegalStateException();
        });
        return ucitavac.load();
    }

    private Parent ucitajPostavke() throws IOException {
        FXMLLoader ucitavac = new FXMLLoader(
                Navigacija.class.getResource(PUTANJA_POGLEDA + "PostavkeView.fxml"), poruke);
        ucitavac.setControllerFactory(
                tip -> new PostavkeController(postavkeViewModel, themeManager, poruke, obavijesti));
        return ucitavac.load();
    }

    private Parent ucitajEkranModula(Ekran ekran) throws IOException {
        FXMLLoader ucitavac = new FXMLLoader(
                Navigacija.class.getResource(PUTANJA_POGLEDA + "EkranModula.fxml"), poruke);
        ucitavac.setControllerFactory(tip -> {
            if (tip == EkranModulaController.class) {
                return new EkranModulaController(
                        this,
                        poruke.getString(ekran.naslovPoruke),
                        poruke.getString(ekran.opisPoruke));
            }
            throw new IllegalStateException();
        });
        return ucitavac.load();
    }

    public enum Ekran {
        GLAVNI_MENI("", ""),
        KALKULATOR("meni.kalkulator.naslov", "meni.kalkulator.privremeno"),
        OBRASCI("meni.obrasci.naslov", "meni.obrasci.privremeno"),
        EVIDENCIJA("meni.evidencija.naslov", "meni.evidencija.privremeno"),
        POSTAVKE("meni.postavke.naslov", "");

        private final String naslovPoruke;
        private final String opisPoruke;

        Ekran(String naslovPoruke, String opisPoruke) {
            this.naslovPoruke = naslovPoruke;
            this.opisPoruke = opisPoruke;
        }
    }
}
