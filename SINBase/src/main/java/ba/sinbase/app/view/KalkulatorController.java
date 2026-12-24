package ba.sinbase.app.view;

import ba.sinbase.app.pomocne.DijalogPravilaKalkulatora;
import ba.sinbase.app.pomocne.DijalogPotvrde;
import ba.sinbase.app.pomocne.PdfOdrediste;
import ba.sinbase.app.pomocne.FormatiranjeNovca;
import ba.sinbase.app.viewmodel.ObrasciViewModel;
import ba.sinbase.core.domain.Stavka;
import ba.sinbase.core.ponude.ZahtjevPonudeRegistracija;
import ba.sinbase.core.ponude.ZahtjevPonude;
import ba.sinbase.core.ponude.ZahtjevPonudePromjenaVlasnistva;
import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.UlazPromjeneVlasnistva;
import java.math.BigDecimal;
import javafx.stage.FileChooser;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import java.nio.file.Files;
import java.time.LocalDate;
import ba.sinbase.app.tema.ThemeManager;
import ba.sinbase.app.viewmodel.KalkulatorViewModel;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.Pogon;
import ba.sinbase.core.domain.PutarinaObracun;
import ba.sinbase.core.domain.RezultatKalkulacije;
import ba.sinbase.core.domain.UlazKalkulatora;
import ba.sinbase.core.domain.VrstaVozila;
import javafx.collections.FXCollections;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Button;
import javafx.scene.Node;
import javafx.scene.layout.GridPane;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Consumer;

public final class KalkulatorController {
    private static final PseudoClass NEISPRAVNO = PseudoClass.getPseudoClass("invalid");
    private static final String KLJUC_NEPOTVRDJENIH_PRAVILA = "kalkulator.pravila.nepotvrdjena";

    private final KalkulatorViewModel viewModel;
    private final ThemeManager tema;
    private final ResourceBundle poruke;
    private final Consumer<Throwable> obradaGreske;
    private final Obavijesti obavijesti;

    @FXML private ToggleGroup grupaVrste;
    @FXML private ToggleButton putnicko;
    @FXML private ToggleButton teretno;
    @FXML private ToggleButton autobus;
    @FXML private GridPane autobuskaPolja;
    @FXML private TextField masaAutobusa;
    @FXML private TextField mjestaAutobusa;
    @FXML private ComboBox<Integer> osovineAutobusa;
    @FXML private ComboBox<String> razredAutobusa;
    @FXML private ComboBox<Pogon> pogon;
    @FXML private TextField zapremina;
    @FXML private TextField snaga;
    @FXML private TextField godina;
    @FXML private TextField bonusMalus;
    @FXML private ComboBox<String> kategorija;
    @FXML private TextField masa;
    @FXML private TextField nosivost;
    @FXML private TextField osovine;
    @FXML private CheckBox oldtajmer;
    @FXML private CheckBox potvrdaVlasnistva;
    @FXML private CheckBox saobracajna;
    @FXML private CheckBox tablice;
    @FXML private Button dugmeIzracunaj;
    @FXML private Button dugmeOcisti;
    @FXML private VBox forma;
    @FXML private VBox putnickaPolja;
    @FXML private VBox teretnaPolja;
    @FXML private Label poruka;
    @FXML private Label naslovPregleda;
    @FXML private Label opisPregleda;
    @FXML private VBox stavkeRezultata;
    @FXML private Button dugmeIspis;
    @FXML private ToggleGroup grupaModa;
    @FXML private ToggleButton registracija;
    @FXML private ToggleButton promjenaVlasnistva;
    @FXML private HBox izborVrste;
    @FXML private GridPane poljaRegistracije;
    @FXML private VBox poljaPromjene;
    @FXML private Label naslovParametara;
    @FXML private TextField opisVozila;
    @FXML private TextField iznosPolise;
    @FXML private CheckBox promjenaPotvrda;
    @FXML private CheckBox promjenaTablice;
    private ZahtjevPonude ponuda;
    private boolean zastario;

    public KalkulatorController(
            KalkulatorViewModel viewModel,
            ThemeManager tema,
            ResourceBundle poruke,
            Obavijesti obavijesti,
            Consumer<Throwable> obradaGreske) {
        this.viewModel = viewModel;
        this.tema = tema;
        this.poruke = poruke;
        this.obradaGreske = obradaGreske;
        this.obavijesti = obavijesti;
    }

