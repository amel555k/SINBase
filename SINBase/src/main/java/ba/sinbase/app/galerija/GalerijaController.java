package ba.sinbase.app.galerija;

import ba.sinbase.app.tema.ThemeManager;
import ba.sinbase.core.settings.RezimPrikaza;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.util.List;
import java.util.Objects;
import java.util.ResourceBundle;

public final class GalerijaController {
    private final GalerijaViewModel viewModel;
    private final ThemeManager themeManager;
    private final ResourceBundle poruke;
    private boolean sinhronizacijaRezim;

    @FXML
    private ScrollPane korijenskiPrikaz;
    @FXML
    private ComboBox<RezimPrikaza> izborRezima;
    @FXML
    private ProgressIndicator indikatorCuvanja;
    @FXML
    private TextField poljeHover;
    @FXML
    private TextField poljeFokus;
    @FXML
    private TextField poljeGreska;
    @FXML
    private ComboBox<String> uzorakCombo;
    @FXML
    private ComboBox<String> uzorakComboHover;
    @FXML
    private ComboBox<String> uzorakComboFokus;
    @FXML
    private ComboBox<String> uzorakComboOnemogucen;
    @FXML
    private ComboBox<String> uzorakComboGreska;
    @FXML
    private DatePicker uzorakDatum;
    @FXML
    private DatePicker uzorakDatumHover;
    @FXML
    private DatePicker uzorakDatumFokus;
    @FXML
    private DatePicker uzorakDatumOnemogucen;
    @FXML
    private DatePicker uzorakDatumGreska;
    @FXML
    private TableView<RedGalerije> tabela;
    @FXML
    private TableColumn<RedGalerije, String> kolonaPrimjer;
    @FXML
    private TableColumn<RedGalerije, String> kolonaStanje;
    @FXML
    private Button primarnoHover;
    @FXML
    private Button primarnoFokus;
    @FXML
    private Button primarnoOnemoguceno;
    @FXML
    private Button sekundarnoHover;
    @FXML
    private Button sekundarnoFokus;
    @FXML
    private Button sekundarnoOnemoguceno;
    @FXML
    private Button opasnoHover;
    @FXML
    private Button opasnoFokus;
    @FXML
    private Button opasnoOnemoguceno;
    @FXML
    private VBox plocicaHover;
    @FXML
    private VBox plocicaFokus;
    @FXML
    private VBox plocicaOnemogucena;

