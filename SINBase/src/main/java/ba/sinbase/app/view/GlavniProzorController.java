package ba.sinbase.app.view;

import ba.sinbase.app.navigacija.Navigacija;
import ba.sinbase.app.tema.ThemeManager;
import ba.sinbase.app.viewmodel.GlavniProzorViewModel;
import ba.sinbase.app.viewmodel.PostavkeViewModel;
import ba.sinbase.core.settings.RezimPrikaza;
import javafx.beans.binding.Bindings;
import javafx.css.PseudoClass;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.Objects;
import java.util.ResourceBundle;

public final class GlavniProzorController {
    private static final PseudoClass NOCNI_REZIM = PseudoClass.getPseudoClass("nocni");

    private final GlavniProzorViewModel viewModel;
    private final PostavkeViewModel postavke;
    private final Navigacija navigacija;
    private final ThemeManager themeManager;
    private final ResourceBundle poruke;

    @FXML
    private ImageView logo;
    @FXML
    private StackPane sadrzaj;
    @FXML
    private Label obavijest;
    @FXML
    private ToggleGroup navigacionaGrupa;
    @FXML
    private Button promjenaRezim;

    public GlavniProzorController(
            GlavniProzorViewModel viewModel,
            PostavkeViewModel postavke,
            Navigacija navigacija,
            ThemeManager themeManager,
            ResourceBundle poruke) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
        this.postavke = Objects.requireNonNull(postavke, "postavke");
        this.navigacija = Objects.requireNonNull(navigacija, "navigacija");
        this.themeManager = Objects.requireNonNull(themeManager, "themeManager");
        this.poruke = Objects.requireNonNull(poruke, "poruke");
    }

    public void povezi(Stage stage) throws IOException {
        Objects.requireNonNull(stage).titleProperty().bind(viewModel.naslovProperty());
        Image logoDnevni = ucitajLogo("/ba/sinbase/app/branding/logo-light.png");
        Image logoNocni = ucitajLogo("/ba/sinbase/app/branding/logo-dark.png");
        logo.imageProperty().bind(Bindings.createObjectBinding(
                () -> themeManager.rezim() == RezimPrikaza.DNEVNI ? logoDnevni : logoNocni,
                themeManager.rezimProperty()));
        Tooltip opis = new Tooltip();
        promjenaRezim.setTooltip(opis);
        opis.textProperty().bind(promjenaRezim.accessibleTextProperty());
        promjenaRezim.disableProperty().bind(postavke.zauzetoProperty());
        postaviPrekidac(postavke.rezimProperty().get());
        postavke.rezimProperty().addListener((prop, prije, rezim) -> {
            themeManager.primijeni(rezim);
            postaviPrekidac(rezim);
        });
        navigacija.povezi(sadrzaj, navigacionaGrupa, new Obavijesti(obavijest));
    }

    @FXML
    private void promijeniRezim() {
        postavke.promijeniRezim();
    }

    private void postaviPrekidac(RezimPrikaza rezim) {
        boolean nocni = rezim == RezimPrikaza.NOCNI;
        promjenaRezim.pseudoClassStateChanged(NOCNI_REZIM, nocni);
        promjenaRezim.setAccessibleText(poruke.getString(
                nocni ? "meni.rezim.prebaciNaDnevni" : "meni.rezim.prebaciNaNocni"));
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
