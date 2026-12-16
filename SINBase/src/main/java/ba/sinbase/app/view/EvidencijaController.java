package ba.sinbase.app.view;

import ba.sinbase.app.pomocne.FormatiranjeDatuma;
import ba.sinbase.app.pomocne.FormatiranjeNovca;
import ba.sinbase.app.viewmodel.EvidencijaViewModel;
import ba.sinbase.app.viewmodel.ObavjestenjaViewModel.Status;
import ba.sinbase.core.domain.PoljeSortiranjaStranaka;
import ba.sinbase.core.domain.SmjerSortiranja;
import ba.sinbase.core.domain.Stranka;
import javafx.animation.PauseTransition;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.text.MessageFormat;
import java.time.LocalDate;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.function.Function;

public final class EvidencijaController {
    private static final String[] STILOVI_STATUSA = {
            "row-expiring",
            "row-expiring-today",
            "row-expired"
    };

    private final EvidencijaViewModel viewModel;
    private final ResourceBundle poruke;
    private final PauseTransition odgodaPretrage = new PauseTransition(Duration.millis(250));

    @FXML
    private TableView<Stranka> tabela;
    @FXML
    private TableColumn<Stranka, String> brojPoliseKolona;
    @FXML
    private TableColumn<Stranka, String> imeKolona;
    @FXML
    private TableColumn<Stranka, String> prezimeKolona;
    @FXML
    private TableColumn<Stranka, String> telefonKolona;
    @FXML
    private TableColumn<Stranka, String> kucaKolona;
    @FXML
    private TableColumn<Stranka, String> vrstaVozilaKolona;
    @FXML
    private TableColumn<Stranka, String> imeVozilaKolona;
    @FXML
    private TableColumn<Stranka, String> pocetakKolona;
    @FXML
    private TableColumn<Stranka, String> krajKolona;
    @FXML
    private TableColumn<Stranka, String> cijenaKolona;
    @FXML
    private TableColumn<Stranka, String> napomenaKolona;
    @FXML
    private TextField pretraga;
    @FXML
    private Button urediDugme;
    @FXML
    private Button uvidDugme;
    @FXML
    private Button obrisiDugme;
    @FXML
    private Button sacuvajDugme;
    @FXML
    private Button ocistiPretraguDugme;
    @FXML
    private VBox praznaEvidencija;
    @FXML
    private VBox nemaRezultata;
    @FXML
    private HBox ucitavanje;
    @FXML
    private ProgressIndicator indikatorUcitavanja;
    @FXML
    private Label brojZapisa;
    @FXML
    private Label odabir;
    @FXML
    private Label prag;

