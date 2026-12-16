package ba.sinbase.app.view;

import ba.sinbase.app.pomocne.DijalogPotvrde;
import ba.sinbase.app.pomocne.FormatiranjeDatuma;
import ba.sinbase.app.pomocne.FormatiranjeNovca;
import ba.sinbase.app.tema.ThemeManager;
import ba.sinbase.app.viewmodel.EvidencijaDijalogViewModel;
import ba.sinbase.app.viewmodel.EvidencijaDijalogViewModel.Rezim;
import ba.sinbase.app.viewmodel.EvidencijaViewModel;
import ba.sinbase.app.viewmodel.ObavjestenjaViewModel.Status;
import ba.sinbase.core.domain.PoljeSortiranjaStranaka;
import ba.sinbase.core.domain.SmjerSortiranja;
import ba.sinbase.core.domain.Stranka;
import javafx.animation.PauseTransition;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.text.MessageFormat;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.Optional;
import java.util.function.Function;

public final class EvidencijaController {
    private static final String[] STILOVI_STATUSA = {
            "row-expiring",
            "row-expiring-today",
            "row-expired",
            "row-pending-change"
    };

    private final EvidencijaViewModel viewModel;
    private final ResourceBundle poruke;
    private final ThemeManager themeManager;
    private final Obavijesti obavijesti;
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
    private Button dodajDugme;
    @FXML
    private Button urediDugme;
    @FXML
    private Button uvidDugme;
    @FXML
    private Button obrisiDugme;
    @FXML
    private Button sacuvajDugme;
    @FXML
    private Button odbaciDugme;
    @FXML
    private VBox nesacuvaneIzmjene;
    @FXML
    private Label detaljiIzmjena;
    @FXML
    private Label cuvanje;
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