    @FXML
    private void initialize() {
        dugmeIzracunaj.disableProperty().bind(viewModel.racunaProperty());
        dugmeOcisti.disableProperty().bind(viewModel.racunaProperty());
        forma.disableProperty().bind(viewModel.racunaProperty());
        putnicko.setSelected(true);
        pogon.setItems(FXCollections.observableArrayList(Pogon.values()));
        pogon.setConverter(new StringConverter<>() {
            @Override
            public String toString(Pogon vrijednost) {
                return vrijednost == null ? "" : poruke.getString("kalkulator.pogon." + vrijednost.name());
            }

            @Override
            public Pogon fromString(String tekst) {
                throw new UnsupportedOperationException();
            }
        });
        kategorija.setItems(FXCollections.observableArrayList("N1", "N2", "N3"));
        List.of(zapremina, snaga, godina, bonusMalus, masa, nosivost, osovine, masaAutobusa, mjestaAutobusa).forEach(this::poveziUnos);
        pogon.valueProperty().addListener((prop, prije, poslije) -> ukloniGresku(pogon));
        kategorija.valueProperty().addListener((prop, prije, poslije) -> ukloniGresku(kategorija));
        osovineAutobusa.getItems().setAll(2, 3, 4);
        for (int razred = 14; razred >= 1; razred--) {
            razredAutobusa.getItems().add("P" + razred);
        }
        osovineAutobusa.valueProperty().addListener((prop, prije, poslije) -> ukloniGresku(osovineAutobusa));
        razredAutobusa.valueProperty().addListener((prop, prije, poslije) -> ukloniGresku(razredAutobusa));
        grupaVrste.selectedToggleProperty().addListener((prop, prije, poslije) -> {
            if (poslije == null) {
                grupaVrste.selectToggle(prije);
                return;
            }
            boolean autobusOdabran = poslije == autobus;
            prikazi(putnickaPolja, poslije != teretno);
            prikazi(teretnaPolja, poslije == teretno);
            prikazi(autobuskaPolja, autobusOdabran);
            prikazi(bonusMalus, !autobusOdabran);
            prikazi(razredAutobusa, autobusOdabran);
            unosPromijenjen();
        });
        autobus.disableProperty().bind(viewModel.racunaProperty());
        putnicko.disableProperty().bind(viewModel.racunaProperty());
        teretno.disableProperty().bind(viewModel.racunaProperty());
        List.of(oldtajmer, potvrdaVlasnistva, saobracajna, tablice).forEach(
                polje -> polje.selectedProperty().addListener((prop, prije, poslije) -> unosPromijenjen()));
        registracija.setSelected(true);
        registracija.disableProperty().bind(viewModel.racunaProperty());
        promjenaVlasnistva.disableProperty().bind(viewModel.racunaProperty());
        grupaModa.selectedToggleProperty().addListener((prop, prije, poslije) -> {
            if (poslije == null) {
                grupaModa.selectToggle(prije);
                return;
            }
            boolean promjena = poslije == promjenaVlasnistva;
            prikazi(izborVrste, !promjena);
            prikazi(poljaRegistracije, !promjena);
            prikazi(poljaPromjene, promjena);
            naslovParametara.setText(poruke.getString(promjena
                    ? "kalkulator.promjena.dodatne" : "kalkulator.parametri"));
            ukloniRezultat();
        });
        iznosPolise.textProperty().addListener((prop, prije, poslije) -> {
            oznaci(iznosPolise, false);
            unosPromijenjen();
        });
        opisVozila.textProperty().addListener((prop, prije, poslije) -> {
            oznaci(opisVozila, false);
            if (!zastario && ponuda instanceof ZahtjevPonudePromjenaVlasnistva promjena) {
                ponuda = new ZahtjevPonudePromjenaVlasnistva(
                        promjena.ulaz(), poslije.strip(), promjena.rezultat());
                sakrijPoruku();
            }
        });
        List.of(promjenaPotvrda, promjenaTablice).forEach(polje ->
                polje.selectedProperty().addListener((prop, prije, poslije) -> unosPromijenjen()));
        viewModel.racunaProperty().addListener((prop, prije, poslije) -> osvjeziIspis());
    }

