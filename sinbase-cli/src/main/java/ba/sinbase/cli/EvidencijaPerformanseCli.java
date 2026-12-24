package ba.sinbase.cli;

import ba.sinbase.context.SinBaseContext;
import ba.sinbase.core.domain.PoljeSortiranjaStranaka;
import ba.sinbase.core.domain.SmjerSortiranja;
import ba.sinbase.core.domain.SortiranjeStranaka;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.persistence.SinBaseDatabase;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

public final class EvidencijaPerformanseCli {
    private static final int BROJ_MJERENJA = 3;

    private EvidencijaPerformanseCli() {
    }

    public static void main(String[] args) throws Exception {
        Path putanjaBaze = procitajPutanju(args);
        Clock clock = Clock.systemDefaultZone();
        long pocetakPokretanja = System.nanoTime();
        try (SinBaseContext context = SinBaseContext.otvori(putanjaBaze, clock)) {
            double pokretanjeMs = milisekunde(System.nanoTime() - pocetakPokretanja);
            SortiranjeStranaka sortiranje = new SortiranjeStranaka(
                    PoljeSortiranjaStranaka.IME, SmjerSortiranja.RASTUCE);
            Measurement ucitavanje = izmjeri(
                    () -> context.evidencija().pronadjiSve(sortiranje));
            Measurement pretraga = izmjeri(
                    () -> context.evidencija().pretrazi("čedomir", sortiranje));
            Measurement obavjestenja = izmjeri(context.obavjestenja()::pronadjiStrankeZaUpozorenje);
            long velicinaBaze = Files.size(context.putanjaBaze());

            long pocetakBackupa = System.nanoTime();
            Path backup = context.rezervneKopije().napraviAutomatskuKopiju();
            double backupMs = milisekunde(System.nanoTime() - pocetakBackupa);
            long velicinaBackupa = Files.size(backup);

            long pocetakRestorea = System.nanoTime();
            context.rezervneKopije().uvezi(backup);
            double restoreMs = milisekunde(System.nanoTime() - pocetakRestorea);
            int nakonRestorea = context.evidencija().pronadjiSve(sortiranje).size();

            String searchPlan = queryPlan(context.putanjaBaze(), """
                    SELECT broj_polise, ime, prezime, broj_telefona, osiguravajuca_kuca,
                           vrsta_vozila, ime_vozila, pocetak_registracije, kraj_registracije,
                           cijena_registracije_fening, napomena
                    FROM stranka
                    ORDER BY ime COLLATE NOCASE ASC, broj_polise COLLATE NOCASE ASC
                    """);
            LocalDate danas = LocalDate.now(clock);
            int pragUpozorenjaDana = context.postavke().ucitajPostavke().pragUpozorenjaDana();
            String alertPlan = queryPlan(context.putanjaBaze(), """
                    SELECT broj_polise, ime, prezime, broj_telefona, osiguravajuca_kuca,
                           vrsta_vozila, ime_vozila, pocetak_registracije, kraj_registracije,
                           cijena_registracije_fening, napomena
                    FROM stranka
                    WHERE kraj_registracije >= ? AND kraj_registracije <= ?
                    ORDER BY kraj_registracije ASC, broj_polise COLLATE NOCASE ASC
                    """, danas.toString(), danas.plusDays(pragUpozorenjaDana).toString());
            boolean integritetIspravan = context.rezervneKopije().provjeriIntegritet().ispravno();
            long pocetakAutomatskogZatvaranja = System.nanoTime();
            context.close();
            double automatskoZatvaranjeMs =
                    milisekunde(System.nanoTime() - pocetakAutomatskogZatvaranja);

            System.out.println("java_version=" + System.getProperty("java.version"));
            System.out.println("os=" + System.getProperty("os.name") + " "
                    + System.getProperty("os.version") + " " + System.getProperty("os.arch"));
            System.out.println("available_processors=" + Runtime.getRuntime().availableProcessors());
            System.out.println("measurement_method=median_of_3_for_load_search_alerts");
            System.out.printf(Locale.ROOT, "startup_context_ms=%.3f%n", pokretanjeMs);
            System.out.printf(Locale.ROOT, "load_sort_ms=%.3f records=%d%n",
                    ucitavanje.milisekunde(), ucitavanje.brojZapisa());
            System.out.printf(Locale.ROOT, "search_ms=%.3f matches=%d term=čedomir%n",
                    pretraga.milisekunde(), pretraga.brojZapisa());
            System.out.printf(Locale.ROOT, "notifications_ms=%.3f matches=%d%n",
                    obavjestenja.milisekunde(), obavjestenja.brojZapisa());
            System.out.printf(Locale.ROOT, "database_bytes=%d%n", velicinaBaze);
            System.out.printf(Locale.ROOT, "backup_ms=%.3f backup_bytes=%d%n", backupMs, velicinaBackupa);
            System.out.printf(Locale.ROOT, "restore_ms=%.3f restored_records=%d%n",
                    restoreMs, nakonRestorea);
            System.out.printf(Locale.ROOT, "integrity_check_ok=%s%n", integritetIspravan);
            System.out.printf(Locale.ROOT, "close_auto_backup_ms=%.3f%n", automatskoZatvaranjeMs);
            System.out.println("search_query_plan=" + searchPlan);
            System.out.println("notifications_query_plan=" + alertPlan);
        }
    }

    private static Measurement izmjeri(Supplier<List<Stranka>> operacija) {
        long[] trajanja = new long[BROJ_MJERENJA];
        int brojZapisa = 0;
        for (int i = 0; i < BROJ_MJERENJA; i++) {
            long pocetak = System.nanoTime();
            brojZapisa = operacija.get().size();
            trajanja[i] = System.nanoTime() - pocetak;
        }
        Arrays.sort(trajanja);
        return new Measurement(milisekunde(trajanja[BROJ_MJERENJA / 2]), brojZapisa);
    }

    private static String queryPlan(Path putanjaBaze, String sql, String... parametri) throws Exception {
        List<String> detalji = new ArrayList<>();
        try (Connection connection = new SinBaseDatabase(putanjaBaze).otvoriVezu();
             PreparedStatement statement = connection.prepareStatement("EXPLAIN QUERY PLAN " + sql)) {
            for (int i = 0; i < parametri.length; i++) {
                statement.setString(i + 1, parametri[i]);
            }
            try (ResultSet rezultat = statement.executeQuery()) {
                while (rezultat.next()) {
                    detalji.add(rezultat.getString("detail"));
                }
            }
        }
        return String.join(" | ", detalji);
    }

    private static Path procitajPutanju(String[] args) {
        if (args.length != 1 || !args[0].startsWith("--baza=")
                || args[0].substring("--baza=".length()).isBlank()) {
            throw new IllegalArgumentException(
                    "Upotreba: --baza=putanja/do/demo-baze.db");
        }
        return Path.of(args[0].substring("--baza=".length()));
    }

    private static double milisekunde(long nanosekunde) {
        return nanosekunde / 1_000_000.0;
    }

    private record Measurement(double milisekunde, int brojZapisa) {
    }
}