    public GalerijaController(
            GalerijaViewModel viewModel,
            ThemeManager themeManager,
            ResourceBundle poruke) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
        this.themeManager = Objects.requireNonNull(themeManager, "themeManager");
        this.poruke = Objects.requireNonNull(poruke, "poruke");
    }

    @FXML
    private void initialize() {
        postaviIzborRezima();
        postaviUzorakKontrola();
        postaviTabelu();
        postaviStanja();
    }

    public void povezi(Stage stage) {
        stage.setTitle(poruke.getString("app.naslov")
                + " · " + poruke.getString("galerija.naslov"));
        korijenskiPrikaz.setFocusTraversable(true);
        stage.setOnShown(dogadaj -> Platform.runLater(() -> {
            korijenskiPrikaz.requestFocus();
            korijenskiPrikaz.setVvalue(0);
        }));
    }

    @FXML
    private void prikaziDijalog() {
        Dialog<ButtonType> dijalog = new Dialog<>();
        dijalog.setTitle(poruke.getString("galerija.dijalozi"));
        dijalog.setHeaderText(poruke.getString("galerija.dijalogNaslov"));
        dijalog.getDialogPane().setContentText(poruke.getString("galerija.dijalogTekst"));

        ButtonType odustani = new ButtonType(
                poruke.getString("galerija.dijalogOdustani"), ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType potvrdi = new ButtonType(
                poruke.getString("galerija.dijalogPotvrdi"), ButtonBar.ButtonData.OK_DONE);
        dijalog.getDialogPane().getButtonTypes().addAll(odustani, potvrdi);
        postaviKlase(dijalog.getDialogPane().lookupButton(odustani), "button-secondary");
        postaviKlase(dijalog.getDialogPane().lookupButton(potvrdi), "button-primary");
        themeManager.registruj(dijalog);
        dijalog.showAndWait();
    }

    private void postaviIzborRezima() {
        izborRezima.setItems(FXCollections.observableArrayList(RezimPrikaza.values()));
        izborRezima.setConverter(new StringConverter<>() {
            @Override
            public String toString(RezimPrikaza rezim) {
                if (rezim == null) {
                    return "";
                }
                return poruke.getString(rezim == RezimPrikaza.DNEVNI
                        ? "galerija.rezim.dnevni" : "galerija.rezim.nocni");
            }

            @Override
            public RezimPrikaza fromString(String tekst) {
                if (poruke.getString("galerija.rezim.dnevni").equals(tekst)) {
                    return RezimPrikaza.DNEVNI;
                }
                if (poruke.getString("galerija.rezim.nocni").equals(tekst)) {
                    return RezimPrikaza.NOCNI;
                }
                return null;
            }
        });
        izborRezima.setValue(viewModel.rezimPrikazaProperty().get());
        izborRezima.disableProperty().bind(viewModel.cuvanjeProperty());
        indikatorCuvanja.visibleProperty().bind(viewModel.cuvanjeProperty());
        indikatorCuvanja.managedProperty().bind(viewModel.cuvanjeProperty());

        viewModel.rezimPrikazaProperty().addListener((observable, staro, novo) -> {
            sinhronizacijaRezim = true;
            izborRezima.setValue(novo);
            sinhronizacijaRezim = false;
        });
        izborRezima.valueProperty().addListener((observable, staro, novo) -> {
            if (!sinhronizacijaRezim && novo != null) {
                viewModel.promijeniRezim(novo);
            }
        });
    }

    private void postaviUzorakKontrola() {
        poljeHover.getStyleClass().add("demo-hover");
        poljeFokus.getStyleClass().add("demo-focus");
        poljeGreska.getStyleClass().add("input-error");
        List<String> opcije = List.of(
                poruke.getString("galerija.opcijaA"),
                poruke.getString("galerija.opcijaB"));
        for (ComboBox<String> comboBox : List.of(
                uzorakCombo,
                uzorakComboHover,
                uzorakComboFokus,
                uzorakComboOnemogucen,
                uzorakComboGreska)) {
            comboBox.setItems(FXCollections.observableArrayList(opcije));
            comboBox.setValue(opcije.get(0));
        }
        uzorakComboHover.getStyleClass().add("demo-hover");
        uzorakComboFokus.getStyleClass().add("demo-focus");
        uzorakComboGreska.getStyleClass().add("input-error");
        uzorakDatumHover.getStyleClass().add("demo-hover");
        uzorakDatumFokus.getStyleClass().add("demo-focus");
        uzorakDatumGreska.getStyleClass().add("input-error");
    }

    private void postaviTabelu() {
        kolonaPrimjer.setCellValueFactory(red -> red.getValue().primjerProperty());
        kolonaStanje.setCellValueFactory(red -> red.getValue().stanjeProperty());
        tabela.setItems(FXCollections.observableArrayList(
                new RedGalerije(poruke.getString("galerija.tabela.zapisA"),
                        poruke.getString("galerija.tabela.aktivna"), Stanje.AKTIVNA),
                new RedGalerije(poruke.getString("galerija.tabela.zapisB"),
                        poruke.getString("galerija.tabela.uskoro"), Stanje.USKORO),
                new RedGalerije(poruke.getString("galerija.tabela.zapisC"),
                        poruke.getString("galerija.tabela.danas"), Stanje.DANAS),
                new RedGalerije(poruke.getString("galerija.tabela.zapisD"),
                        poruke.getString("galerija.tabela.istekla"), Stanje.ISTEKLA)));
        tabela.setRowFactory(ignorisi -> new TableRow<>() {
            @Override
            protected void updateItem(RedGalerije red, boolean prazan) {
                super.updateItem(red, prazan);
                getStyleClass().removeAll("row-expiring", "row-expiring-today", "row-expired");
                if (!prazan && red != null) {
                    switch (red.stanje()) {
                        case USKORO -> getStyleClass().add("row-expiring");
                        case DANAS -> getStyleClass().add("row-expiring-today");
                        case ISTEKLA -> getStyleClass().add("row-expired");
                        case AKTIVNA -> {
                        }
                    }
                }
            }
        });
    }

    private void postaviStanja() {
        postaviKlase(primarnoHover, "demo-hover");
        postaviKlase(primarnoFokus, "demo-focus");
        primarnoOnemoguceno.setDisable(true);
        postaviKlase(sekundarnoHover, "demo-hover");
        postaviKlase(sekundarnoFokus, "demo-focus");
        sekundarnoOnemoguceno.setDisable(true);
        postaviKlase(opasnoHover, "demo-hover");
        postaviKlase(opasnoFokus, "demo-focus");
        opasnoOnemoguceno.setDisable(true);
        postaviKlase(plocicaHover, "demo-hover");
        postaviKlase(plocicaFokus, "demo-focus");
        postaviKlase(plocicaOnemogucena, "demo-disabled");
        plocicaOnemogucena.setFocusTraversable(false);
    }

    private static void postaviKlase(Node node, String... klase) {
        node.getStyleClass().addAll(List.of(klase));
    }

    private static final class RedGalerije {
        private final ReadOnlyStringWrapper primjer;
        private final ReadOnlyStringWrapper stanjeTekst;
        private final Stanje stanje;

        private RedGalerije(String primjer, String stanjeTekst, Stanje stanje) {
            this.primjer = new ReadOnlyStringWrapper(primjer);
            this.stanjeTekst = new ReadOnlyStringWrapper(stanjeTekst);
            this.stanje = stanje;
        }

        private ReadOnlyStringProperty primjerProperty() {
            return primjer.getReadOnlyProperty();
        }

        private ReadOnlyStringProperty stanjeProperty() {
            return stanjeTekst.getReadOnlyProperty();
        }

        private Stanje stanje() {
            return stanje;
        }
    }

    private enum Stanje {
        AKTIVNA,
        USKORO,
        DANAS,
        ISTEKLA
    }
}