    @FXML
    private void izracunaj() {
        ukloniRezultat();
        if (promjenaVlasnistva.isSelected()) {
            izracunajPromjenu();
            return;
        }
        VrstaVozila vrsta = autobus.isSelected() ? VrstaVozila.AUTOBUS
                : teretno.isSelected() ? VrstaVozila.TERETNO : VrstaVozila.PUTNICKO;
        List<TextField> obaveznaPolja = switch (vrsta) {
            case PUTNICKO -> List.of(zapremina, snaga, godina, bonusMalus);
            case TERETNO -> List.of(zapremina, godina, bonusMalus, masa, nosivost);
            case AUTOBUS -> List.of(zapremina, snaga, godina, masaAutobusa, mjestaAutobusa);
        };
        boolean unosJeIspravan = true;
        for (TextField polje : obaveznaPolja) {
            boolean neispravno = !jeCijeliBroj(polje.getText())
                    || vrsta == VrstaVozila.AUTOBUS && cijeliBroj(polje) <= 0;
            oznaci(polje, neispravno);
            unosJeIspravan &= !neispravno;
        }
        oznaci(pogon, pogon.getValue() == null);
        unosJeIspravan &= pogon.getValue() != null;
        if (vrsta == VrstaVozila.TERETNO) {
            oznaci(kategorija, kategorija.getValue() == null);
            unosJeIspravan &= kategorija.getValue() != null;
            boolean osovineNeispravne = osovine.getText() != null && !osovine.getText().isBlank()
                    && !jeCijeliBroj(osovine.getText());
            oznaci(osovine, osovineNeispravne);
            unosJeIspravan &= !osovineNeispravne;
        }
        if (vrsta == VrstaVozila.AUTOBUS) {
            oznaci(osovineAutobusa, osovineAutobusa.getValue() == null);
            oznaci(razredAutobusa, razredAutobusa.getValue() == null);
            unosJeIspravan &= osovineAutobusa.getValue() != null && razredAutobusa.getValue() != null;
        }
        if (!unosJeIspravan) {
            prikaziPoruku("kalkulator.unos.greska", false);
            List<Node> redoslijed = new java.util.ArrayList<>();
            redoslijed.add(pogon);
            redoslijed.addAll(obaveznaPolja);
            redoslijed.addAll(switch (vrsta) {
                case PUTNICKO -> List.of();
                case TERETNO -> List.of(kategorija, osovine);
                case AUTOBUS -> List.of(osovineAutobusa, razredAutobusa);
            });
            redoslijed.stream().filter(polje -> polje.getPseudoClassStates().contains(NEISPRAVNO))
                    .findFirst().ifPresent(Node::requestFocus);
            return;
        }

        UlazKalkulatora ulaz = new UlazKalkulatora(
                vrsta,
                pogon.getValue(),
                cijeliBroj(godina),
                cijeliBroj(zapremina),
                vrsta != VrstaVozila.TERETNO ? cijeliBroj(snaga) : null,
                switch (vrsta) {
                    case PUTNICKO -> null;
                    case TERETNO -> cijeliBroj(masa);
                    case AUTOBUS -> cijeliBroj(masaAutobusa);
                },
                vrsta == VrstaVozila.TERETNO ? cijeliBroj(nosivost) : null,
                switch (vrsta) {
                    case PUTNICKO -> null;
                    case TERETNO -> jeCijeliBroj(osovine.getText()) ? cijeliBroj(osovine) : null;
                    case AUTOBUS -> osovineAutobusa.getValue();
                },
                vrsta == VrstaVozila.AUTOBUS ? cijeliBroj(mjestaAutobusa) : null,
                vrsta == VrstaVozila.AUTOBUS ? cijeliBroj(razredAutobusa.getValue().substring(1))
                        : cijeliBroj(bonusMalus),
                oldtajmer.isSelected(),
                PutarinaObracun.UKUPNO,
                potvrdaVlasnistva.isSelected(),
                saobracajna.isSelected(),
                tablice.isSelected());
        prikaziPoruku("kalkulator.izracunavanje", true);
        viewModel.izracunaj(ulaz, rezultat -> prikaziRezultat(
                new ZahtjevPonudeRegistracija(ulaz, rezultat)), this::greskaIzracuna);
    }

