package ba.sinbase.app.viewmodel;

import ba.sinbase.core.alerts.ObavjestenjaService;
import ba.sinbase.core.domain.PoljeSortiranjaStranaka;
import ba.sinbase.core.domain.SortiranjeStranaka;
import ba.sinbase.core.domain.SmjerSortiranja;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.core.evidencija.EvidencijaStranakaService;
import ba.sinbase.core.settings.PostavkeService;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyListProperty;
import javafx.beans.property.ReadOnlyListWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class ObavjestenjaViewModel implements AutoCloseable {
    private static final SortiranjeStranaka SORTIRANJE_PO_ISTEKU =
            new SortiranjeStranaka(
                    PoljeSortiranjaStranaka.KRAJ_REGISTRACIJE,
                    SmjerSortiranja.RASTUCE);
    // TODO(SRS-Q12): Potvrditi učestalost provjere obavještenja s klijentom.
    private static final long INTERVAL_OSVJEZAVANJA_MINUTA = 5;

    private final ObavjestenjaService obavjestenjaService;
    private final EvidencijaStranakaService evidencijaService;
    private final PostavkeService postavkeService;
    private final Clock clock;
    private final Consumer<Throwable> obradaGreske;
    private final BooleanSupplier bazaSeKopira;
    private final ReadOnlyListWrapper<StavkaObavjestenja> obavjestenja =
            new ReadOnlyListWrapper<>(FXCollections.observableArrayList());
    private final ReadOnlyBooleanWrapper ucitava = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyBooleanWrapper prazno = new ReadOnlyBooleanWrapper(true);
    private final ReadOnlyBooleanWrapper zatvoren = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyIntegerWrapper prag = new ReadOnlyIntegerWrapper();
    private final ReadOnlyObjectWrapper<LocalDate> danas = new ReadOnlyObjectWrapper<>();
    private final Set<String> brojeviSaPrikazanimTelefonom = new LinkedHashSet<>();
    private boolean rasporedPokrenut;
    private boolean cekaOsvjezavanje;
    private final ScheduledExecutorService raspored =
            Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "sinbase-osvjezavanje-obavjestenja");
                thread.setDaemon(true);
                return thread;
            });

    public ObavjestenjaViewModel(
            ObavjestenjaService obavjestenjaService,
            EvidencijaStranakaService evidencijaService,
            PostavkeService postavkeService,
            Clock clock,
            BooleanSupplier bazaSeKopira,
            Consumer<Throwable> obradaGreske) {
        this.obavjestenjaService =
                Objects.requireNonNull(obavjestenjaService, "obavjestenjaService");
        this.evidencijaService =
                Objects.requireNonNull(evidencijaService, "evidencijaService");
        this.postavkeService = Objects.requireNonNull(postavkeService, "postavkeService");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.bazaSeKopira = Objects.requireNonNull(bazaSeKopira, "bazaSeKopira");
        this.obradaGreske = Objects.requireNonNull(obradaGreske, "obradaGreske");
    }

    public ReadOnlyListProperty<StavkaObavjestenja> obavjestenjaProperty() {
        return obavjestenja.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty ucitavaProperty() {
        return ucitava.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty praznoProperty() {
        return prazno.getReadOnlyProperty();
    }

    public ReadOnlyIntegerProperty pragProperty() {
        return prag.getReadOnlyProperty();
    }

    public ReadOnlyObjectProperty<LocalDate> danasProperty() {
        return danas.getReadOnlyProperty();
    }

    public void pokreni() {
        if (zatvoren.get() || rasporedPokrenut) {
            return;
        }
        rasporedPokrenut = true;
        raspored.scheduleWithFixedDelay(
                () -> Platform.runLater(this::osvjezi),
                INTERVAL_OSVJEZAVANJA_MINUTA,
                INTERVAL_OSVJEZAVANJA_MINUTA,
                TimeUnit.MINUTES);
    }

    public void osvjezi() {
        if (zatvoren.get() || bazaSeKopira.getAsBoolean()) {
            return;
        }
        if (ucitava.get()) {
            cekaOsvjezavanje = true;
            return;
        }

        cekaOsvjezavanje = false;
        ucitava.set(true);
        Task<RezultatOsvjezavanja> zadatak = new Task<>() {
            @Override
            protected RezultatOsvjezavanja call() {
                LocalDate danas = LocalDate.now(clock);
                List<Stranka> upozorenja = obavjestenjaService.pronadjiStrankeZaUpozorenje();
                List<Stranka> sveStranke = evidencijaService.pronadjiSve(SORTIRANJE_PO_ISTEKU);
                int prag = postavkeService.ucitajPostavke().pragUpozorenjaDana();
                return new RezultatOsvjezavanja(
                        sastaviStavke(upozorenja, sveStranke, danas),
                        danas,
                        prag);
            }
        };
        zadatak.setOnSucceeded(dogadaj -> {
            if (zatvoren.get() || cekaOsvjezavanje) {
                zavrsiOsvjezavanje();
                return;
            }
            RezultatOsvjezavanja rezultat = zadatak.getValue();
            rezultat.stavke().stream()
                    .filter(stavka -> brojeviSaPrikazanimTelefonom.contains(
                            stavka.stranka().brojPolise()))
                    .forEach(stavka -> stavka.postaviVidljivostTelefona(true));
            obavjestenja.get().setAll(rezultat.stavke());
            prazno.set(rezultat.stavke().isEmpty());
            prag.set(rezultat.prag());
            danas.set(rezultat.danas());
            zavrsiOsvjezavanje();
        });
        zadatak.setOnFailed(dogadaj -> {
            boolean prikaziGresku = !zatvoren.get() && !cekaOsvjezavanje;
            zavrsiOsvjezavanje();
            if (prikaziGresku) {
                obradaGreske.accept(zadatak.getException());
            }
        });
        Thread radnik = new Thread(zadatak, "sinbase-ucitavanje-obavjestenja");
        radnik.setDaemon(true);
        radnik.start();
    }

    private void zavrsiOsvjezavanje() {
        ucitava.set(false);
        if (cekaOsvjezavanje) {
            osvjezi();
        }
    }

    public void promijeniVidljivostTelefona(StavkaObavjestenja stavka) {
        StavkaObavjestenja trazena = Objects.requireNonNull(stavka, "stavka");
        trazena.promijeniVidljivostTelefona();
        if (trazena.telefonVidljivProperty().get()) {
            brojeviSaPrikazanimTelefonom.add(trazena.stranka().brojPolise());
        } else {
            brojeviSaPrikazanimTelefonom.remove(trazena.stranka().brojPolise());
        }
    }

    @Override
    public void close() {
        zatvoren.set(true);
        raspored.shutdownNow();
    }

    static List<StavkaObavjestenja> sastaviStavke(
            List<Stranka> upozorenja,
            List<Stranka> sveStranke,
            LocalDate danas) {
        Objects.requireNonNull(upozorenja, "upozorenja");
        Objects.requireNonNull(sveStranke, "sveStranke");
        Objects.requireNonNull(danas, "danas");

        Set<String> brojeviUpozorenja = new HashSet<>();
        List<StavkaObavjestenja> rezultat = new ArrayList<>();
        for (Stranka stranka : upozorenja) {
            brojeviUpozorenja.add(stranka.brojPolise());
            rezultat.add(stavkaZa(stranka, danas));
        }
        for (Stranka stranka : sveStranke) {
            if (stranka.krajRegistracije().isBefore(danas)
                    && !brojeviUpozorenja.contains(stranka.brojPolise())) {
                rezultat.add(stavkaZa(stranka, danas));
            }
        }
        rezultat.sort(Comparator.comparing(
                stavka -> stavka.stranka().krajRegistracije()));
        return List.copyOf(rezultat);
    }

    private static StavkaObavjestenja stavkaZa(Stranka stranka, LocalDate danas) {
        long danaDoIsteka = ChronoUnit.DAYS.between(danas, stranka.krajRegistracije());
        Status status = danaDoIsteka < 0
                ? Status.ISTEKLA
                : danaDoIsteka == 0 ? Status.DANAS : Status.USKORO;
        return new StavkaObavjestenja(stranka, danaDoIsteka, status);
    }

    private record RezultatOsvjezavanja(
            List<StavkaObavjestenja> stavke,
            LocalDate danas,
            int prag) {
    }

    public enum Status {
        USKORO,
        DANAS,
        ISTEKLA
    }

    public static final class StavkaObavjestenja {
        private final Stranka stranka;
        private final long danaDoIsteka;
        private final Status status;
        private final ReadOnlyBooleanWrapper telefonVidljiv =
                new ReadOnlyBooleanWrapper(false);

        private StavkaObavjestenja(Stranka stranka, long danaDoIsteka, Status status) {
            this.stranka = Objects.requireNonNull(stranka, "stranka");
            this.danaDoIsteka = danaDoIsteka;
            this.status = Objects.requireNonNull(status, "status");
        }

        public Stranka stranka() {
            return stranka;
        }

        public long danaDoIsteka() {
            return danaDoIsteka;
        }

        public Status status() {
            return status;
        }

        public ReadOnlyBooleanProperty telefonVidljivProperty() {
            return telefonVidljiv.getReadOnlyProperty();
        }

        private void promijeniVidljivostTelefona() {
            telefonVidljiv.set(!telefonVidljiv.get());
        }

        private void postaviVidljivostTelefona(boolean vidljiv) {
            telefonVidljiv.set(vidljiv);
        }
    }
}
