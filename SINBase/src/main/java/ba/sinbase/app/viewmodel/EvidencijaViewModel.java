package ba.sinbase.app.viewmodel;

import ba.sinbase.app.viewmodel.ObavjestenjaViewModel.StavkaObavjestenja;
import ba.sinbase.app.viewmodel.ObavjestenjaViewModel.Status;
import ba.sinbase.core.domain.OsiguravajucaKuca;
import ba.sinbase.core.domain.PoljeSortiranjaStranaka;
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
import java.util.function.Consumer;

public final class EvidencijaViewModel implements AutoCloseable {
    private final EvidencijaStranakaService evidencijaService;
    private final ObavjestenjaViewModel obavjestenjaViewModel;
    private final Consumer<Throwable> obradaGreske;
    private final Map<OsiguravajucaKuca, String> naziviKuca;
    private final Map<VrstaVozilaStranke, String> naziviVrstaVozila;
    private final ReadOnlyListWrapper<Stranka> stranke =
            new ReadOnlyListWrapper<>(FXCollections.observableArrayList());
    private final ReadOnlyBooleanWrapper ucitava = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyBooleanWrapper ucitano = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyBooleanWrapper praznaEvidencija = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyBooleanWrapper nemaRezultata = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyIntegerWrapper brojRezultata = new ReadOnlyIntegerWrapper();
    private final ReadOnlyLongWrapper statusVerzija = new ReadOnlyLongWrapper();
    private final ListChangeListener<StavkaObavjestenja> slusacObavjestenja;
    private final ExecutorService izvrsilac = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "sinbase-ucitavanje-evidencije");
        thread.setDaemon(true);
        return thread;
    });
    private List<Stranka> sveStranke = List.of();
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
            Consumer<Throwable> obradaGreske) {
        this.evidencijaService = Objects.requireNonNull(evidencijaService, "evidencijaService");
        this.obavjestenjaViewModel =
                Objects.requireNonNull(obavjestenjaViewModel, "obavjestenjaViewModel");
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
        if (zatvoren) {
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
                List<Stranka> rezultatiServisa = pretraga.isEmpty()
                        ? sviZapisi
                        : evidencijaService.pretrazi(pretraga, trenutnoSortiranje);
                Set<String> brojeviServisnihRezultata = new HashSet<>();
                for (Stranka stranka : rezultatiServisa) {
                    brojeviServisnihRezultata.add(stranka.brojPolise());
                }
                String normalizovanaPretraga = normalizuj(pretraga);
                List<Stranka> filtriraniZapisi = sviZapisi.stream()
                        .filter(stranka -> pretraga.isEmpty()
                                || brojeviServisnihRezultata.contains(stranka.brojPolise())
                                || odgovaraPretrazi(stranka, normalizovanaPretraga))
                        .toList();
                return new RezultatUcitavanja(sviZapisi, filtriraniZapisi);
            }
        };
        aktivniZadatak = zadatak;
        zadatak.setOnSucceeded(dogadaj -> {
            if (zatvoren || zahtjev != redniBrojZahtjeva) {
                return;
            }
            RezultatUcitavanja rezultat = zadatak.getValue();
            sveStranke = rezultat.sveStranke();
            stranke.setAll(rezultat.rezultati());
            brojRezultata.set(rezultat.rezultati().size());
            praznaEvidencija.set(sveStranke.isEmpty());
            nemaRezultata.set(
                    !pretraga.isEmpty() && !sveStranke.isEmpty() && rezultat.rezultati().isEmpty());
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

    private void postaviStatuse(List<StavkaObavjestenja> upozorenja) {
        statusiPoBrojuPolise = statusiPoPolisi(upozorenja);
        statusVerzija.set(statusVerzija.get() + 1);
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

    private record RezultatUcitavanja(List<Stranka> sveStranke, List<Stranka> rezultati) {
        private RezultatUcitavanja {
            sveStranke = List.copyOf(sveStranke);
            rezultati = List.copyOf(rezultati);
        }
    }
}
