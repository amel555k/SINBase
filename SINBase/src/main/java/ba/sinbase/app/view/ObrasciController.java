package ba.sinbase.app.view;

import ba.sinbase.app.pomocne.DijalogPotvrde;
import ba.sinbase.app.pomocne.PdfOdrediste;
import ba.sinbase.app.tema.ThemeManager;
import ba.sinbase.app.viewmodel.ObrasciViewModel;
import ba.sinbase.core.forms.PodaciIzjaveGubitakPolice;
import ba.sinbase.core.forms.PodaciObrasca;
import ba.sinbase.core.forms.PodaciZahtjevaBonusMalus;
import ba.sinbase.core.forms.PodaciZahtjevaPovratPremije;
import ba.sinbase.core.forms.RazlogOdjave;
import ba.sinbase.core.forms.TipObrasca;
import javafx.collections.FXCollections;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.ResourceBundle;

public final class ObrasciController {
    private static final PseudoClass NEISPRAVNO = PseudoClass.getPseudoClass("invalid");
    private final ObrasciViewModel viewModel;
    private final ResourceBundle poruke;
    private final ThemeManager tema;
    private final Obavijesti obavijesti;
    private TipObrasca odabrani;
    private VBox aktivnaPolja;

    @FXML private ScrollPane stranica;
    @FXML private VBox izbor;
    @FXML private VBox forma;
    @FXML private VBox poljaIzjava;
    @FXML private VBox poljaBonus;
    @FXML private VBox poljaPovrat;
    @FXML private Label naslovForme;
    @FXML private Label porukaValidacije;
    @FXML private VBox pregledPdfa;
    @FXML private Label naslovPdfa;
    @FXML private Label porukaPdfa;
    @FXML private ComboBox<RazlogOdjave> povratRazlog;

    public ObrasciController(ObrasciViewModel viewModel, ResourceBundle poruke,
                             ThemeManager tema, Obavijesti obavijesti) {
        this.viewModel = viewModel;
        this.poruke = poruke;
        this.tema = tema;
        this.obavijesti = obavijesti;
    }

    @FXML
    private void initialize() {
        forma.disableProperty().bind(viewModel.zauzetoProperty());
        pregledPdfa.disableProperty().bind(viewModel.zauzetoProperty());
        povratRazlog.setItems(FXCollections.observableArrayList(RazlogOdjave.values()));
        povratRazlog.setPromptText(poruke.getString("obrasci.razlog.odaberite"));
        povratRazlog.setConverter(new StringConverter<>() {
            @Override
            public String toString(RazlogOdjave razlog) {
                return razlog == null ? "" : poruke.getString("obrasci.razlog." + razlog.name());
            }

            @Override
            public RazlogOdjave fromString(String tekst) {
                throw new UnsupportedOperationException();
            }
        });
        poveziOznaku(povratRazlog);
        povratRazlog.valueProperty().addListener((prop, prije, poslije) -> sakrijValidaciju());
        for (VBox sekcija : List.of(poljaIzjava, poljaBonus, poljaPovrat)) {
            for (Node cvor : sekcija.lookupAll(".text-field")) {
                TextField polje = (TextField) cvor;
                poveziOznaku(polje);
                polje.textProperty().addListener((prop, prije, poslije) -> {
                    polje.pseudoClassStateChanged(NEISPRAVNO, false);
                    sakrijValidaciju();
                });
            }
        }
    }

    @FXML
    private void otvoriIzjavu() {
        prikazi(TipObrasca.IZJAVA_GUBITAK_POLICE, "obrasci.izjava.naslov", poljaIzjava);
    }

    @FXML
    private void otvoriBonus() {
        prikazi(TipObrasca.ZAHTJEV_BONUS_MALUS, "obrasci.bonus.naslov", poljaBonus);
    }

