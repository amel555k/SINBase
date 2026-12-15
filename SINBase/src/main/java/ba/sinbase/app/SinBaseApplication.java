package ba.sinbase.app;

import ba.sinbase.context.SinBaseContext;
import ba.sinbase.context.SinBaseContextException;
import ba.sinbase.app.pomocne.ObradaGresaka;
import ba.sinbase.app.view.GlavniProzorController;
import ba.sinbase.app.viewmodel.GlavniProzorViewModel;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.ResourceBundle;

public final class SinBaseApplication extends Application {
    private SinBaseContext context;
    private Stage glavniProzor;

    @Override
    public void start(Stage stage) {
        glavniProzor = stage;
        try {
            context = SinBaseContext.otvori();
        } catch (SinBaseContextException greska) {
            ObradaGresaka.prikazi(greska, stage, null);
            Platform.exit();
            return;
        } catch (RuntimeException greska) {
            ObradaGresaka.prikazi(greska, stage, null);
            Platform.exit();
            return;
        }

        ResourceBundle poruke = ResourceBundle.getBundle("ba.sinbase.app.messages_bs");
        GlavniProzorViewModel viewModel = new GlavniProzorViewModel(
                poruke.getString("app.naslov"));
        FXMLLoader ucitavac = new FXMLLoader(
                SinBaseApplication.class.getResource("view/GlavniProzor.fxml"),
                poruke);
        ucitavac.setControllerFactory(tip -> {
            if (tip == GlavniProzorController.class) {
                return new GlavniProzorController(viewModel);
            }
            throw new IllegalStateException("Nepoznat FXML kontroler.");
        });

        try {
            stage.setScene(new Scene(ucitavac.load(), 1024, 720));
            GlavniProzorController kontroler = ucitavac.getController();
            kontroler.povezi(stage);
        } catch (IOException | RuntimeException greska) {
            ObradaGresaka.prikazi(greska, stage, context.dnevnik());
            Platform.exit();
            return;
        }

        stage.setMinWidth(800);
        stage.setMinHeight(600);
        stage.setOnCloseRequest(dogadaj -> {
            try {
                zatvoriKontekst();
            } catch (RuntimeException greska) {
                dogadaj.consume();
                ObradaGresaka.prikazi(greska, stage, context == null ? null : context.dnevnik());
            }
        });
        stage.show();
    }

    @Override
    public void stop() {
        if (context == null) {
            return;
        }
        try {
            zatvoriKontekst();
        } catch (RuntimeException greska) {
            ObradaGresaka.prikazi(greska, glavniProzor, context == null ? null : context.dnevnik());
        }
    }

    private void zatvoriKontekst() {
        if (context != null) {
            SinBaseContext aktivniKontekst = context;
            aktivniKontekst.close();
            context = null;
        }
    }
}
