package ba.sinbase.app.view;

import ba.sinbase.app.navigacija.Navigacija;
import ba.sinbase.app.viewmodel.ObavjestenjaViewModel;
import ba.sinbase.app.viewmodel.ObavjestenjaViewModel.StavkaObavjestenja;
import ba.sinbase.app.viewmodel.ObavjestenjaViewModel.Status;
import javafx.beans.value.ChangeListener;
import javafx.beans.binding.Bindings;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.text.MessageFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;

public final class GlavniMeniController {
    private static final DateTimeFormatter FORMAT_DATUMA =
            DateTimeFormatter.ofPattern("dd. MM. yyyy.", Locale.forLanguageTag("bs-BA"));

    private final Navigacija navigacija;
    private final ObavjestenjaViewModel viewModel;
    private final ResourceBundle poruke;

    @FXML
    private Label pragObavjestenja;
    @FXML
    private ListView<StavkaObavjestenja> listaObavjestenja;
    @FXML
    private VBox stanjeBezObavjestenja;
    @FXML
    private ProgressIndicator indikatorObavjestenja;

    public GlavniMeniController(
            Navigacija navigacija,
            ObavjestenjaViewModel viewModel,
            ResourceBundle poruke) {
        this.navigacija = Objects.requireNonNull(navigacija, "navigacija");
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
        this.poruke = Objects.requireNonNull(poruke, "poruke");
    }

    @FXML
    private void initialize() {
        listaObavjestenja.setItems(viewModel.obavjestenjaProperty().get());
        listaObavjestenja.setCellFactory(ignorisi -> new ObavjestenjeCell());
        stanjeBezObavjestenja.visibleProperty().bind(viewModel.praznoProperty());
        stanjeBezObavjestenja.managedProperty().bind(viewModel.praznoProperty());
        listaObavjestenja.visibleProperty().bind(viewModel.praznoProperty().not());
        listaObavjestenja.managedProperty().bind(viewModel.praznoProperty().not());
        indikatorObavjestenja.visibleProperty().bind(viewModel.ucitavaProperty());
        indikatorObavjestenja.managedProperty().bind(viewModel.ucitavaProperty());
        pragObavjestenja.textProperty().bind(
                Bindings.createStringBinding(
                        () -> tekstPraga(viewModel.pragProperty().get(),
                                viewModel.danasProperty().get()),
                        viewModel.pragProperty(),
                        viewModel.danasProperty()));
    }

    @FXML
    private void otvoriEkran(ActionEvent dogadaj) {
        Button dugme = (Button) dogadaj.getSource();
        navigacija.otvori((String) dugme.getUserData());
    }

    private String tekstPraga(int prag, java.time.LocalDate danas) {
        if (danas == null) {
            return poruke.getString("meni.obavjestenja.ucitavanje");
        }
        return MessageFormat.format(
                poruke.getString("meni.obavjestenja.prag"),
                prag,
                FORMAT_DATUMA.format(danas));
    }

    private final class ObavjestenjeCell extends ListCell<StavkaObavjestenja> {
        private final VBox kartica = new VBox(6.0);
        private final Label imePrezime = new Label();
        private final Label detalji = new Label();
        private final Label telefon = new Label();
        private final Button akcijaTelefon = new Button();
        private final HBox redTelefona = new HBox(8.0, telefon, akcijaTelefon);
        private StavkaObavjestenja vezanaStavka;
        private final ChangeListener<Boolean> telefonListener =
                (observable, staro, novo) -> azurirajTelefon(vezanaStavka);

        private ObavjestenjeCell() {
            kartica.getStyleClass().add("notification-card");
            imePrezime.getStyleClass().add("body-strong");
            detalji.getStyleClass().add("caption");
            telefon.getStyleClass().add("body-strong");
            akcijaTelefon.getStyleClass().add("notification-phone-action");
            akcijaTelefon.setOnAction(dogadaj -> {
                if (getItem() != null) {
                    viewModel.promijeniVidljivostTelefona(getItem());
                }
            });
            kartica.getChildren().setAll(imePrezime, detalji, redTelefona);
            setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            getStyleClass().add("notification-cell");
        }

        @Override
        protected void updateItem(StavkaObavjestenja stavka, boolean prazan) {
            super.updateItem(stavka, prazan);
            if (vezanaStavka != null) {
                vezanaStavka.telefonVidljivProperty().removeListener(telefonListener);
            }
            if (prazan || stavka == null) {
                vezanaStavka = null;
                setGraphic(null);
                return;
            }

            vezanaStavka = stavka;
            imePrezime.setText(stavka.stranka().ime() + " " + stavka.stranka().prezime());
            detalji.setText(FORMAT_DATUMA.format(stavka.stranka().krajRegistracije())
                    + " · " + tekstStatusa(stavka));
            kartica.getStyleClass().removeAll(
                    "row-expiring", "row-expiring-today", "row-expired");
            kartica.getStyleClass().add(klasaStanja(stavka.status()));
            stavka.telefonVidljivProperty().addListener(telefonListener);
            azurirajTelefon(stavka);
            setGraphic(kartica);
        }

        private void azurirajTelefon(StavkaObavjestenja stavka) {
            boolean vidljiv = stavka.telefonVidljivProperty().get();
            redTelefona.setVisible(vidljiv);
            redTelefona.setManaged(vidljiv);
            if (!vidljiv) {
                akcijaTelefon.setText(poruke.getString("meni.obavjestenja.prikaziTelefon"));
                return;
            }
            String brojTelefona = stavka.stranka().brojTelefona();
            telefon.setText(brojTelefona == null || brojTelefona.isBlank()
                    ? poruke.getString("meni.obavjestenja.telefonNedostaje")
                    : brojTelefona);
            akcijaTelefon.setText(poruke.getString("meni.obavjestenja.sakrijTelefon"));
        }

        private String tekstStatusa(StavkaObavjestenja stavka) {
            long dana = stavka.danaDoIsteka();
            String kljuc = switch (stavka.status()) {
                case DANAS -> "meni.obavjestenja.status.danas";
                case USKORO -> dana == 1
                        ? "meni.obavjestenja.status.sutra"
                        : "meni.obavjestenja.status.uskoro";
                case ISTEKLA -> dana == -1
                        ? "meni.obavjestenja.status.isteklaJedanDan"
                        : "meni.obavjestenja.status.istekla";
            };
            return dana == 0
                    ? poruke.getString(kljuc)
                    : MessageFormat.format(poruke.getString(kljuc), Math.abs(dana));
        }

        private String klasaStanja(Status status) {
            return switch (status) {
                case USKORO -> "row-expiring";
                case DANAS -> "row-expiring-today";
                case ISTEKLA -> "row-expired";
            };
        }
    }
}
