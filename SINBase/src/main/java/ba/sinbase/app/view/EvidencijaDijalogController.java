package ba.sinbase.app.view;

import ba.sinbase.app.pomocne.FormatiranjeDatuma;
import ba.sinbase.app.tema.ThemeManager;
import ba.sinbase.app.viewmodel.EvidencijaDijalogViewModel;
import ba.sinbase.app.viewmodel.EvidencijaDijalogViewModel.Rezim;
import ba.sinbase.core.domain.OsiguravajucaKuca;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.core.domain.VrstaVozilaStranke;
import javafx.application.Platform;
import javafx.collections.MapChangeListener;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.function.Function;

public final class EvidencijaDijalogController {
    private static final DateTimeFormatter FORMAT_DATUMA =
            DateTimeFormatter.ofPattern("dd. MM. uuuu.").withResolverStyle(ResolverStyle.STRICT);

    private final EvidencijaDijalogViewModel viewModel;
    private final ResourceBundle poruke;
    private final Map<String, Node> polja = new LinkedHashMap<>();
    private final Map<String, Label> porukeGresaka = new LinkedHashMap<>();
    private Dialog<RezultatDijaloga> dijalog;
    private ButtonType potvrdi;
    private ButtonType uredi;

    @FXML
    private VBox sadrzaj;
    @FXML
    private Label naslov;
    @FXML
    private TextField brojPolise;
    @FXML
    private Label brojPoliseGreska;
    @FXML
    private TextField ime;
    @FXML
    private Label imeGreska;
    @FXML
    private TextField prezime;
    @FXML
    private Label prezimeGreska;
    @FXML
    private TextField telefon;
    @FXML
    private Label telefonGreska;
    @FXML
    private ComboBox<OsiguravajucaKuca> osiguravajucaKuca;
    @FXML
    private Label osiguravajucaKucaGreska;
    @FXML
    private ComboBox<VrstaVozilaStranke> vrstaVozila;
    @FXML
    private Label vrstaVozilaGreska;
    @FXML
    private TextField imeVozila;
    @FXML
    private Label imeVozilaGreska;
    @FXML
    private DatePicker pocetakRegistracije;
    @FXML
    private Label pocetakRegistracijeGreska;
    @FXML
    private DatePicker krajRegistracije;
    @FXML
    private Label krajRegistracijeGreska;
    @FXML
    private TextField cijena;
    @FXML
    private Label cijenaGreska;
    @FXML
    private TextField napomena;
    @FXML
    private Label napomenaGreska;

