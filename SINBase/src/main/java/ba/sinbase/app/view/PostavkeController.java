package ba.sinbase.app.view;

import ba.sinbase.app.pomocne.DijalogPotvrde;
import ba.sinbase.app.tema.ThemeManager;
import ba.sinbase.app.viewmodel.PostavkeViewModel;
import ba.sinbase.app.viewmodel.PostavkeViewModel.RedNaknade;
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
import javafx.scene.layout.VBox;

import java.util.ResourceBundle;

public final class PostavkeController {
    private static final PseudoClass NEISPRAVNO = PseudoClass.getPseudoClass("invalid");

    private final PostavkeViewModel viewModel;
    private final ThemeManager tema;
    private final ResourceBundle poruke;
    private final Obavijesti obavijesti;

    @FXML private Button odustani;
    @FXML private Button sacuvaj;
    @FXML private Button ponovoUcitaj;
    @FXML private Label djelimicno;
    @FXML private Label ucitavanje;
    @FXML private GridPane sadrzaj;
    @FXML private GridPane tabelaNaknada;
    @FXML private Label oznakaPraga;
    @FXML private TextField prag;
    @FXML private Label greskaPraga;
    @FXML private RadioButton dnevni;
    @FXML private RadioButton nocni;
    @FXML private ToggleGroup rezimi;

    public PostavkeController(PostavkeViewModel viewModel, ThemeManager tema,
                              ResourceBundle poruke, Obavijesti obavijesti) {
        this.viewModel = viewModel;
        this.tema = tema;
        this.poruke = poruke;
        this.obavijesti = obavijesti;
    }

    @FXML
    private void initialize() {
        prag.textProperty().bindBidirectional(viewModel.pragProperty());
        oznakaPraga.setLabelFor(prag);
        poveziValidaciju(prag, greskaPraga, viewModel.neispravanPragProperty(), "postavke.prag.greska");
        dnevni.setUserData(RezimPrikaza.DNEVNI);
        nocni.setUserData(RezimPrikaza.NOCNI);
        rezimi.selectedToggleProperty().addListener((prop, prije, odabrani) -> {
            if (odabrani != null) {
                viewModel.rezimProperty().set((RezimPrikaza) odabrani.getUserData());
            }
        });
        rezimi.selectToggle(viewModel.rezimProperty().get() == RezimPrikaza.DNEVNI ? dnevni : nocni);
        viewModel.rezimProperty().addListener((prop, prije, rezim) ->
                rezimi.selectToggle(rezim == RezimPrikaza.DNEVNI ? dnevni : nocni));

        sadrzaj.disableProperty().bind(viewModel.zauzetoProperty());
        var akcijeOnemogucene = viewModel.zauzetoProperty().or(viewModel.izmijenjenoProperty().not());
        odustani.disableProperty().bind(akcijeOnemogucene);
        sacuvaj.disableProperty().bind(akcijeOnemogucene);
        veziVidljivost(sadrzaj, viewModel.ucitanoProperty());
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
        obavijesti.informacija(poruke.getString("obavijest.izmjeneOdbacene"));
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

    private void prikaziNaknade() {
        tabelaNaknada.getChildren().clear();
        dodajZaglavlje("postavke.naknade.naziv", 0);
        dodajZaglavlje("postavke.naknade.iznos", 1);
        dodajZaglavlje("postavke.naknade.zadano", 2);
        dodajZaglavlje("postavke.naknade.akcija", 3);
        int indeks = 1;
        for (RedNaknade red : viewModel.naknadeProperty()) {
            TextField iznos = new TextField();
            iznos.textProperty().bindBidirectional(red.unosProperty());
            Label naziv = new Label(red.naziv());
            naziv.setWrapText(true);
            naziv.setLabelFor(iznos);
            Label greska = new Label();
            greska.setWrapText(true);
            greska.getStyleClass().add("validation-message");
            poveziValidaciju(iznos, greska, red.neispravnoProperty(), "postavke.naknade.iznos.greska");

            Label zadaniIznos = new Label(PostavkeViewModel.formatirajIznos(red.zadaniIznos()));
            zadaniIznos.getStyleClass().add("text-secondary");
            Button vrati = new Button(poruke.getString("postavke.naknade.vrati"));
            vrati.getStyleClass().add("button-secondary");
            vrati.setOnAction(dogadaj -> {
                if (DijalogPotvrde.prikazi(sadrzaj.getScene().getWindow(), tema, poruke,
                        "postavke.naknade.vrati.naslov", "postavke.naknade.vrati.opis",
                        "postavke.naknade.vrati", red.naziv())) {
                    viewModel.vratiNaZadano(red);
                    obavijesti.informacija(poruke.getString("postavke.naknade.vracena"));
                }
            });
            VBox unos = new VBox(4, iznos, greska);
            tabelaNaknada.addRow(indeks++, naziv, unos, zadaniIznos, vrati);
        }
    }

    private void dodajZaglavlje(String kljuc, int kolona) {
        Label zaglavlje = new Label(poruke.getString(kljuc));
        zaglavlje.getStyleClass().add("body-strong");
        tabelaNaknada.add(zaglavlje, kolona, 0);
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