    @FXML
    private void otvoriPovrat() {
        prikazi(TipObrasca.ZAHTJEV_POVRAT_PREMIJE, "obrasci.povrat.naslov", poljaPovrat);
    }

    @FXML
    private void nazad() {
        vidljivo(aktivnaPolja, false);
        aktivnaPolja = null;
        odabrani = null;
        vidljivo(forma, false);
        vidljivo(izbor, true);
        stranica.setVvalue(0);
    }

    @FXML
    private void ocisti() {
        for (Node cvor : aktivnaPolja.lookupAll(".text-field")) {
            TextField polje = (TextField) cvor;
            polje.clear();
            polje.pseudoClassStateChanged(NEISPRAVNO, false);
        }
        if (odabrani == TipObrasca.ZAHTJEV_POVRAT_PREMIJE) {
            povratRazlog.setValue(null);
        }
        sakrijValidaciju();
    }

    @FXML
    private void generisiPdf() {
        sakrijValidaciju();
        if (odabrani == TipObrasca.IZJAVA_GUBITAK_POLICE
                && !ObrasciViewModel.jmbgImaIspravanFormat(tekst("izjavaJmbg"))) {
            oznaciNeispravanUnos(polje("izjavaJmbg"), "obrasci.greska.jmbg");
            return;
        }
        try {
            viewModel.generisi(sastaviPodatke(), this::prikaziPdf, this::prikaziValidaciju);
        } catch (NeispravanDatum greska) {
            oznaciNeispravanUnos(greska.polje, "obrasci.greska.datum");
        }
    }

    @FXML
    private void nazadNaFormu() {
        viewModel.odbaciPdf();
        vidljivo(pregledPdfa, false);
        vidljivo(forma, true);
        stranica.setVvalue(0);
    }

