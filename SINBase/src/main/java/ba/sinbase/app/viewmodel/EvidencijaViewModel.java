package ba.sinbase.app.viewmodel;

import ba.sinbase.app.viewmodel.ObavjestenjaViewModel.StavkaObavjestenja;
import ba.sinbase.app.viewmodel.ObavjestenjaViewModel.Status;
import ba.sinbase.core.domain.OsiguravajucaKuca;
import ba.sinbase.core.domain.PoljeSortiranjaStranaka;
import ba.sinbase.core.domain.PromjenaEvidencije;
import ba.sinbase.core.domain.SortiranjeStranaka;
import ba.sinbase.core.domain.SmjerSortiranja;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.core.domain.VrstaVozilaStranke;
import ba.sinbase.core.evidencija.EvidencijaStranakaService;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyListProperty;
import javafx.beans.property.ReadOnlyListWrapper;
import javafx.beans.property.ReadOnlyLongProperty;
import javafx.beans.property.ReadOnlyLongWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.concurrent.Task;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class EvidencijaViewModel implements AutoCloseable {
    private final EvidencijaStranakaService evidencijaService;
    private final ObavjestenjaViewModel obavjestenjaViewModel;
    private final Consumer<Throwable> obradaGreske;
    private final BooleanSupplier bazaSeKopira;
    private final Map<OsiguravajucaKuca, String> naziviKuca;
    private final Map<VrstaVozilaStranke, String> naziviVrstaVozila;
    private final ReadOnlyListWrapper<Stranka> stranke =
            new ReadOnlyListWrapper<>(FXCollections.observableArrayList());
    private final ReadOnlyBooleanWrapper ucitava = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyBooleanWrapper cuva = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyBooleanWrapper sacuvano = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyBooleanWrapper ucitano = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyBooleanWrapper praznaEvidencija = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyBooleanWrapper nemaRezultata = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyIntegerWrapper brojRezultata = new ReadOnlyIntegerWrapper();
    private final ReadOnlyLongWrapper statusVerzija = new ReadOnlyLongWrapper();
    private final ReadOnlyListWrapper<PromjenaEvidencije> promjeneNaCekanju =
            new ReadOnlyListWrapper<>(FXCollections.observableArrayList());
    private final ListChangeListener<StavkaObavjestenja> slusacObavjestenja;
    private final ExecutorService izvrsilac = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "sinbase-ucitavanje-evidencije");
        thread.setDaemon(true);
        return thread;
    });
    private RezultatUcitavanja rezultatUcitavanja = new RezultatUcitavanja(
            List.of(), List.of(), "", SortiranjeStranaka.podrazumijevano());
    private Map<String, Status> statusiPoBrojuPolise = Map.of();
    private SortiranjeStranaka sortiranje = SortiranjeStranaka.podrazumijevano();
    private String izrazPretrage = "";
    private Task<RezultatUcitavanja> aktivniZadatak;
    private long redniBrojZahtjeva;
    private boolean zatvoren;

    public EvidencijaViewModel(
            EvidencijaStranakaService evidencijaService,
            ObavjestenjaViewModel obavjestenjaViewModel,
            ResourceBundle poruke,
            BooleanSupplier bazaSeKopira,
            Consumer<Throwable> obradaGreske) {
        this.evidencijaService = Objects.requireNonNull(evidencijaService, "evidencijaService");
        this.obavjestenjaViewModel =
                Objects.requireNonNull(obavjestenjaViewModel, "obavjestenjaViewModel");
        this.bazaSeKopira = Objects.requireNonNull(bazaSeKopira, "bazaSeKopira");
        this.obradaGreske = Objects.requireNonNull(obradaGreske, "obradaGreske");
        slusacObavjestenja =
                promjena -> postaviStatuse(this.obavjestenjaViewModel.obavjestenjaProperty().get());
        ResourceBundle tekstovi = Objects.requireNonNull(poruke, "poruke");
        naziviKuca = naziviKuca(tekstovi);
        naziviVrstaVozila = naziviVrstaVozila(tekstovi);
        this.obavjestenjaViewModel.obavjestenjaProperty().addListener(slusacObavjestenja);
        postaviStatuse(this.obavjestenjaViewModel.obavjestenjaProperty().get());
    }

    public ReadOnlyListProperty<Stranka> strankeProperty() {
        return stranke.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty ucitavaProperty() {
        return ucitava.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty ucitanoProperty() {
        return ucitano.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty praznaEvidencijaProperty() {
        return praznaEvidencija.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty nemaRezultataProperty() {
        return nemaRezultata.getReadOnlyProperty();
    }

    public ReadOnlyIntegerProperty brojRezultataProperty() {
        return brojRezultata.getReadOnlyProperty();
    }

    public ReadOnlyLongProperty statusVerzijaProperty() {
        return statusVerzija.getReadOnlyProperty();
    }

    public ReadOnlyListProperty<PromjenaEvidencije> promjeneNaCekanjuProperty() {
        return promjeneNaCekanju.getReadOnlyProperty();
    }

    public ReadOnlyIntegerProperty pragProperty() {
        return obavjestenjaViewModel.pragProperty();
    }

    public ReadOnlyObjectProperty<LocalDate> danasProperty() {
        return obavjestenjaViewModel.danasProperty();
    }

    public String izrazPretrage() {
        return izrazPretrage;
    }

    public String nazivKuce(OsiguravajucaKuca kuca) {
        return naziviKuca.get(Objects.requireNonNull(kuca, "kuca"));
    }

    public String nazivVrsteVozila(VrstaVozilaStranke vrsta) {
        return naziviVrstaVozila.get(Objects.requireNonNull(vrsta, "vrsta"));
    }

    public Status statusZa(Stranka stranka) {
        return statusiPoBrojuPolise.get(Objects.requireNonNull(stranka, "stranka").brojPolise());
    }

    public ReadOnlyBooleanProperty cuvaProperty() {
        return cuva.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty sacuvanoProperty() {
        return sacuvano.getReadOnlyProperty();
    }

    public boolean imaNesacuvanihIzmjena() {
        return !promjeneNaCekanju.isEmpty();
    }

    public boolean imaIzmjenuZa(Stranka stranka) {
        return indeksNacrta(stranka) >= 0;
    }

    public EvidencijaDijalogViewModel napraviDijalogViewModel(
            Stranka original, EvidencijaDijalogViewModel.Rezim rezim) {
        int indeks = indeksNacrta(original);
        boolean sacuvanZapis = original != null
                && (indeks < 0 || promjeneNaCekanju.get(indeks).prije() != null);
        return new EvidencijaDijalogViewModel(original, rezim, sacuvanZapis);
    }

    public void prijaviGresku(Throwable greska) {
        obradaGreske.accept(Objects.requireNonNull(greska, "greska"));
    }

    public void dodajNacrt(Stranka stranka) {
        promjeneNaCekanju.add(new PromjenaEvidencije(null, Objects.requireNonNull(stranka)));
        osvjeziNacrte();
    }

    public void azurirajNacrt(Stranka original, Stranka izmijenjena) {
        int indeks = indeksNacrta(original);
        Stranka prije = indeks < 0 ? original : promjeneNaCekanju.get(indeks).prije();
        if (izmijenjena.equals(prije)) {
            if (indeks >= 0) {
                promjeneNaCekanju.remove(indeks);
            }
        } else if (indeks < 0) {
            promjeneNaCekanju.add(new PromjenaEvidencije(prije, izmijenjena));
        } else {
            promjeneNaCekanju.set(indeks, new PromjenaEvidencije(prije, izmijenjena));
        }
        osvjeziNacrte();
    }

    public void obrisiNacrt(Stranka stranka) {
        int indeks = indeksNacrta(stranka);
        if (indeks < 0) {
            promjeneNaCekanju.add(new PromjenaEvidencije(stranka, null));
        } else {
            Stranka prije = promjeneNaCekanju.get(indeks).prije();
            if (prije == null) {
                promjeneNaCekanju.remove(indeks);
            } else {
                promjeneNaCekanju.set(indeks, new PromjenaEvidencije(prije, null));
            }
        }
        osvjeziNacrte();
    }

    public void odbaciPromjene() {
        promjeneNaCekanju.clear();
        osvjeziNacrte();
        pokreniUcitavanje();
    }

    public void sacuvajPromjene() {
        if (zatvoren || cuva.get() || promjeneNaCekanju.isEmpty()) {
            return;
        }
        cuva.set(true);
        List<PromjenaEvidencije> promjene = promjeneNaCekanju.stream()
                // Brisanje oslobađa broj polise koji novi zapis može koristiti u istoj transakciji.
                .sorted(Comparator.comparing(promjena -> promjena.poslije() != null))
                .toList();
        Task<Void> zadatak = new Task<>() {
            @Override
            protected Void call() {
                evidencijaService.sacuvajPromjene(promjene);
                return null;
            }
        };
        zadatak.setOnSucceeded(dogadaj -> {
            rezultatUcitavanja = primijeniNacrte(rezultatUcitavanja);
            promjeneNaCekanju.clear();
            prikaziZapise();
            sacuvano.set(true);
            pokreniUcitavanje();
            obavjestenjaViewModel.osvjezi();
            cuva.set(false);
        });
        zadatak.setOnFailed(dogadaj -> {
            cuva.set(false);
            prijaviGresku(zadatak.getException());
        });
        izvrsilac.execute(zadatak);
    }

    private int indeksNacrta(Stranka stranka) {
        if (stranka != null) {
            for (int i = 0; i < promjeneNaCekanju.size(); i++) {
                // Duplikati mogu biti na čekanju. Odabrani red određuje konkretan nacrt.
                if (promjeneNaCekanju.get(i).poslije() == stranka) {
                    return i;
                }
            }
        }
        return -1;
    }

    private void osvjeziNacrte() {
        sacuvano.set(false);
        prikaziZapise();
    }

    public void ponovoUcitaj() {
        ucitano.set(false);
        pokreniUcitavanje();
    }

    public void ucitaj() {
        pokreniUcitavanje();
    }

    public void pretrazi(String izraz) {
        izrazPretrage = Objects.requireNonNull(izraz, "izraz");
        pokreniUcitavanje();
    }

    public void sortiraj(PoljeSortiranjaStranaka polje, SmjerSortiranja smjer) {
        sortiranje = new SortiranjeStranaka(
                Objects.requireNonNull(polje, "polje"),
                Objects.requireNonNull(smjer, "smjer"));
        pokreniUcitavanje();
    }

    @Override
    public void close() {
        zatvoren = true;
        redniBrojZahtjeva++;
        if (aktivniZadatak != null) {
            aktivniZadatak.cancel(true);
        }
        izvrsilac.shutdownNow();
        obavjestenjaViewModel.obavjestenjaProperty().removeListener(slusacObavjestenja);
    }

    static List<Stranka> filtriraj(List<Stranka> zapisi, String izraz) {
        Objects.requireNonNull(zapisi, "zapisi");
        String trazeniTekst = normalizuj(Objects.requireNonNull(izraz, "izraz"));
        if (trazeniTekst.isEmpty()) {
            return List.copyOf(zapisi);
        }
        return zapisi.stream()
                .filter(stranka -> odgovaraPretrazi(stranka, trazeniTekst))
                .toList();
    }

    static Map<String, Status> statusiPoPolisi(List<StavkaObavjestenja> upozorenja) {
        Objects.requireNonNull(upozorenja, "upozorenja");
        Map<String, Status> rezultat = new HashMap<>();
        for (StavkaObavjestenja upozorenje : upozorenja) {
            rezultat.put(upozorenje.stranka().brojPolise(), upozorenje.status());
        }
        return Map.copyOf(rezultat);
    }

    static String normalizuj(String tekst) {
        String bezDijakritika = tekst
                .replace('đ', 'd')
                .replace('Đ', 'D');
        return Normalizer.normalize(bezDijakritika, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
    }

    private void pokreniUcitavanje() {
        if (zatvoren || bazaSeKopira.getAsBoolean()) {
            return;
        }
        long zahtjev = ++redniBrojZahtjeva;
        if (aktivniZadatak != null) {
            aktivniZadatak.cancel(true);
        }
        ucitava.set(true);
        String pretraga = izrazPretrage.trim();
        SortiranjeStranaka trenutnoSortiranje = sortiranje;
        Task<RezultatUcitavanja> zadatak = new Task<>() {
            @Override
            protected RezultatUcitavanja call() {
                List<Stranka> sviZapisi = evidencijaService.pronadjiSve(trenutnoSortiranje);
                List<Stranka> rezultati = pretraga.isEmpty()
                        ? sviZapisi
                        : rezultatiPretrage(sviZapisi, pretraga, trenutnoSortiranje);
                return new RezultatUcitavanja(sviZapisi, rezultati, pretraga, trenutnoSortiranje);
            }
        };
        aktivniZadatak = zadatak;
        zadatak.setOnSucceeded(dogadaj -> {
            if (zatvoren || zahtjev != redniBrojZahtjeva) {
                return;
            }
            rezultatUcitavanja = zadatak.getValue();
            prikaziZapise();
            ucitano.set(true);
            ucitava.set(false);
        });
        zadatak.setOnFailed(dogadaj -> {
            if (zatvoren || zahtjev != redniBrojZahtjeva) {
                return;
            }
            ucitava.set(false);
            obradaGreske.accept(zadatak.getException());
        });
        zadatak.setOnCancelled(dogadaj -> {
            if (!zatvoren && zahtjev == redniBrojZahtjeva) {
                ucitava.set(false);
            }
        });
        izvrsilac.execute(zadatak);
    }

    private List<Stranka> rezultatiPretrage(
            List<Stranka> zapisi, String pretraga, SortiranjeStranaka trenutnoSortiranje) {
        Set<String> pronadjenePolice = new HashSet<>();
        for (Stranka stranka : evidencijaService.pretrazi(pretraga, trenutnoSortiranje)) {
            pronadjenePolice.add(stranka.brojPolise());
        }
        String normalizovanaPretraga = normalizuj(pretraga);
        return zapisi.stream()
                .filter(stranka -> pronadjenePolice.contains(stranka.brojPolise())
                        || odgovaraPretrazi(stranka, normalizovanaPretraga))
                .toList();
    }

    private void postaviStatuse(List<StavkaObavjestenja> upozorenja) {
        statusiPoBrojuPolise = statusiPoPolisi(upozorenja);
        statusVerzija.set(statusVerzija.get() + 1);
    }

    private void prikaziZapise() {
        RezultatUcitavanja podaci = imaNesacuvanihIzmjena()
                ? primijeniNacrte(rezultatUcitavanja)
                : rezultatUcitavanja;
        stranke.setAll(podaci.rezultati());
        brojRezultata.set(podaci.rezultati().size());
        praznaEvidencija.set(podaci.sveStranke().isEmpty());
        nemaRezultata.set(!podaci.pretraga().isEmpty()
                && !podaci.sveStranke().isEmpty() && podaci.rezultati().isEmpty());
    }

    private RezultatUcitavanja primijeniNacrte(RezultatUcitavanja podaci) {
        Map<String, PromjenaEvidencije> promjeneSacuvanih = new HashMap<>();
        List<Stranka> nacrti = new ArrayList<>();
        for (PromjenaEvidencije promjena : promjeneNaCekanju) {
            if (promjena.prije() != null) {
                promjeneSacuvanih.put(promjena.prije().brojPolise(), promjena);
            }
            if (promjena.poslije() != null) {
                nacrti.add(promjena.poslije());
            }
        }

        Comparator<Stranka> poredak = poredakNacrta(podaci.sortiranje());
        List<Stranka> sviZapisi = spojiZapise(podaci.sveStranke(), promjeneSacuvanih, nacrti, poredak);
        List<Stranka> prikaz = podaci.pretraga().isEmpty() ? sviZapisi : spojiZapise(
                podaci.rezultati(), promjeneSacuvanih, filtriraj(nacrti, podaci.pretraga()), poredak);
        return new RezultatUcitavanja(sviZapisi, prikaz, podaci.pretraga(), podaci.sortiranje());
    }

    private static List<Stranka> spojiZapise(
            List<Stranka> izBaze, Map<String, PromjenaEvidencije> promjeneSacuvanih,
            List<Stranka> nacrti, Comparator<Stranka> poredak) {
        List<Stranka> redovi = new ArrayList<>();
        for (Stranka stranka : izBaze) {
            if (!promjeneSacuvanih.containsKey(stranka.brojPolise())) {
                redovi.add(stranka);
            }
        }
        redovi.addAll(nacrti);
        redovi.sort(poredak);
        return redovi;
    }

    private static Comparator<Stranka> poredakNacrta(SortiranjeStranaka sortiranje) {
        Comparator<String> tekst = Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER);
        Comparator<Stranka> poredak = switch (sortiranje.polje()) {
            case BROJ_POLISE -> Comparator.comparing(Stranka::brojPolise, tekst);
            case IME -> Comparator.comparing(Stranka::ime, tekst);
            case PREZIME -> Comparator.comparing(Stranka::prezime, tekst);
            case BROJ_TELEFONA -> Comparator.comparing(Stranka::brojTelefona, tekst);
            case OSIGURAVAJUCA_KUCA -> Comparator.comparingInt(zapis -> zapis.osiguravajucaKuca().kod());
            case VRSTA_VOZILA -> Comparator.comparingInt(zapis -> zapis.vrstaVozila().kod());
            case IME_VOZILA -> Comparator.comparing(Stranka::imeVozila, tekst);
            case POCETAK_REGISTRACIJE -> Comparator.comparing(Stranka::pocetakRegistracije);
            case KRAJ_REGISTRACIJE -> Comparator.comparing(Stranka::krajRegistracije);
            case CIJENA_REGISTRACIJE -> Comparator.comparingLong(zapis -> zapis.cijenaRegistracije().fening());
            case NAPOMENA -> Comparator.comparing(Stranka::napomena, tekst);
        };
        if (sortiranje.smjer() == SmjerSortiranja.OPADAJUCE) {
            poredak = poredak.reversed();
        }
        return poredak.thenComparing(Stranka::brojPolise, tekst);
    }

    private static boolean odgovaraPretrazi(Stranka stranka, String trazeniTekst) {
        return normalizuj(stranka.brojPolise()).contains(trazeniTekst)
                || normalizuj(stranka.ime()).contains(trazeniTekst)
                || normalizuj(stranka.prezime()).contains(trazeniTekst);
    }

    private static Map<OsiguravajucaKuca, String> naziviKuca(ResourceBundle poruke) {
        Map<OsiguravajucaKuca, String> rezultat = new EnumMap<>(OsiguravajucaKuca.class);
        rezultat.put(OsiguravajucaKuca.ASA, poruke.getString("evidencija.kuca.asa"));
        rezultat.put(OsiguravajucaKuca.EUROHERC, poruke.getString("evidencija.kuca.euroherc"));
        rezultat.put(OsiguravajucaKuca.EUROS, poruke.getString("evidencija.kuca.euros"));
        rezultat.put(OsiguravajucaKuca.GRAWE, poruke.getString("evidencija.kuca.grawe"));
        rezultat.put(OsiguravajucaKuca.TRIGLAV, poruke.getString("evidencija.kuca.triglav"));
        return Map.copyOf(rezultat);
    }

    private static Map<VrstaVozilaStranke, String> naziviVrstaVozila(ResourceBundle poruke) {
        Map<VrstaVozilaStranke, String> rezultat = new EnumMap<>(VrstaVozilaStranke.class);
        rezultat.put(VrstaVozilaStranke.PUTNICKO, poruke.getString("evidencija.vozilo.putnicko"));
        rezultat.put(VrstaVozilaStranke.TERETNO, poruke.getString("evidencija.vozilo.teretno"));
        rezultat.put(VrstaVozilaStranke.MOPED, poruke.getString("evidencija.vozilo.moped"));
        rezultat.put(VrstaVozilaStranke.MOTOCIKL, poruke.getString("evidencija.vozilo.motocikl"));
        rezultat.put(VrstaVozilaStranke.PRIKOLICA, poruke.getString("evidencija.vozilo.prikolica"));
        rezultat.put(VrstaVozilaStranke.RADNA_MASINA, poruke.getString("evidencija.vozilo.radnaMasina"));
        return Map.copyOf(rezultat);
    }

    private record RezultatUcitavanja(
            List<Stranka> sveStranke,
            List<Stranka> rezultati,
            String pretraga,
            SortiranjeStranaka sortiranje) {
    }
}