    public EvidencijaDijalogController(
            EvidencijaDijalogViewModel viewModel,
            ResourceBundle poruke) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
        this.poruke = Objects.requireNonNull(poruke, "poruke");
    }

    @FXML
    private void initialize() {
        poveziPolja();
        podesiOgranicenjaTeksta();
        podesiIzbore();
        podesiDatume();
        poveziGreske();
        poveziStanja();
        naslov.setText(poruke.getString(kljucNaslova()));
    }

    public Optional<RezultatDijaloga> prikazi(Stage vlasnik, ThemeManager themeManager) {
        dijalog = new Dialog<>();
        dijalog.initOwner(Objects.requireNonNull(vlasnik, "vlasnik"));
        dijalog.initModality(Modality.APPLICATION_MODAL);
        dijalog.setTitle(poruke.getString(kljucNaslova()));
        dijalog.getDialogPane().setContent(sadrzaj);
        dijalog.getDialogPane().setPrefSize(960, 660);
        ButtonType zatvori = new ButtonType(
                poruke.getString("evidencija.dialog.zatvori"), ButtonBar.ButtonData.CANCEL_CLOSE);
        dijalog.setResultConverter(tip -> {
            if (viewModel.rezim() == Rezim.UVID && tip == uredi) {
                return new RezultatDijaloga(Akcija.UREDI, originalniZapis());
            }
            if (viewModel.rezim() != Rezim.UVID
                    && tip == potvrdi
                    && viewModel.rezultatProperty().get() != null) {
                return new RezultatDijaloga(
                        Akcija.POTVRDI,
                        viewModel.rezultatProperty().get());
            }
            return null;
        });
        if (viewModel.rezim() == Rezim.UVID) {
            uredi = new ButtonType(
                    poruke.getString("evidencija.dialog.uredi"),
                    ButtonBar.ButtonData.OK_DONE);
            dijalog.getDialogPane().getButtonTypes().addAll(zatvori, uredi);
            postaviKlase(dijalog.getDialogPane().lookupButton(uredi), "button-primary");
        } else {
            ButtonType odustani = new ButtonType(
                    poruke.getString("evidencija.dialog.odustani"),
                    ButtonBar.ButtonData.CANCEL_CLOSE);
            potvrdi = new ButtonType(
                    poruke.getString(kljucPotvrde()),
                    ButtonBar.ButtonData.OK_DONE);
            dijalog.getDialogPane().getButtonTypes().addAll(odustani, potvrdi);
            postaviKlase(dijalog.getDialogPane().lookupButton(odustani), "button-secondary");
            Button dugmePotvrde = dugme(potvrdi);
            postaviKlase(dugmePotvrde, "button-primary");
            dugmePotvrde.setDefaultButton(true);
            dugmePotvrde.addEventFilter(ActionEvent.ACTION, dogadaj -> {
                if (viewModel.rezultatProperty().get() == null) {
                    dogadaj.consume();
                    viewModel.potvrdi();
                }
            });
            viewModel.rezultatProperty().addListener((observable, prethodni, rezultat) -> {
                if (rezultat != null && dijalog.isShowing()) {
                    dugmePotvrde.fire();
                }
            });
        }
        dijalog.setOnShown(dogadaj -> {
            if (viewModel.rezim() != Rezim.UVID) {
                Platform.runLater(() -> {
                    if (viewModel.rezim() == Rezim.DODAVANJE) {
                        brojPolise.requestFocus();
                    } else {
                        ime.requestFocus();
                    }
                });
            }
        });
        themeManager.registruj(dijalog);
        return dijalog.showAndWait();
    }

    private void poveziPolja() {
        brojPolise.textProperty().bindBidirectional(viewModel.brojPoliseProperty());
        ime.textProperty().bindBidirectional(viewModel.imeProperty());
        prezime.textProperty().bindBidirectional(viewModel.prezimeProperty());
        telefon.textProperty().bindBidirectional(viewModel.telefonProperty());
        imeVozila.textProperty().bindBidirectional(viewModel.imeVozilaProperty());
        cijena.textProperty().bindBidirectional(viewModel.cijenaProperty());
        napomena.textProperty().bindBidirectional(viewModel.napomenaProperty());
        osiguravajucaKuca.valueProperty().bindBidirectional(
                viewModel.osiguravajucaKucaProperty());
        vrstaVozila.valueProperty().bindBidirectional(viewModel.vrstaVozilaProperty());
        pocetakRegistracije.valueProperty().bindBidirectional(
                viewModel.pocetakRegistracijeProperty());
        krajRegistracije.valueProperty().bindBidirectional(viewModel.krajRegistracijeProperty());
        polja.put("brojPolise", brojPolise);
        polja.put("ime", ime);
        polja.put("prezime", prezime);
        polja.put("telefon", telefon);
        polja.put("osiguravajucaKuca", osiguravajucaKuca);
        polja.put("vrstaVozila", vrstaVozila);
        polja.put("imeVozila", imeVozila);
        polja.put("pocetakRegistracije", pocetakRegistracije);
        polja.put("krajRegistracije", krajRegistracije);
        polja.put("cijena", cijena);
        polja.put("napomena", napomena);
        porukeGresaka.put("brojPolise", brojPoliseGreska);
        porukeGresaka.put("ime", imeGreska);
        porukeGresaka.put("prezime", prezimeGreska);
        porukeGresaka.put("telefon", telefonGreska);
        porukeGresaka.put("osiguravajucaKuca", osiguravajucaKucaGreska);
        porukeGresaka.put("vrstaVozila", vrstaVozilaGreska);
        porukeGresaka.put("imeVozila", imeVozilaGreska);
        porukeGresaka.put("pocetakRegistracije", pocetakRegistracijeGreska);
        porukeGresaka.put("krajRegistracije", krajRegistracijeGreska);
        porukeGresaka.put("cijena", cijenaGreska);
        porukeGresaka.put("napomena", napomenaGreska);
    }

    private void podesiOgranicenjaTeksta() {
        postaviMaksimalnuDuzinu(brojPolise, 30);
        postaviMaksimalnuDuzinu(ime, 50);
        postaviMaksimalnuDuzinu(prezime, 60);
        postaviMaksimalnuDuzinu(telefon, 20);
        postaviMaksimalnuDuzinu(imeVozila, 255);
        postaviMaksimalnuDuzinu(napomena, 255);
        cijena.setTextFormatter(new javafx.scene.control.TextFormatter<String>(
                promjena -> promjena.getControlNewText().length() <= 11
                        && promjena.getControlNewText().matches("[0-9,]*")
                        ? promjena : null));
    }

    private void podesiIzbore() {
        osiguravajucaKuca.getItems().setAll(OsiguravajucaKuca.values());
        vrstaVozila.getItems().setAll(VrstaVozilaStranke.values());
        osiguravajucaKuca.setConverter(enumKonverter(
                OsiguravajucaKuca.class,
                OsiguravajucaKuca.values(),
                this::nazivKuce));
        vrstaVozila.setConverter(enumKonverter(
                VrstaVozilaStranke.class,
                VrstaVozilaStranke.values(),
                this::nazivVrsteVozila));
    }

    private void podesiDatume() {
        StringConverter<LocalDate> konverter = new StringConverter<>() {
            @Override
            public String toString(LocalDate datum) {
                return datum == null ? "" : FormatiranjeDatuma.formatiraj(datum);
            }

            @Override
            public LocalDate fromString(String tekst) {
                if (tekst == null || tekst.isBlank()) {
                    return null;
                }
                return parsirajDatum(tekst);
            }
        };
        pocetakRegistracije.setConverter(konverter);
        krajRegistracije.setConverter(konverter);
    }

    static LocalDate parsirajDatum(String tekst) {
        try {
            return LocalDate.parse(Objects.requireNonNull(tekst, "tekst").trim(), FORMAT_DATUMA);
        } catch (DateTimeParseException greska) {
            return null;
        }
    }

    private void poveziGreske() {
        viewModel.greske().addListener(
                (MapChangeListener<String, String>) promjena -> osvjeziGresku(promjena.getKey()));
        viewModel.greske().keySet().forEach(this::osvjeziGresku);
    }

    private void poveziStanja() {
        boolean samoZaCitanje = viewModel.rezim() == Rezim.UVID;
        brojPolise.editableProperty().set(!samoZaCitanje && !viewModel.brojPoliseZakljucan());
        brojPolise.disableProperty().bind(viewModel.provjeravaProperty());
        ime.editableProperty().set(!samoZaCitanje);
        prezime.editableProperty().set(!samoZaCitanje);
        telefon.editableProperty().set(!samoZaCitanje);
        imeVozila.editableProperty().set(!samoZaCitanje);
        cijena.editableProperty().set(!samoZaCitanje);
        napomena.editableProperty().set(!samoZaCitanje);
        ime.disableProperty().bind(viewModel.provjeravaProperty());
        prezime.disableProperty().bind(viewModel.provjeravaProperty());
        telefon.disableProperty().bind(viewModel.provjeravaProperty());
        imeVozila.disableProperty().bind(viewModel.provjeravaProperty());
        cijena.disableProperty().bind(viewModel.provjeravaProperty());
        napomena.disableProperty().bind(viewModel.provjeravaProperty());
        osiguravajucaKuca.disableProperty().bind(
                viewModel.provjeravaProperty().or(javafx.beans.binding.Bindings.createBooleanBinding(
                        () -> samoZaCitanje)));
        vrstaVozila.disableProperty().bind(
                viewModel.provjeravaProperty().or(javafx.beans.binding.Bindings.createBooleanBinding(
                        () -> samoZaCitanje)));
        pocetakRegistracije.disableProperty().bind(
                viewModel.provjeravaProperty().or(javafx.beans.binding.Bindings.createBooleanBinding(
                        () -> samoZaCitanje)));
        krajRegistracije.disableProperty().bind(
                viewModel.provjeravaProperty().or(javafx.beans.binding.Bindings.createBooleanBinding(
                        () -> samoZaCitanje)));
        brojPolise.disableProperty().bind(
                viewModel.provjeravaProperty().or(javafx.beans.binding.Bindings.createBooleanBinding(
                        () -> samoZaCitanje || viewModel.brojPoliseZakljucan())));
    }

    private void osvjeziGresku(String polje) {
        Label poruka = porukeGresaka.get(polje);
        Node kontrola = polja.get(polje);
        if (poruka == null || kontrola == null) {
            return;
        }
        String kljuc = viewModel.greske().get(polje);
        poruka.setText(kljuc == null ? "" : poruke.getString(kljuc));
        poruka.visibleProperty().bind(poruka.textProperty().isNotEmpty());
        poruka.managedProperty().bind(poruka.textProperty().isNotEmpty());
        kontrola.getStyleClass().remove("input-error");
        if (kljuc != null) {
            kontrola.getStyleClass().add("input-error");
        }
    }

    private String kljucNaslova() {
        return switch (viewModel.rezim()) {
            case DODAVANJE -> "evidencija.dialog.dodaj.naslov";
            case UREDJIVANJE -> "evidencija.dialog.uredi.naslov";
            case UVID -> "evidencija.dialog.uvid.naslov";
        };
    }

    private String kljucPotvrde() {
        return viewModel.rezim() == Rezim.DODAVANJE
                ? "evidencija.dialog.dodaj.potvrdi"
                : "evidencija.dialog.uredi.potvrdi";
    }

    private String nazivKuce(OsiguravajucaKuca kuca) {
        return switch (kuca) {
            case ASA -> poruke.getString("evidencija.kuca.asa");
            case EUROHERC -> poruke.getString("evidencija.kuca.euroherc");
            case EUROS -> poruke.getString("evidencija.kuca.euros");
            case GRAWE -> poruke.getString("evidencija.kuca.grawe");
            case TRIGLAV -> poruke.getString("evidencija.kuca.triglav");
        };
    }

    private String nazivVrsteVozila(VrstaVozilaStranke vrsta) {
        return switch (vrsta) {
            case PUTNICKO -> poruke.getString("evidencija.vozilo.putnicko");
            case TERETNO -> poruke.getString("evidencija.vozilo.teretno");
            case MOPED -> poruke.getString("evidencija.vozilo.moped");
            case MOTOCIKL -> poruke.getString("evidencija.vozilo.motocikl");
            case PRIKOLICA -> poruke.getString("evidencija.vozilo.prikolica");
            case RADNA_MASINA -> poruke.getString("evidencija.vozilo.radnaMasina");
        };
    }

    private Stranka originalniZapis() {
        return viewModel.original();
    }

    private Button dugme(ButtonType tip) {
        return (Button) dijalog.getDialogPane().lookupButton(tip);
    }

    private static <T> StringConverter<T> enumKonverter(
            Class<T> tip,
            T[] vrijednosti,
            Function<T, String> naziv) {
        Map<String, T> poNazivu = new LinkedHashMap<>();
        for (T vrijednost : vrijednosti) {
            poNazivu.put(naziv.apply(vrijednost), vrijednost);
        }
        return new StringConverter<>() {
            @Override
            public String toString(T vrijednost) {
                return vrijednost == null ? "" : naziv.apply(vrijednost);
            }

            @Override
            public T fromString(String tekst) {
                return poNazivu.get(tekst);
            }
        };
    }

    private static void postaviMaksimalnuDuzinu(TextField polje, int maksimum) {
        polje.setTextFormatter(new javafx.scene.control.TextFormatter<String>(
                promjena -> promjena.getControlNewText().codePointCount(
                        0, promjena.getControlNewText().length()) <= maksimum
                        ? promjena : null));
    }

    private static void postaviKlase(Node node, String... klase) {
        node.getStyleClass().setAll(klase);
    }

    public enum Akcija {
        POTVRDI,
        UREDI
    }

    public record RezultatDijaloga(Akcija akcija, Stranka stranka) {
        public RezultatDijaloga {
            Objects.requireNonNull(akcija, "akcija");
            Objects.requireNonNull(stranka, "stranka");
        }
    }
}
