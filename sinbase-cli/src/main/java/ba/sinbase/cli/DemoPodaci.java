package ba.sinbase.cli;

import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.OsiguravajucaKuca;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.core.domain.VrstaVozilaStranke;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.IntStream;

final class DemoPodaci {
    private static final int BROJ_STRANAKA = 30;
    private static final int[] DANI_DO_ISTEKA = {-5, 0, 5, 20, 21, 365};
    private static final String[] IMENA = {
            "Amira", "Čedomir", "Ćamil", "Šejla", "Đorđe",
            "Željko", "Lejla", "Džemal", "Maja", "Hana"
    };
    private static final String[] PREZIMENA = {
            "Hadžić", "Šarić", "Đulić", "Žiga", "Čengić",
            "Ćosić", "Kovačević", "Mujkić", "Begić", "Marković"
    };

    private DemoPodaci() {
    }

    static List<Stranka> generisi(Clock clock) {
        Objects.requireNonNull(clock);
        LocalDate danas = LocalDate.now(clock);
        OsiguravajucaKuca[] kuce = OsiguravajucaKuca.values();
        VrstaVozilaStranke[] vrste = VrstaVozilaStranke.values();

        return IntStream.range(0, BROJ_STRANAKA)
                .mapToObj(indeks -> napraviStranku(indeks, danas, kuce, vrste))
                .toList();
    }

    private static Stranka napraviStranku(
            int indeks, LocalDate danas, OsiguravajucaKuca[] kuce, VrstaVozilaStranke[] vrste) {
        int daniDoIstek = DANI_DO_ISTEKA[indeks % DANI_DO_ISTEKA.length];
        LocalDate krajRegistracije = danas.plusDays(daniDoIstek);
        LocalDate pocetakRegistracije = krajRegistracije.minusDays(365);
        boolean najduzaPolja = indeks == BROJ_STRANAKA - 1;
        String brojPolise = najduzaPolja
                ? "DEMO-POL-" + "X".repeat(21)
                : String.format(Locale.ROOT, "DEMO-POL-%04d", indeks + 1);
        String ime = najduzaPolja ? "Č".repeat(50) : IMENA[indeks % IMENA.length];
        String prezime = najduzaPolja ? "Ž".repeat(60) : PREZIMENA[indeks % PREZIMENA.length];
        String telefon = indeks % 2 == 0 || najduzaPolja
                ? najduzaPolja ? "DEMO-TEL-" + "0".repeat(11)
                        : String.format(Locale.ROOT, "DEMO-TEL-%04d", indeks + 1)
                : null;
        String imeVozila = najduzaPolja
                ? "V".repeat(255)
                : "DEMO vozilo " + String.format(Locale.ROOT, "%02d", indeks + 1);
        String napomena = najduzaPolja
                ? "N".repeat(255)
                : "IZMISLJENI DEMO PODACI";

        return new Stranka(
                brojPolise,
                ime,
                prezime,
                telefon,
                kuce[indeks % kuce.length],
                vrste[indeks % vrste.length],
                imeVozila,
                pocetakRegistracije,
                krajRegistracije,
                new Novac(100_000L + indeks),
                napomena);
    }
}
