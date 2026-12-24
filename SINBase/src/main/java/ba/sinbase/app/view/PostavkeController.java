package ba.sinbase.app.view;

import ba.sinbase.app.pomocne.DijalogPotvrde;
import ba.sinbase.app.tema.ThemeManager;
import ba.sinbase.app.viewmodel.PostavkeViewModel;
import ba.sinbase.app.viewmodel.PostavkeViewModel.RedNaknade;
import ba.sinbase.app.viewmodel.RezervneKopijeViewModel;
import ba.sinbase.app.viewmodel.RezervneKopijeViewModel.Ishod;
import ba.sinbase.core.settings.RezimPrikaza;
import javafx.beans.value.ObservableBooleanValue;
import javafx.collections.ListChangeListener;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Files;
import java.util.List;
import java.util.ResourceBundle;

public final class PostavkeController {
    private static final PseudoClass NEISPRAVNO = PseudoClass.getPseudoClass("invalid");

    private final PostavkeViewModel viewModel;
    private final RezervneKopijeViewModel rezervneKopije;
    private final ObservableBooleanValue aktivniUpiti;
    private final ThemeManager tema;
    private final ResourceBundle poruke;
    private final Obavijesti obavijesti;

    @FXML private HBox akcijePostavki;
    @FXML private Button odustani;
    @FXML private Button sacuvaj;
    @FXML private Button ponovoUcitaj;
    @FXML private Button vratiSve;
    @FXML private Label djelimicno;
    @FXML private Label ucitavanje;
    @FXML private VBox sadrzaj;
    @FXML private VBox naknadeKartica;
    @FXML private VBox izgledKartica;
    @FXML private VBox istekKartica;
    @FXML private GridPane tabelaNaknada;
    @FXML private Label oznakaPraga;
    @FXML private Label rezultatKopije;
    @FXML private Label obradaKopije;
    @FXML private TextField prag;
    @FXML private Label greskaPraga;
    @FXML private RadioButton dnevni;
    @FXML private RadioButton nocni;
    @FXML private ToggleGroup rezimi;

    public PostavkeController(PostavkeViewModel viewModel, RezervneKopijeViewModel rezervneKopije,
                              ObservableBooleanValue aktivniUpiti, ThemeManager tema,
                              ResourceBundle poruke, Obavijesti obavijesti) {
        this.viewModel = viewModel;
        this.rezervneKopije = rezervneKopije;
        this.aktivniUpiti = aktivniUpiti;
        this.tema = tema;
        this.poruke = poruke;
        this.obavijesti = obavijesti;
    }

    @FXML
    private void initialize() {
        prag.textProperty().bindBidirectional(viewModel.pragProperty());
        oznakaPraga.setLabelFor(prag);
        poveziValidaciju(prag, greskaPraga, viewModel.neispravanPragProperty(), "postavke.prag.greska");
        rezimi.selectToggle(viewModel.rezimProperty().get() == RezimPrikaza.DNEVNI ? dnevni : nocni);
        viewModel.rezimProperty().addListener((prop, prije, rezim) ->
                rezimi.selectToggle(rezim == RezimPrikaza.DNEVNI ? dnevni : nocni));

        for (Node kartica : List.of(naknadeKartica, izgledKartica, istekKartica)) {
            kartica.disableProperty().bind(viewModel.zauzetoProperty());
            veziVidljivost(kartica, viewModel.ucitanoProperty());
        }
        veziVidljivost(akcijePostavki, viewModel.ucitanoProperty().and(viewModel.izmijenjenoProperty()));
        var akcijeOnemogucene = viewModel.zauzetoProperty().or(viewModel.izmijenjenoProperty().not());
        odustani.disableProperty().bind(akcijeOnemogucene);
        sacuvaj.disableProperty().bind(akcijeOnemogucene);
        viewModel.sacuvanoProperty().addListener((prop, prije, sacuvano) -> {
            if (sacuvano) {
                obavijesti.uspjeh(poruke.getString("postavke.sacuvano"));
            }
        });
        veziVidljivost(djelimicno, viewModel.djelimicnoProperty());
        veziVidljivost(ucitavanje, viewModel.zauzetoProperty().and(viewModel.ucitanoProperty().not()));
        veziVidljivost(ponovoUcitaj, viewModel.zauzetoProperty().not().and(viewModel.ucitanoProperty().not()));
        viewModel.naknadeProperty().addListener(
                (ListChangeListener<RedNaknade>) promjena -> prikaziNaknade());
        prikaziNaknade();
        veziVidljivost(obradaKopije, rezervneKopije.zauzetoProperty());
        veziVidljivost(rezultatKopije, rezultatKopije.textProperty().isNotEmpty());
        rezervneKopije.ishodProperty().addListener((prop, prije, ishod) -> prikaziIshodKopije(ishod));
    }

    @FXML
    private void promijeniRezim() {
        viewModel.promijeniRezim(dnevni.isSelected() ? RezimPrikaza.DNEVNI : RezimPrikaza.NOCNI);
    }

    @FXML
    private void ucitaj() {
        viewModel.ucitaj();
    }

    @FXML
    private void sacuvaj() {
        viewModel.sacuvaj();
    }

    @FXML
    private void odustani() {
        viewModel.odustani();
    }

    @FXML
    private void vratiSve() {
        if (DijalogPotvrde.prikazi(sadrzaj.getScene().getWindow(), tema, poruke,
                "postavke.naknade.vratiSve.naslov", "postavke.naknade.vratiSve.opis",
                "postavke.naknade.vratiSve", null)) {
            viewModel.vratiSveNaZadano();
            obavijesti.informacija(poruke.getString("postavke.naknade.vracene"));
        }
    }

