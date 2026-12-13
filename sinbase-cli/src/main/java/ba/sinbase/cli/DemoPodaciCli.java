package ba.sinbase.cli;

import ba.sinbase.context.SinBaseContext;
import ba.sinbase.context.SinBaseContextException;
import ba.sinbase.core.domain.PoljeSortiranjaStranaka;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.SmjerSortiranja;
import ba.sinbase.core.domain.SortiranjeStranaka;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.persistence.DatabaseGreska;

import java.nio.file.Path;
import java.time.Clock;

public final class DemoPodaciCli {
    private DemoPodaciCli() {
    }

    public static void main(String[] args) {
        try {
            Path putanjaBaze = procitajPutanju(args);
            popuni(putanjaBaze, Clock.systemDefaultZone());
            System.out.println("Demo evidencija je popunjena sa 30 izmišljenih stranaka: "
                    + putanjaBaze.toAbsolutePath().normalize());
        } catch (IllegalArgumentException | IllegalStateException | PoslovnaGreska
                 | DatabaseGreska | SinBaseContextException exception) {
            System.err.println("Demo podaci nisu kreirani: " + exception.getMessage());
            System.exit(2);
        }
    }

    static void popuni(Path putanjaBaze, Clock clock) {
        try (SinBaseContext context = SinBaseContext.otvori(putanjaBaze, clock)) {
            SortiranjeStranaka sortiranje = new SortiranjeStranaka(
                    PoljeSortiranjaStranaka.BROJ_POLISE, SmjerSortiranja.RASTUCE);
            if (!context.evidencija().pronadjiSve(sortiranje).isEmpty()) {
                throw new IllegalStateException(
                        "Demo generator traži praznu evidenciju; postojeći podaci nisu izmijenjeni.");
            }
            for (Stranka stranka : DemoPodaci.generisi(clock)) {
                context.evidencija().dodaj(stranka);
            }
        }
    }

    private static Path procitajPutanju(String[] args) {
        if (args.length != 1 || !args[0].startsWith("--baza=")
                || args[0].substring("--baza=".length()).isBlank()) {
            throw new IllegalArgumentException(
                    "Upotreba: --baza=putanja/do/demo-baze.db (obavezna, odvojena od produkcijske baze)");
        }
        return Path.of(args[0].substring("--baza=".length()));
    }
}