    private void izracunajPromjenu() {
        String opis = opisVozila.getText().strip();
        String iznos = iznosPolise.getText().strip();
        Novac polisa;
        try {
            if (!iznos.matches("[0-9]+([,.][0-9]{1,2})?")) {
                throw new NumberFormatException();
            }
            polisa = new Novac(new BigDecimal(iznos.replace(',', '.')).movePointRight(2).longValueExact());
        } catch (NumberFormatException | ArithmeticException greska) {
            oznaci(iznosPolise, true);
            iznosPolise.requestFocus();
            prikaziPoruku("kalkulator.promjena.polisa.greska", false);
            return;
        }

        var ulaz = new UlazPromjeneVlasnistva(promjenaPotvrda.isSelected(), promjenaTablice.isSelected(), polisa);
        prikaziPoruku("kalkulator.izracunavanje", true);
        viewModel.izracunaj(ulaz, rezultat -> prikaziRezultat(
                new ZahtjevPonudePromjenaVlasnistva(ulaz, opis, rezultat)), this::greskaIzracuna);
    }

    private void greskaIzracuna(Throwable greska) {
        sakrijPoruku();
        if (promjenaVlasnistva.isSelected() && greska instanceof ArithmeticException) {
            oznaci(iznosPolise, true);
            iznosPolise.requestFocus();
            prikaziPoruku("kalkulator.promjena.polisa.previsoka", false);
            return;
        }
        prikaziGresku(greska);
    }

    @FXML
    private void ocisti() {
        ukloniRezultat();
        if (promjenaVlasnistva.isSelected()) {
            opisVozila.clear();
            iznosPolise.clear();
            promjenaPotvrda.setSelected(false);
            promjenaTablice.setSelected(false);
            oznaci(opisVozila, false);
            oznaci(iznosPolise, false);
            return;
        }
        pogon.setValue(null);
        List.of(zapremina, snaga, godina, bonusMalus, masa, nosivost, osovine, masaAutobusa, mjestaAutobusa)
                .forEach(polje -> polje.clear());
        kategorija.setValue(null);
        osovineAutobusa.setValue(null);
        razredAutobusa.setValue(null);
        oznaci(osovineAutobusa, false);
        oznaci(razredAutobusa, false);
        oldtajmer.setSelected(false);
        potvrdaVlasnistva.setSelected(false);
        saobracajna.setSelected(false);
        tablice.setSelected(false);
        sakrijPoruku();
        List.of(zapremina, snaga, godina, bonusMalus, masa, nosivost, osovine, masaAutobusa, mjestaAutobusa)
                .forEach(polje -> oznaci(polje, false));
        oznaci(pogon, false);
        oznaci(kategorija, false);
    }

    private void prikaziRezultat(ZahtjevPonude zahtjev) {
        ponuda = zahtjev;
        RezultatKalkulacije rezultat = zahtjev.rezultat();
        zastario = false;
        sakrijPoruku();
        prikazi(stavkeRezultata, true);
        naslovPregleda.setText(poruke.getString("kalkulator.ukupno")
                + " " + FormatiranjeNovca.formatiraj(rezultat.ukupno()));
        prikazi(opisPregleda, false);
        dodajRed(poruke.getString("kalkulator.stavka.naziv"),
                poruke.getString("kalkulator.stavka.iznos"), true);
        for (Stavka stavka : rezultat.stavke()) {
            dodajRed(stavka.naziv(), FormatiranjeNovca.formatiraj(stavka.iznos()), false);
        }
        osvjeziIspis();
    }

