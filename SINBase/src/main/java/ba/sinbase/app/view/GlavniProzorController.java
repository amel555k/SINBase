package ba.sinbase.app.view;

import ba.sinbase.app.navigacija.Navigacija;
import ba.sinbase.app.tema.ThemeManager;
import ba.sinbase.app.viewmodel.GlavniProzorViewModel;
import ba.sinbase.core.settings.RezimPrikaza;
import javafx.beans.binding.Bindings;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.Objects;

public final class GlavniProzorController {
    private final GlavniProzorViewModel viewModel;
    private final Navigacija navigacija;
    private final ThemeManager themeManager;

    @FXML
    private ImageView logo;
    @FXML
    private StackPane sadrzaj;
    @FXML
    private ToggleGroup navigacionaGrupa;

    public GlavniProzorController(
            GlavniProzorViewModel viewModel,
            Navigacija navigacija,
            ThemeManager themeManager) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
        this.navigacija = Objects.requireNonNull(navigacija, "navigacija");
        this.themeManager = Objects.requireNonNull(themeManager, "themeManager");
    }

    public void povezi(Stage stage) throws IOException {
        Objects.requireNonNull(stage).titleProperty().bind(viewModel.naslovProperty());
        Image logoDnevni = ucitajLogo("/ba/sinbase/app/branding/logo-light.png");
        Image logoNocni = ucitajLogo("/ba/sinbase/app/branding/logo-dark.png");
        logo.imageProperty().bind(Bindings.createObjectBinding(
                () -> themeManager.rezim() == RezimPrikaza.DNEVNI ? logoDnevni : logoNocni,
                themeManager.rezimProperty()));
        navigacija.povezi(sadrzaj, navigacionaGrupa);
    }

    @FXML
    private void otvoriEkran(ActionEvent dogadaj) {
        ToggleButton dugme = (ToggleButton) dogadaj.getSource();
        navigacija.otvori((String) dugme.getUserData());
    }

    private static Image ucitajLogo(String putanja) {
        URL resurs = Objects.requireNonNull(
                GlavniProzorController.class.getResource(putanja), putanja);
        return new Image(resurs.toExternalForm());
    }
}