    @FXML
    private void izveziBazu() {
        FileChooser odabir = odabirKopije("backup.izvezi");
        odabir.setInitialFileName("sinbase-rezervna-kopija.db");
        File datoteka = odabir.showSaveDialog(sadrzaj.getScene().getWindow());
        if (datoteka != null && (!Files.exists(datoteka.toPath()) || DijalogPotvrde.prikazi(
                sadrzaj.getScene().getWindow(), tema, poruke,
                "backup.prepisi.naslov", "backup.prepisi.opis", "backup.prepisi.potvrdi", datoteka.getName()))) {
            rezervneKopije.izvezi(datoteka.toPath());
        }
    }

    @FXML
    private void uveziBazu() {
        File datoteka = odabirKopije("backup.uvezi").showOpenDialog(sadrzaj.getScene().getWindow());
        if (datoteka != null && DijalogPotvrde.prikazi(
                sadrzaj.getScene().getWindow(), tema, poruke,
                "backup.uvoz.naslov", "backup.uvoz.opis", "backup.uvezi", datoteka.getName())) {
            rezervneKopije.uvezi(datoteka.toPath(), aktivniUpiti);
        }
    }

    private FileChooser odabirKopije(String naslov) {
        FileChooser odabir = new FileChooser();
        odabir.setTitle(poruke.getString(naslov));
        odabir.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter(poruke.getString("backup.datotekeBaze"), "*.db", "*.sqlite", "*.sqlite3"),
                new FileChooser.ExtensionFilter(poruke.getString("backup.sveDatoteke"), "*"));
        return odabir;
    }

    private void prikaziIshodKopije(Ishod ishod) {
        rezultatKopije.getStyleClass().removeAll("message-error", "message-warning");
        rezultatKopije.setText("");
        if (ishod == null) {
            return;
        }
        switch (ishod) {
            case IZVEZENO -> obavijesti.uspjeh(poruke.getString("backup.izvoz.uspio"));
            case UVEZENO -> obavijesti.uspjeh(poruke.getString("backup.uvoz.uspio"));
            case INTEGRITET_NEPOTVRDJEN ->
                    prikaziRezultatKopije("backup.uvoz.integritetNepotvrdjen", "message-warning");
            case UVOZ_NEUSPJESAN -> prikaziRezultatKopije("backup.uvoz.greska", "message-error");
            case IZVOZ_NEUSPJESAN -> prikaziRezultatKopije("backup.izvoz.greska", "message-error");
        }
    }

    private void prikaziRezultatKopije(String poruka, String stil) {
        rezultatKopije.setText(poruke.getString(poruka));
        rezultatKopije.getStyleClass().add(stil);
    }

    private void prikaziNaknade() {
        tabelaNaknada.getChildren().clear();
        if (viewModel.naknadeProperty().isEmpty()) {
            Label prazno = new Label(poruke.getString("postavke.naknade.prazno"));
            prazno.getStyleClass().add("text-secondary");
            prazno.setWrapText(true);
            tabelaNaknada.add(prazno, 0, 0, 3, 1);
            return;
        }
        int indeks = 0;
        int brojNaknada = viewModel.naknadeProperty().size();
        for (RedNaknade red : viewModel.naknadeProperty()) {
            TextField iznos = new TextField();
            iznos.textProperty().bindBidirectional(red.unosProperty());
            Label naziv = new Label(red.naziv() + " *");
            naziv.getStyleClass().add("body-strong");
            naziv.setWrapText(true);
            naziv.setLabelFor(iznos);
            Label greska = new Label();
            greska.setWrapText(true);
            greska.getStyleClass().add("validation-message");
            poveziValidaciju(iznos, greska, red.neispravnoProperty(), "postavke.naknade.iznos.greska");

            String zadano = PostavkeViewModel.formatirajIznos(red.zadaniIznos());
            Label jedinica = new Label(poruke.getString("postavke.naknade.polje"));
            jedinica.getStyleClass().add("caption");
            Button vrati = new Button(poruke.getString("postavke.naknade.vrati") + " (" + zadano + " KM)");
            vrati.getStyleClass().add("vrati-naknadu");
            vrati.setWrapText(true);
            veziVidljivost(vrati, red.unosProperty().isNotEqualTo(zadano));
            veziVidljivost(jedinica, vrati.visibleProperty().not());
            vrati.setOnAction(dogadaj -> {
                if (DijalogPotvrde.prikazi(sadrzaj.getScene().getWindow(), tema, poruke,
                        "postavke.naknade.vrati.naslov", "postavke.naknade.vrati.opis",
                        "postavke.naknade.vrati", red.naziv())) {
                    viewModel.vratiNaZadano(red);
                    obavijesti.informacija(poruke.getString("postavke.naknade.vracena"));
                }
            });
            VBox unos = new VBox(8, naziv, iznos, greska, jedinica, vrati);
            GridPane.setValignment(unos, javafx.geometry.VPos.BOTTOM);
            int raspon = indeks == brojNaknada - 1 && indeks % 3 == 0 ? 3 : 1;
            tabelaNaknada.add(unos, indeks % 3, indeks / 3, raspon, 1);
            indeks++;
        }
        tabelaNaknada.add(vratiSve, 2, (brojNaknada + 2) / 3);
    }

    private void poveziValidaciju(TextField polje, Label greska, ObservableBooleanValue neispravno,
                                   String kljucPoruke) {
        greska.setText(poruke.getString(kljucPoruke));
        veziVidljivost(greska, neispravno);
        neispravno.addListener((prop, prije, poslije) -> polje.pseudoClassStateChanged(NEISPRAVNO, poslije));
    }

    private static void veziVidljivost(Node element, ObservableBooleanValue vidljiv) {
        element.visibleProperty().bind(vidljiv);
        element.managedProperty().bind(vidljiv);
    }
}
