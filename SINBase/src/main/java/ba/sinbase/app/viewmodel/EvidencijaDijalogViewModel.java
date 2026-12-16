package ba.sinbase.app.viewmodel;

import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.OsiguravajucaKuca;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.core.domain.VrstaVozilaStranke;
import ba.sinbase.core.evidencija.EvidencijaStranakaService;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableMap;
import javafx.concurrent.Task;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class EvidencijaDijalogViewModel implements AutoCloseable {
    private final EvidencijaStranakaService evidencijaService;
    private final Consumer<Throwable> obradaGreske;
    private final Stranka original;
    private final Rezim rezim;
    private final Set<String> brojeviPolisaUUpotrebi;
    private final StringProperty brojPolise = new SimpleStringProperty();
    private final StringProperty ime = new SimpleStringProperty();
    private final StringProperty prezime = new SimpleStringProperty();
    private final StringProperty telefon = new SimpleStringProperty();
    private final StringProperty imeVozila = new SimpleStringProperty();
    private final StringProperty cijena = new SimpleStringProperty();
    private final StringProperty napomena = new SimpleStringProperty();
    private final SimpleObjectProperty<OsiguravajucaKuca> osiguravajucaKuca =
            new SimpleObjectProperty<>();
    private final SimpleObjectProperty<VrstaVozilaStranke> vrstaVozila =
            new SimpleObjectProperty<>();
    private final SimpleObjectProperty<LocalDate> pocetakRegistracije =
            new SimpleObjectProperty<>();
    private final SimpleObjectProperty<LocalDate> krajRegistracije =
            new SimpleObjectProperty<>();
    private final BooleanProperty provjerava = new SimpleBooleanProperty(false);
    private final ObservableMap<String, String> greske = FXCollections.observableHashMap();
    private final ObservableMap<String, String> greskeZaPrikaz =
            FXCollections.unmodifiableObservableMap(greske);
    private final SimpleObjectProperty<Stranka> rezultat = new SimpleObjectProperty<>();
    private final ExecutorService izvrsilac = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "sinbase-provjera-evidencije");
        thread.setDaemon(true);
        return thread;
    });
    private Task<Optional<Stranka>> aktivniZadatak;
    private boolean zatvoren;

    public EvidencijaDijalogViewModel(
            EvidencijaStranakaService evidencijaService,
            Stranka original,
            Rezim rezim,
            Set<String> brojeviPolisaUUpotrebi,
            Consumer<Throwable> obradaGreske) {
        this.evidencijaService = Objects.requireNonNull(evidencijaService, "evidencijaService");
        this.original = original;
        this.rezim = Objects.requireNonNull(rezim, "rezim");
        this.brojeviPolisaUUpotrebi =
                Set.copyOf(Objects.requireNonNull(brojeviPolisaUUpotrebi, "brojeviPolisaUUpotrebi"));
        this.obradaGreske = Objects.requireNonNull(obradaGreske, "obradaGreske");
        if (rezim != Rezim.DODAVANJE && original == null) {
            throw new IllegalArgumentException("Za uređivanje i uvid potreban je postojeći zapis.");
        }
        popuni(original);
    }

    public StringProperty brojPoliseProperty() {
        return brojPolise;
    }

    public StringProperty imeProperty() {
        return ime;
    }

    public StringProperty prezimeProperty() {
        return prezime;
    }

    public StringProperty telefonProperty() {
        return telefon;
    }

    public StringProperty imeVozilaProperty() {
        return imeVozila;
    }

    public StringProperty cijenaProperty() {
        return cijena;
    }

    public StringProperty napomenaProperty() {
        return napomena;
    }

    public SimpleObjectProperty<OsiguravajucaKuca> osiguravajucaKucaProperty() {
        return osiguravajucaKuca;
    }

    public SimpleObjectProperty<VrstaVozilaStranke> vrstaVozilaProperty() {
        return vrstaVozila;
    }

    public SimpleObjectProperty<LocalDate> pocetakRegistracijeProperty() {
        return pocetakRegistracije;
    }

    public SimpleObjectProperty<LocalDate> krajRegistracijeProperty() {
        return krajRegistracije;
    }

    public BooleanProperty provjeravaProperty() {
        return provjerava;
    }

    public ObservableMap<String, String> greske() {
        return greskeZaPrikaz;
    }

    public SimpleObjectProperty<Stranka> rezultatProperty() {
        return rezultat;
    }

    public Rezim rezim() {
        return rezim;
    }

    public Stranka original() {
        return original;
    }

    public boolean brojPoliseZakljucan() {
        return rezim != Rezim.DODAVANJE;
    }

    public void potvrdi() {
        if (zatvoren || rezim == Rezim.UVID || provjerava.get()) {
            return;
        }
        greske.clear();
        Optional<Stranka> stranka = sastaviStranku();
        if (stranka.isEmpty()) {
            return;
        }
        provjerava.set(true);
        Task<Optional<Stranka>> zadatak = new Task<>() {
            @Override
            protected Optional<Stranka> call() {
                if (rezim == Rezim.DODAVANJE
                        && brojeviPolisaUUpotrebi.contains(stranka.orElseThrow().brojPolise())) {
                    return Optional.empty();
                }
                if (rezim == Rezim.DODAVANJE
                        && evidencijaService.pronadji(stranka.orElseThrow().brojPolise()).isPresent()) {
                    return Optional.empty();
                }
                return stranka;
            }
        };
        aktivniZadatak = zadatak;
        zadatak.setOnSucceeded(dogadaj -> {
            if (zatvoren) {
                return;
            }
            provjerava.set(false);
            Optional<Stranka> validiranaStranka = zadatak.getValue();
            if (validiranaStranka.isEmpty()) {
                greske.put("brojPolise", "evidencija.dialog.greska.brojPoliseZauzet");
                return;
            }
            rezultat.set(validiranaStranka.orElseThrow());
        });
        zadatak.setOnFailed(dogadaj -> {
            if (zatvoren) {
                return;
            }
            provjerava.set(false);
            obradaGreske.accept(zadatak.getException());
        });
        izvrsilac.execute(zadatak);
    }

    @Override
    public void close() {
        zatvoren = true;
        if (aktivniZadatak != null) {
            aktivniZadatak.cancel(true);
        }
        izvrsilac.shutdownNow();
    }

    static Optional<Novac> parsirajCijenu(String tekst) {
        if (tekst == null || !tekst.matches("[0-9]{1,8},[0-9]{2}")) {
            return Optional.empty();
        }
        int zarez = tekst.indexOf(',');
        try {
            long km = Long.parseLong(tekst.substring(0, zarez));
            long fening = Long.parseLong(tekst.substring(zarez + 1));
            long ukupno = Math.addExact(Math.multiplyExact(km, 100), fening);
            if (ukupno > 9_999_999_999L) {
                return Optional.empty();
            }
            return Optional.of(new Novac(ukupno));
        } catch (ArithmeticException | NumberFormatException greska) {
            return Optional.empty();
        }
    }

    private Optional<Stranka> sastaviStranku() {
        boolean validno = true;
        validno &= provjeriTekst("brojPolise", brojPolise.get(), 30, true);
        validno &= provjeriTekst("ime", ime.get(), 50, true);
        validno &= provjeriTekst("prezime", prezime.get(), 60, true);
        validno &= provjeriOpcioniTekst("telefon", telefon.get(), 20);
        validno &= provjeriTekst("imeVozila", imeVozila.get(), 255, true);
        validno &= provjeriOpcioniTekst("napomena", napomena.get(), 255);
        validno &= provjeriIzbor("osiguravajucaKuca", osiguravajucaKuca.get(),
                "evidencija.dialog.greska.osiguravajucaKuca");
        validno &= provjeriIzbor("vrstaVozila", vrstaVozila.get(),
                "evidencija.dialog.greska.vrstaVozila");
        validno &= provjeriDatum("pocetakRegistracije", pocetakRegistracije.get());
        validno &= provjeriDatum("krajRegistracije", krajRegistracije.get());

        Optional<Novac> iznos = parsirajCijenu(cijena.get());
        if (iznos.isEmpty()) {
            greske.put("cijena", "evidencija.dialog.greska.cijena");
            validno = false;
        }
        if (pocetakRegistracije.get() != null
                && krajRegistracije.get() != null
                && krajRegistracije.get().isBefore(pocetakRegistracije.get())) {
            greske.put("krajRegistracije", "evidencija.dialog.greska.period");
            validno = false;
        }
        if (!validno) {
            return Optional.empty();
        }

        try {
            return Optional.of(new Stranka(
                    brojPolise.get().trim(),
                    ime.get().trim(),
                    prezime.get().trim(),
                    praznoJe(telefon.get()) ? null : telefon.get().trim(),
                    osiguravajucaKuca.get(),
                    vrstaVozila.get(),
                    imeVozila.get().trim(),
                    pocetakRegistracije.get(),
                    krajRegistracije.get(),
                    iznos.orElseThrow(),
                    praznoJe(napomena.get()) ? null : napomena.get().trim()));
        } catch (PoslovnaGreska greskaZaPodatke) {
            mapirajGresku(greskaZaPodatke);
            return Optional.empty();
        }
    }

    private void popuni(Stranka stranka) {
        if (stranka == null) {
            cijena.set("0,00");
            return;
        }
        brojPolise.set(stranka.brojPolise());
        ime.set(stranka.ime());
        prezime.set(stranka.prezime());
        telefon.set(stranka.brojTelefona() == null ? "" : stranka.brojTelefona());
        imeVozila.set(stranka.imeVozila());
        cijena.set(formatirajCijenu(stranka.cijenaRegistracije()));
        napomena.set(stranka.napomena() == null ? "" : stranka.napomena());
        osiguravajucaKuca.set(stranka.osiguravajucaKuca());
        vrstaVozila.set(stranka.vrstaVozila());
        pocetakRegistracije.set(stranka.pocetakRegistracije());
        krajRegistracije.set(stranka.krajRegistracije());
    }

    private boolean provjeriTekst(String polje, String vrijednost, int maksimum, boolean obavezno) {
        if (vrijednost == null || (obavezno && vrijednost.isBlank())) {
            greske.put(polje, "evidencija.dialog.greska." + polje);
            return false;
        }
        if (vrijednost.codePointCount(0, vrijednost.length()) > maksimum) {
            greske.put(polje, "evidencija.dialog.greska.duzina");
            return false;
        }
        return true;
    }

    private boolean provjeriOpcioniTekst(String polje, String vrijednost, int maksimum) {
        if (praznoJe(vrijednost)) {
            return true;
        }
        return provjeriTekst(polje, vrijednost, maksimum, false);
    }

    private boolean provjeriIzbor(String polje, Object vrijednost, String kljucGreske) {
        if (vrijednost == null) {
            greske.put(polje, kljucGreske);
            return false;
        }
        return true;
    }

    private boolean provjeriDatum(String polje, LocalDate vrijednost) {
        if (vrijednost == null) {
            greske.put(polje, "evidencija.dialog.greska.datum");
            return false;
        }
        return true;
    }

    private void mapirajGresku(PoslovnaGreska greskaZaPodatke) {
        String polje = switch (greskaZaPodatke.kljucPoruke()) {
            case "evidencija.stranka.broj_polise_obavezan" -> "brojPolise";
            case "evidencija.stranka.ime_obavezno" -> "ime";
            case "evidencija.stranka.prezime_obavezno" -> "prezime";
            case "evidencija.stranka.telefon_neispravan" -> "telefon";
            case "evidencija.stranka.osiguravajuca_kuca_obavezna" -> "osiguravajucaKuca";
            case "evidencija.stranka.vrsta_vozila_obavezna" -> "vrstaVozila";
            case "evidencija.stranka.ime_vozila_obavezno" -> "imeVozila";
            case "evidencija.stranka.datum_obavezan" -> "pocetakRegistracije";
            case "evidencija.stranka.cijena_obavezna",
                 "evidencija.stranka.cijena_neispravna" -> "cijena";
            case "evidencija.stranka.napomena_predugacka" -> "napomena";
            case "evidencija.stranka.neispravan_period_registracije" -> "krajRegistracije";
            default -> "brojPolise";
        };
        greske.put(polje, "evidencija.dialog.greska." + polje);
    }

    private static String formatirajCijenu(Novac novac) {
        return (novac.fening() / 100) + ","
                + String.format(java.util.Locale.ROOT, "%02d", novac.fening() % 100);
    }

    private static boolean praznoJe(String vrijednost) {
        return vrijednost == null || vrijednost.isBlank();
    }

    public enum Rezim {
        DODAVANJE,
        UREDJIVANJE,
        UVID
    }
}