    public EvidencijaController(EvidencijaViewModel viewModel, ResourceBundle poruke) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
        this.poruke = Objects.requireNonNull(poruke, "poruke");
    }

    @FXML
    private void initialize() {
        poveziKolone();
        postaviSortiranje();
        tabela.itemsProperty().bind(viewModel.strankeProperty());
        tabela.setRowFactory(ignored -> new TableRow<>() {
            @Override
            protected void updateItem(Stranka stranka, boolean prazan) {
                super.updateItem(stranka, prazan);
                getStyleClass().removeAll(STILOVI_STATUSA);
                if (!prazan && stranka != null) {
                    String stil = stilReda(viewModel.statusZa(stranka));
                    if (stil != null) {
                        getStyleClass().add(stil);
                    }
                }
            }
        });
        viewModel.statusVerzijaProperty().addListener(
                (observable, prethodna, nova) -> tabela.refresh());
        veziVidljivost(praznaEvidencija, viewModel.praznaEvidencijaProperty());
        veziVidljivost(nemaRezultata, viewModel.nemaRezultataProperty());
        var tabelaVidljiva = Bindings.createBooleanBinding(
                () -> viewModel.ucitanoProperty().get()
                        && !viewModel.praznaEvidencijaProperty().get()
                        && !viewModel.nemaRezultataProperty().get(),
                viewModel.ucitanoProperty(),
                viewModel.praznaEvidencijaProperty(),
                viewModel.nemaRezultataProperty());
        tabela.visibleProperty().bind(tabelaVidljiva);
        tabela.managedProperty().bind(tabelaVidljiva);
        ucitavanje.visibleProperty().bind(viewModel.ucitavaProperty());
        ucitavanje.managedProperty().bind(viewModel.ucitavaProperty());
        indikatorUcitavanja.progressProperty().bind(
                Bindings.when(viewModel.ucitavaProperty()).then(-1.0).otherwise(0.0));
        urediDugme.disableProperty().bind(
                tabela.getSelectionModel().selectedItemProperty().isNull());
        uvidDugme.disableProperty().bind(
                tabela.getSelectionModel().selectedItemProperty().isNull());
        obrisiDugme.disableProperty().bind(
                tabela.getSelectionModel().selectedItemProperty().isNull());
        sacuvajDugme.setDisable(true);
        ocistiPretraguDugme.disableProperty().bind(pretraga.textProperty().isEmpty());
        pretraga.setText(viewModel.izrazPretrage());
        pretraga.textProperty().addListener((observable, prethodna, nova) -> {
            odgodaPretrage.setOnFinished(dogadaj -> viewModel.pretrazi(nova));
            odgodaPretrage.playFromStart();
        });
        tabela.getItems().addListener((ListChangeListener<Stranka>) promjena -> osvjeziBrojeve());
        tabela.getSelectionModel().selectedItemProperty().addListener(
                (observable, prethodni, novi) -> osvjeziBrojeve());
        viewModel.pragProperty().addListener((observable, prethodni, novi) -> osvjeziPrag());
        viewModel.danasProperty().addListener((observable, prethodni, novi) -> osvjeziPrag());
        osvjeziBrojeve();
        osvjeziPrag();
    }

    @FXML
    private void ocistiPretragu() {
        pretraga.clear();
    }

    private void poveziKolone() {
        poveziKolonu(brojPoliseKolona, Stranka::brojPolise, PoljeSortiranjaStranaka.BROJ_POLISE);
        poveziKolonu(imeKolona, Stranka::ime, PoljeSortiranjaStranaka.IME);
        poveziKolonu(prezimeKolona, Stranka::prezime, PoljeSortiranjaStranaka.PREZIME);
        poveziKolonu(telefonKolona, stranka -> vrijednost(stranka.brojTelefona()),
                PoljeSortiranjaStranaka.BROJ_TELEFONA);
        poveziKolonu(kucaKolona, stranka -> viewModel.nazivKuce(stranka.osiguravajucaKuca()),
                PoljeSortiranjaStranaka.OSIGURAVAJUCA_KUCA);
        poveziKolonu(vrstaVozilaKolona, stranka -> viewModel.nazivVrsteVozila(stranka.vrstaVozila()),
                PoljeSortiranjaStranaka.VRSTA_VOZILA);
        poveziKolonu(imeVozilaKolona, Stranka::imeVozila, PoljeSortiranjaStranaka.IME_VOZILA);
        poveziKolonu(pocetakKolona,
                stranka -> FormatiranjeDatuma.formatiraj(stranka.pocetakRegistracije()),
                PoljeSortiranjaStranaka.POCETAK_REGISTRACIJE);
        poveziKolonu(krajKolona,
                stranka -> FormatiranjeDatuma.formatiraj(stranka.krajRegistracije()),
                PoljeSortiranjaStranaka.KRAJ_REGISTRACIJE);
        poveziKolonu(cijenaKolona,
                stranka -> FormatiranjeNovca.formatiraj(stranka.cijenaRegistracije()),
                PoljeSortiranjaStranaka.CIJENA_REGISTRACIJE);
        poveziKolonu(napomenaKolona, stranka -> vrijednost(stranka.napomena()),
                PoljeSortiranjaStranaka.NAPOMENA);
    }

    private void poveziKolonu(
            TableColumn<Stranka, String> kolona,
            Function<Stranka, String> vrijednost,
            PoljeSortiranjaStranaka polje) {
        kolona.setCellValueFactory(red ->
                new ReadOnlyStringWrapper(vrijednost.apply(red.getValue())));
        kolona.setUserData(polje);
    }

    private void postaviSortiranje() {
        prezimeKolona.setSortType(TableColumn.SortType.ASCENDING);
        tabela.getSortOrder().setAll(prezimeKolona);
        tabela.setSortPolicy(pogled -> {
            if (pogled.getSortOrder().isEmpty()) {
                return true;
            }
            TableColumn<Stranka, ?> kolona = pogled.getSortOrder().getFirst();
            if (!(kolona.getUserData() instanceof PoljeSortiranjaStranaka polje)) {
                return false;
            }
            SmjerSortiranja smjer = kolona.getSortType() == TableColumn.SortType.ASCENDING
                    ? SmjerSortiranja.RASTUCE
                    : SmjerSortiranja.OPADAJUCE;
            viewModel.sortiraj(polje, smjer);
            return true;
        });
    }

    private void osvjeziBrojeve() {
        brojZapisa.setText(MessageFormat.format(
                poruke.getString("evidencija.brojZapisa"),
                viewModel.brojRezultataProperty().get()));
        Stranka odabrana = tabela.getSelectionModel().getSelectedItem();
        odabir.setText(odabrana == null
                ? poruke.getString("evidencija.bezOdabira")
                : MessageFormat.format(
                        poruke.getString("evidencija.odabrana"),
                        odabrana.brojPolise()));
    }

    private void osvjeziPrag() {
        LocalDate danas = viewModel.danasProperty().get();
        Object[] argumenti = danas == null
                ? new Object[]{viewModel.pragProperty().get(), poruke.getString("evidencija.datum.ucitava")}
                : new Object[]{
                        viewModel.pragProperty().get(),
                        FormatiranjeDatuma.formatiraj(danas)};
        prag.setText(MessageFormat.format(poruke.getString("evidencija.prag"), argumenti));
    }

    private static void veziVidljivost(Node node, javafx.beans.value.ObservableBooleanValue vidljivost) {
        node.visibleProperty().bind(vidljivost);
        node.managedProperty().bind(vidljivost);
    }

    private static String stilReda(Status status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case USKORO -> STILOVI_STATUSA[0];
            case DANAS -> STILOVI_STATUSA[1];
            case ISTEKLA -> STILOVI_STATUSA[2];
        };
    }

    private static String vrijednost(String vrijednost) {
        return vrijednost == null ? "" : vrijednost;
    }
}
