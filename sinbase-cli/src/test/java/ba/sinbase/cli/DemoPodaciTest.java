package ba.sinbase.cli;

import ba.sinbase.context.SinBaseContext;
import ba.sinbase.core.domain.OsiguravajucaKuca;
import ba.sinbase.core.domain.PoljeSortiranjaStranaka;
import ba.sinbase.core.domain.SmjerSortiranja;
import ba.sinbase.core.domain.SortiranjeStranaka;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.core.domain.VrstaVozilaStranke;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DemoPodaciTest {
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-03-10T12:00:00Z"), ZoneOffset.UTC);

    @TempDir
    Path direktorij;

    @Test
    void generiseTridesetFiktivnihStranakaSaTrazenimPokrivanjem() {
        LocalDate danas = LocalDate.now(CLOCK);

        var stranke = DemoPodaci.generisi(CLOCK);

        assertThat(stranke).hasSize(30);
        assertThat(stranke).extracting(Stranka::osiguravajucaKuca)
                .contains(OsiguravajucaKuca.values());
        assertThat(stranke).extracting(Stranka::vrstaVozila)
                .contains(VrstaVozilaStranke.values());
        assertThat(stranke).extracting(Stranka::krajRegistracije)
                .contains(danas.minusDays(5), danas, danas.plusDays(5),
                        danas.plusDays(20), danas.plusDays(21), danas.plusDays(365));
        assertThat(stranke).anyMatch(stranka -> stranka.brojTelefona() == null);
        assertThat(stranke).filteredOn(stranka -> stranka.brojTelefona() != null)
                .allMatch(stranka -> stranka.brojTelefona().startsWith("DEMO-"));
        assertThat(stranke).allMatch(stranka -> stranka.brojPolise().startsWith("DEMO-POL-"));

        String svaImena = stranke.stream()
                .map(stranka -> stranka.ime() + stranka.prezime())
                .reduce("", String::concat)
                .toLowerCase(Locale.ROOT);
        assertThat(svaImena).contains("č", "ć", "š", "đ", "ž");

        Stranka najduza = stranke.getLast();
        assertThat(najduza.brojPolise()).hasSize(30);
        assertThat(najduza.ime()).hasSize(50);
        assertThat(najduza.prezime()).hasSize(60);
        assertThat(najduza.brojTelefona()).hasSize(20);
        assertThat(najduza.imeVozila()).hasSize(255);
        assertThat(najduza.napomena()).hasSize(255);
    }

    @Test
    void generiseVelikeSkupoveSaJedinstvenimPolisamaIRaznolikimPodacima() {
        for (int broj : new int[]{5_000, 20_000}) {
            var stranke = DemoPodaci.generisi(CLOCK, broj);

            assertThat(stranke).hasSize(broj);
            assertThat(stranke).extracting(Stranka::brojPolise).doesNotHaveDuplicates();
            assertThat(stranke).extracting(Stranka::osiguravajucaKuca)
                    .contains(OsiguravajucaKuca.values());
            assertThat(stranke).extracting(Stranka::vrstaVozila)
                    .contains(VrstaVozilaStranke.values());
            assertThat(stranke).anyMatch(stranka -> stranka.brojTelefona() == null);
            assertThat(stranke).anyMatch(stranka -> stranka.krajRegistracije().isBefore(LocalDate.now(CLOCK)));
            assertThat(stranke).anyMatch(stranka -> stranka.krajRegistracije().isAfter(
                    LocalDate.now(CLOCK).plusDays(365)));
            assertThat(stranke.getLast().ime()).hasSize(50);
            assertThat(stranke.getLast().imeVozila()).hasSize(255);
        }
    }

    @Test
    void puniSamoPraznuEvidencijuPutemAplikacijskogKonteksta() {
        Path putanjaBaze = direktorij.resolve("demo/sinbase-demo.db");
        DemoPodaciCli.popuni(putanjaBaze, CLOCK);

        try (SinBaseContext context = SinBaseContext.otvori(putanjaBaze, CLOCK)) {
            assertThat(context.evidencija().pronadjiSve(SortiranjeStranaka.podrazumijevano()))
                    .hasSize(30);
        }

        assertThatThrownBy(() -> DemoPodaciCli.popuni(putanjaBaze, CLOCK))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("traži praznu evidenciju");

        try (SinBaseContext context = SinBaseContext.otvori(putanjaBaze, CLOCK)) {
            assertThat(context.evidencija().pronadjiSve(new SortiranjeStranaka(
                            PoljeSortiranjaStranaka.BROJ_POLISE, SmjerSortiranja.RASTUCE)))
                    .hasSize(30);
        }
    }

    @Test
    void puniPetHiljadaStranakaUJednojEvidenciji() {
        Path putanjaBaze = direktorij.resolve("velika-demo/sinbase-demo.db");
        DemoPodaciCli.popuni(putanjaBaze, CLOCK, 5_000);

        try (SinBaseContext context = SinBaseContext.otvori(putanjaBaze, CLOCK)) {
            assertThat(context.evidencija().pronadjiSve(SortiranjeStranaka.podrazumijevano()))
                    .hasSize(5_000);
        }
    }
}
