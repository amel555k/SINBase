package ba.sinbase.cli;

import ba.sinbase.context.SinBaseContext;
import ba.sinbase.context.SinBaseContextException;
import ba.sinbase.core.domain.PoljeSortiranjaStranaka;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.PromjenaEvidencije;
import ba.sinbase.core.domain.SmjerSortiranja;
import ba.sinbase.core.domain.SortiranjeStranaka;
import ba.sinbase.persistence.DatabaseGreska;

import java.nio.file.Path;
import java.time.Clock;

public final class DemoPodaciCli {
    private DemoPodaciCli() {
    }

    public static void main(String[] args) {
        try {
            Opcije opcije = procitajOpcije(args);
            popuni(opcije.putanjaBaze(), Clock.systemDefaultZone(), opcije.brojStranaka());
            System.out.println("Demo evidencija je popunjena sa " + opcije.brojStranaka()
                    + " izmišljenih stranaka: "
                    + opcije.putanjaBaze().toAbsolutePath().normalize());
        } catch (IllegalArgumentException | IllegalStateException | PoslovnaGreska
                 | DatabaseGreska | SinBaseContextException exception) {
            System.err.println("Demo podaci nisu kreirani: " + exception.getMessage());
            System.exit(2);
        }
    }

    static void popuni(Path putanjaBaze, Clock clock) {
        popuni(putanjaBaze, clock, DemoPodaci.ZADANI_BROJ_STRANAKA);
    }

    static void popuni(Path putanjaBaze, Clock clock, int brojStranaka) {
        try (SinBaseContext context = SinBaseContext.otvori(putanjaBaze, clock)) {
            SortiranjeStranaka sortiranje = new SortiranjeStranaka(
                    PoljeSortiranjaStranaka.BROJ_POLISE, SmjerSortiranja.RASTUCE);
            if (!context.evidencija().pronadjiSve(sortiranje).isEmpty()) {
                throw new IllegalStateException(
                        "Demo generator traži praznu evidenciju; postojeći podaci nisu izmijenjeni.");
            }
            context.evidencija().sacuvajPromjene(DemoPodaci.generisi(clock, brojStranaka).stream()
                    .map(stranka -> new PromjenaEvidencije(null, stranka))
                    .toList());
        }
    }

    private static Opcije procitajOpcije(String[] args) {
        Path putanjaBaze = null;
        int brojStranaka = DemoPodaci.ZADANI_BROJ_STRANAKA;
        for (String argument : args) {
            if (argument.startsWith("--baza=") && !argument.substring("--baza=".length()).isBlank()) {
                putanjaBaze = Path.of(argument.substring("--baza=".length()));
            } else if (argument.startsWith("--broj=")) {
                brojStranaka = Integer.parseInt(argument.substring("--broj=".length()));
            } else {
                throw new IllegalArgumentException(upotreba());
            }
        }
        if (putanjaBaze == null || !brojJePodrzan(brojStranaka)) {
            throw new IllegalArgumentException(upotreba());
        }
        return new Opcije(putanjaBaze, brojStranaka);
    }

    private static boolean brojJePodrzan(int brojStranaka) {
        return brojStranaka == 30 || brojStranaka == 5_000 || brojStranaka == 20_000;
    }

    private static String upotreba() {
        return "Upotreba: --baza=putanja/do/demo-baze.db [--broj=30|5000|20000]";
    }

    private record Opcije(Path putanjaBaze, int brojStranaka) {
    }
}