    public EvidencijaController(
            EvidencijaViewModel viewModel,
            ResourceBundle poruke,
            ThemeManager themeManager,
            Obavijesti obavijesti) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
        this.poruke = Objects.requireNonNull(poruke, "poruke");
        this.themeManager = Objects.requireNonNull(themeManager, "themeManager");
        this.obavijesti = Objects.requireNonNull(obavijesti, "obavijesti");
    }

    @FXML
    private void initialize() {
        poveziKolone();
        postaviSortiranje();
        tabela.itemsProperty().bind(viewModel.strankeProperty());
        tabela.setRowFactory(ignored -> new TableRow<>() {
            @Override
            protected boolean isItemChanged(Stranka prije, Stranka poslije) {
                return prije != poslije;
            }

            @Override
            protected void updateItem(Stranka stranka, boolean prazan) {
                super.updateItem(stranka, prazan);
                getStyleClass().removeAll(STILOVI_STATUSA);
                setTooltip(null);
                if (!prazan && stranka != null && viewModel.imaIzmjenuZa(stranka)) {
                    getStyleClass().add("row-pending-change");
                    setTooltip(new Tooltip(poruke.getString("evidencija.izmjene.red")));
                } else if (!prazan && stranka != null) {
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
        var zauzeto = viewModel.ucitavaProperty().or(viewModel.cuvaProperty());
        var nemaOdabira = tabela.getSelectionModel().selectedItemProperty().isNull().or(zauzeto);
        dodajDugme.disableProperty().bind(zauzeto.or(viewModel.ucitanoProperty().not()));
        urediDugme.disableProperty().bind(nemaOdabira);
        uvidDugme.disableProperty().bind(nemaOdabira);
        obrisiDugme.disableProperty().bind(nemaOdabira);
        var izmjene = viewModel.promjeneNaCekanjuProperty();
        sacuvajDugme.disableProperty().bind(izmjene.emptyProperty().or(zauzeto));
        odbaciDugme.disableProperty().bind(izmjene.emptyProperty().or(viewModel.cuvaProperty()));
        veziVidljivost(nesacuvaneIzmjene, izmjene.emptyProperty().not());
        veziVidljivost(cuvanje, viewModel.cuvaProperty());
        detaljiIzmjena.textProperty().bind(Bindings.createStringBinding(() -> {
            long dodano = izmjene.stream().filter(promjena -> promjena.prije() == null).count();
            long obrisano = izmjene.stream().filter(promjena -> promjena.poslije() == null).count();
            return MessageFormat.format(poruke.getString("evidencija.izmjene.pregled"),
                    dodano, izmjene.size() - dodano - obrisano, obrisano);
        }, izmjene));
        viewModel.sacuvanoProperty().addListener((observable, prije, sacuvano) -> {
            if (sacuvano) {
                tabela.refresh();
                obavijesti.uspjeh(poruke.getString("evidencija.sacuvano.naslov"));
            }
        });
        ocistiPretraguDugme.disableProperty().bind(pretraga.textProperty().isEmpty());
        pretraga.setText(viewModel.izrazPretrage());
        pretraga.textProperty().addListener((observable, prethodna, nova) -> {
            odgodaPretrage.setOnFinished(dogadaj -> viewModel.pretrazi(nova));
            odgodaPretrage.playFromStart();
        });
    }

    @FXML
    private void ocistiPretragu() {
        pretraga.clear();
    }

    @FXML
    private void dodajZapis() {
        prikaziDijalog(Rezim.DODAVANJE, null).ifPresent(rezultat -> {
            if (rezultat.akcija() == EvidencijaDijalogController.Akcija.POTVRDI) {
                viewModel.dodajNacrt(rezultat.stranka());
                obavijesti.informacija(poruke.getString("evidencija.izmjene.dodano"));
            }
        });
    }

    @FXML
    private void urediZapis() {
        Stranka odabrana = odabraniZapis();
        if (odabrana != null) {
            urediZapis(odabrana);
        }
    }

    @FXML
    private void prikaziUvid() {
        Stranka odabrana = odabraniZapis();
        if (odabrana == null) {
            return;
        }
        prikaziDijalog(Rezim.UVID, odabrana)
                .filter(rezultat -> rezultat.akcija() == EvidencijaDijalogController.Akcija.UREDI)
                .ifPresent(rezultat -> urediZapis(rezultat.stranka()));
    }

    @FXML
    private void obrisiZapis() {
        Stranka odabrana = odabraniZapis();
        if (odabrana != null && DijalogPotvrde.prikazi(
                tabela.getScene().getWindow(), themeManager, poruke,
                "evidencija.brisanje.naslov", "evidencija.brisanje.opis", "evidencija.obrisi",
                odabrana.brojPolise())) {
            tabela.getSelectionModel().clearSelection();
            viewModel.obrisiNacrt(odabrana);
            obavijesti.informacija(poruke.getString("evidencija.izmjene.uklonjeno"));
        }
    }

    @FXML
    private void sacuvajPromjene() {
        viewModel.sacuvajPromjene();
    }

    @FXML
    private void odbaciPromjene() {
        if (DijalogPotvrde.prikazi(tabela.getScene().getWindow(), themeManager, poruke,
                "evidencija.odbacivanje.naslov", "evidencija.odbacivanje.opis", "evidencija.odbaci", null)) {
            tabela.getSelectionModel().clearSelection();
            viewModel.odbaciPromjene();
            obavijesti.informacija(poruke.getString("obavijest.izmjeneOdbacene"));
        }
    }

    private Stranka odabraniZapis() {
        int indeks = tabela.getSelectionModel().getSelectedIndex();
        return indeks >= 0 && indeks < tabela.getItems().size() ? tabela.getItems().get(indeks) : null;
    }

    private void urediZapis(Stranka stranka) {
        prikaziDijalog(Rezim.UREDJIVANJE, stranka)
                .filter(rezultat -> rezultat.akcija() == EvidencijaDijalogController.Akcija.POTVRDI)
                .filter(rezultat -> !stranka.equals(rezultat.stranka()))
                .ifPresent(rezultat -> {
                    viewModel.azurirajNacrt(stranka, rezultat.stranka());
                    obavijesti.informacija(poruke.getString("evidencija.izmjene.uredjeno"));
                });
    }

    private Optional<EvidencijaDijalogController.RezultatDijaloga> prikaziDijalog(
            Rezim rezim, Stranka stranka) {
        EvidencijaDijalogViewModel dijalogViewModel =
                viewModel.napraviDijalogViewModel(stranka, rezim);
        try {
            FXMLLoader ucitavac = new FXMLLoader(
                    EvidencijaController.class.getResource("EvidencijaDijalogView.fxml"), poruke);
            ucitavac.setControllerFactory(tip -> {
                if (tip == EvidencijaDijalogController.class) {
                    return new EvidencijaDijalogController(dijalogViewModel, poruke);
                }
                throw new IllegalStateException();
            });
            ucitavac.load();
            EvidencijaDijalogController kontroler = ucitavac.getController();
            return kontroler.prikazi((Stage) tabela.getScene().getWindow(), themeManager);
        } catch (IOException greska) {
            viewModel.prijaviGresku(greska);
            return Optional.empty();
        }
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