    @FXML
    private void sacuvajPdf() {
        FileChooser odabir = new FileChooser();
        odabir.setInitialDirectory(PdfOdrediste.pocetniFolder());
        odabir.setTitle(poruke.getString("obrasci.pdf.sacuvaj"));
        odabir.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                poruke.getString("obrasci.pdf.datoteke"), "*.pdf"));
        String naziv = poruke.getString("obrasci.pdf.naziv." + odabrani.name());
        odabir.setInitialFileName(ObrasciViewModel.predlozeniNazivPdfa(naziv, LocalDate.now()));
        File datoteka = odabir.showSaveDialog(stranica.getScene().getWindow());
        if (datoteka == null) {
            return;
        }
        Path putanja = ObrasciViewModel.putanjaPdfa(datoteka.toPath());
        boolean postoji = Files.exists(putanja);
        if (postoji && !DijalogPotvrde.prikazi(stranica.getScene().getWindow(), tema, poruke,
                "backup.prepisi.naslov", "obrasci.pdf.prepisi", "backup.prepisi.potvrdi",
                putanja.getFileName().toString())) {
            return;
        }
        izvrsiPdfRadnju(() -> viewModel.sacuvaj(putanja, postoji,
                () -> obavijesti.uspjeh(poruke.getString("obrasci.pdf.sacuvan")),
                () -> prikaziGreskuPdfa("obrasci.pdf.greskaCuvanja")));
    }

    @FXML
    private void otvoriPdf() {
        izvrsiPdfRadnju(() -> viewModel.otvori(
                () -> obavijesti.uspjeh(poruke.getString("obrasci.pdf.otvoren")),
                () -> prikaziGreskuPdfa("obrasci.pdf.greskaOtvaranja")));
    }

    private void izvrsiPdfRadnju(Runnable radnja) {
        vidljivo(porukaPdfa, false);
        radnja.run();
    }

    private void prikaziPdf() {
        naslovPdfa.setText(naslovForme.getText());
        vidljivo(forma, false);
        vidljivo(porukaPdfa, false);
        vidljivo(pregledPdfa, true);
        stranica.setVvalue(0);
        obavijesti.uspjeh(poruke.getString("obrasci.pdf.generisan"));
        otvoriPdf();
    }

    private void prikaziGreskuPdfa(String kljuc) {
        porukaPdfa.setText(poruke.getString(kljuc));
        vidljivo(porukaPdfa, true);
    }

    private PodaciObrasca sastaviPodatke() {
        return switch (odabrani) {
            case IZJAVA_GUBITAK_POLICE -> new PodaciIzjaveGubitakPolice(
                    tekst("izjavaImePrezime"), tekst("izjavaJmbg"), tekst("izjavaAdresa"),
                    tekst("izjavaBrojPolice"), datum("izjavaOd"), datum("izjavaDo"),
                    tekst("izjavaDrustvo"), tekst("izjavaVozilo"), tekst("izjavaSasija"),
                    tekst("izjavaOznake"), tekst("izjavaLicnaKarta"));
            case ZAHTJEV_BONUS_MALUS -> new PodaciZahtjevaBonusMalus(
                    tekst("bonusImePrezime"), tekst("bonusAdresa"), tekst("bonusId"),
                    tekst("bonusTelefon"), tekst("bonusBrojPolice"), tekst("bonusVrsta"),
                    tekst("bonusMarka"), tekst("bonusTip"), tekst("bonusSasija"), tekst("bonusOznake"),
                    tekst("bonusDrustvo"), tekst("bonusMjesto"), datum("bonusDatum"));
            case ZAHTJEV_POVRAT_PREMIJE -> new PodaciZahtjevaPovratPremije(
                    tekst("povratIme"), tekst("povratPrezime"), datum("povratRodjenje"),
                    tekst("povratAdresa"), tekst("povratTelefon"), tekst("povratMjesto"),
                    datum("povratDatum"), tekst("povratBrojPolice"), datum("povratOd"), datum("povratDo"),
                    datum("povratOdjava"), tekst("povratMarka"), tekst("povratOznake"),
                    povratRazlog.getValue(), tekst("povratRacun"), tekst("povratBanka"),
                    tekst("povratLicnaKarta"), tekst("povratRadnik"));
        };
    }

    private void prikazi(TipObrasca tip, String naslov, VBox polja) {
        odabrani = tip;
        aktivnaPolja = polja;
        naslovForme.setText(poruke.getString(naslov));
        sakrijValidaciju();
        vidljivo(izbor, false);
        vidljivo(forma, true);
        vidljivo(polja, true);
        stranica.setVvalue(0);
    }

    private TextField polje(String id) {
        return (TextField) aktivnaPolja.lookup("#" + id);
    }

    private String tekst(String id) {
        return polje(id).getText().strip();
    }

    private LocalDate datum(String id) {
        TextField poljeDatuma = polje(id);
        try {
            return ObrasciViewModel.parsirajDatum(poljeDatuma.getText());
        } catch (DateTimeParseException greska) {
            throw new NeispravanDatum(poljeDatuma);
        }
    }

    private void oznaciNeispravanUnos(TextField polje, String kljuc) {
        polje.pseudoClassStateChanged(NEISPRAVNO, true);
        prikaziValidaciju(poruke.getString(kljuc));
    }

    private void prikaziValidaciju(String tekst) {
        porukaValidacije.setText(tekst);
        vidljivo(porukaValidacije, true);
    }

    private void sakrijValidaciju() {
        vidljivo(porukaValidacije, false);
    }

    private static void poveziOznaku(Node polje) {
        VBox omot = (VBox) polje.getParent();
        ((Label) omot.getChildren().getFirst()).setLabelFor(polje);
    }

    private static void vidljivo(Node cvor, boolean vidljivo) {
        cvor.setVisible(vidljivo);
        cvor.setManaged(vidljivo);
    }

    private static final class NeispravanDatum extends RuntimeException {
        private final TextField polje;

        private NeispravanDatum(TextField polje) {
            this.polje = polje;
        }
    }
}