    private void dodajRed(String naziv, String iznos, boolean zaglavlje) {
        Label lijevo = new Label(naziv);
        lijevo.setWrapText(true);
        lijevo.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lijevo, Priority.ALWAYS);
        Label desno = new Label(iznos);
        desno.getStyleClass().add("body-strong");
        if (zaglavlje) {
            lijevo.getStyleClass().add("body-strong");
        }
        stavkeRezultata.getChildren().add(new HBox(12, lijevo, desno));
    }

    @FXML
    private void ispis() {
        if (ponuda == null || zastario || viewModel.racunaProperty().get()) {
            return;
        }
        if (ponuda instanceof ZahtjevPonudePromjenaVlasnistva promjena && promjena.opisVozila().isBlank()) {
            oznaci(opisVozila, true);
            opisVozila.requestFocus();
            prikaziPoruku("kalkulator.promjena.opis.greska", false);
            return;
        }
        Window vlasnik = dugmeIspis.getScene().getWindow();
        FileChooser odabir = new FileChooser();
        odabir.setInitialDirectory(PdfOdrediste.pocetniFolder());
        odabir.setTitle(poruke.getString("kalkulator.ponuda.sacuvaj"));
        String naziv = ponuda instanceof ZahtjevPonudePromjenaVlasnistva
                ? "ponuda-promjena-vlasnistva-" : "ponuda-registracije-";
        odabir.setInitialFileName(naziv + LocalDate.now() + ".pdf");
        odabir.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                poruke.getString("obrasci.pdf.datoteke"), "*.pdf"));
        var datoteka = odabir.showSaveDialog(vlasnik);
        if (datoteka == null) {
            return;
        }
        var putanja = ObrasciViewModel.putanjaPdfa(datoteka.toPath());
        boolean postoji = Files.exists(putanja);
        if (postoji && !DijalogPotvrde.prikazi(vlasnik, tema, poruke,
                "backup.prepisi.naslov", "obrasci.pdf.prepisi", "backup.prepisi.potvrdi", null)) {
            return;
        }
        viewModel.sacuvajPonudu(ponuda, putanja, postoji,
                () -> obavijesti.uspjeh(poruke.getString("kalkulator.ponuda.sacuvana")), greska -> {
                    if (greska instanceof java.io.IOException) {
                        prikaziPoruku("obrasci.pdf.greskaCuvanja", false);
                    } else {
                        prikaziGresku(greska);
                    }
                });
    }

    private void osvjeziIspis() {
        dugmeIspis.setDisable(ponuda == null || zastario || viewModel.racunaProperty().get());
    }

    private void unosPromijenjen() {
        sakrijPoruku();
        if (ponuda != null) {
            zastario = true;
            osvjeziIspis();
            prikaziPoruku("kalkulator.rezultat.zastario", false);
        }
    }

    private void ukloniRezultat() {
        ponuda = null;
        zastario = false;
        stavkeRezultata.getChildren().clear();
        prikazi(stavkeRezultata, false);
        naslovPregleda.setText(poruke.getString("kalkulator.pregled.prazno"));
        prikazi(opisPregleda, true);
        sakrijPoruku();
        osvjeziIspis();
    }

    private void prikaziGresku(Throwable greska) {
        if (greska instanceof PoslovnaGreska poslovna) {
            if (KLJUC_NEPOTVRDJENIH_PRAVILA.equals(poslovna.kljucPoruke())) {
                DijalogPravilaKalkulatora.prikazi(
                        poruka.getScene().getWindow(), tema, poruke);
                return;
            }
            prikaziTekstPoruke(poslovna.porukaKorisniku(), "message-error");
        } else {
            obradaGreske.accept(greska);
        }
    }

    private void prikaziPoruku(String kljuc, boolean uspjeh) {
        prikaziTekstPoruke(poruke.getString(kljuc), uspjeh ? "message-success" : "message-error");
    }

    private void prikaziTekstPoruke(String tekst, String stil) {
        poruka.setText(tekst);
        poruka.getStyleClass().removeAll("message-success", "message-error");
        poruka.getStyleClass().add(stil);
        prikazi(poruka, true);
    }

    private void sakrijPoruku() {
        poruka.setText("");
        prikazi(poruka, false);
    }

    private void prikazi(Node polje, boolean vidljivo) {
        polje.setVisible(vidljivo);
        polje.setManaged(vidljivo);
    }

    private void poveziUnos(TextField polje) {
        polje.textProperty().addListener((prop, prije, poslije) -> {
            if (poslije == null || poslije.isBlank() || jeCijeliBroj(poslije)) {
                polje.pseudoClassStateChanged(NEISPRAVNO, false);
            }
            unosPromijenjen();
        });
    }

    private void oznaci(TextField polje, boolean neispravno) {
        polje.pseudoClassStateChanged(NEISPRAVNO, neispravno);
    }

    private void oznaci(ComboBox<?> polje, boolean neispravno) {
        polje.pseudoClassStateChanged(NEISPRAVNO, neispravno);
    }

    private void ukloniGresku(ComboBox<?> polje) {
        polje.pseudoClassStateChanged(NEISPRAVNO, false);
        unosPromijenjen();
    }

    private boolean jeCijeliBroj(String tekst) {
        if (tekst == null || !tekst.strip().matches("[0-9]+")) {
            return false;
        }
        try {
            Integer.parseInt(tekst.strip());
            return true;
        } catch (NumberFormatException greska) {
            return false;
        }
    }

    private int cijeliBroj(TextField polje) {
        return cijeliBroj(polje.getText());
    }

    private int cijeliBroj(String tekst) {
        return Integer.parseInt(tekst.strip());
    }
}
