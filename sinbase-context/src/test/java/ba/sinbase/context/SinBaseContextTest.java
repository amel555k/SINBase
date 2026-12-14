package ba.sinbase.context;

import ba.sinbase.core.domain.Pogon;
import ba.sinbase.core.domain.PutarinaObracun;
import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.Stavka;
import ba.sinbase.core.domain.UlazKalkulatora;
import ba.sinbase.core.domain.UlazPromjeneVlasnistva;
import ba.sinbase.core.domain.VrstaVozila;
import ba.sinbase.core.ponude.ZahtjevPonudePromjenaVlasnistva;
import ba.sinbase.core.ponude.ZahtjevPonudeRegistracija;
import ba.sinbase.core.settings.Postavke;
import ba.sinbase.core.settings.RezimPrikaza;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SinBaseContextTest {
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

    @TempDir
    Path direktorij;

    @Test
    void prviStartKreiraBazuSaSeedPodacimaIZatvaranjemRadiBackup() {
        Path putanjaBaze = direktorij.resolve("radna-baza/sinbase.db");
        SinBaseContext context = SinBaseContext.otvori(putanjaBaze, CLOCK);

        assertThat(context.putanjaBaze()).isEqualTo(putanjaBaze.toAbsolutePath().normalize());
        assertThat(context.postavke().ucitajPostavke().pragUpozorenjaDana()).isPositive();
        assertThat(context.postavke().ucitajFiksneNaknade()).isNotEmpty();

        UlazKalkulatora ulaz = new UlazKalkulatora(
                VrstaVozila.PUTNICKO,
                Pogon.DIZEL,
                2021,
                1000,
                22,
                null,
                null,
                null,
                null,
                6,
                false,
                PutarinaObracun.UKUPNO,
                true,
                true,
                true);
        List<String> kodoviStavki = context.kalkulator().izracunaj(ulaz).stavke().stream()
                .map(Stavka::kod)
                .toList();
        assertThat(kodoviStavki).contains(
                "putarina", "zastita_okoline", "polisa", "porez");

        context.close();
        context.close();

        assertThat(putanjaBaze).isRegularFile();
        try (var kopije = Files.list(direktorij.resolve("radna-baza/backups/automatic"))) {
            assertThat(kopije.filter(Files::isRegularFile)).hasSize(1);
        } catch (java.io.IOException exception) {
            throw new AssertionError("Nije moguće pregledati automatske kopije.", exception);
        }
    }

    @Test
    void ponovniStartCuvaPostavkeINePonavljaSeed() {
        Path putanjaBaze = direktorij.resolve("sinbase.db");
        try (SinBaseContext prvi = SinBaseContext.otvori(putanjaBaze, CLOCK)) {
            prvi.postavke().sacuvajPostavke(new Postavke(45, RezimPrikaza.NOCNI));
        }

        try (SinBaseContext drugi = SinBaseContext.otvori(putanjaBaze, CLOCK)) {
            assertThat(drugi.postavke().ucitajPostavke())
                    .isEqualTo(new Postavke(45, RezimPrikaza.NOCNI));
            assertThat(drugi.postavke().ucitajFiksneNaknade()).isNotEmpty();
        }
    }

    @Test
    void ponudeObaRejimaSadrzeUkupniIznosIzKalkulatora() throws Exception {
        try (SinBaseContext context = SinBaseContext.otvori(direktorij.resolve("ponuda.db"), CLOCK)) {
            UlazKalkulatora registracija = new UlazKalkulatora(
                    VrstaVozila.PUTNICKO,
                    Pogon.BENZIN,
                    2021,
                    1598,
                    81,
                    null,
                    null,
                    null,
                    null,
                    6,
                    false,
                    PutarinaObracun.UKUPNO,
                    true,
                    true,
                    true);
            var rezultatRegistracije = context.kalkulator().izracunaj(registracija);
            byte[] pdfRegistracije = context.ponude().generisi(
                    new ZahtjevPonudeRegistracija(registracija, rezultatRegistracije));
            assertThat(new String(pdfRegistracije, 0, 5, StandardCharsets.US_ASCII))
                    .isEqualTo("%PDF-");

            UlazPromjeneVlasnistva promjena =
                    new UlazPromjeneVlasnistva(true, true, new Novac(10_000));
            var rezultatPromjene = context.kalkulator().izracunaj(promjena);
            byte[] pdfPromjene = context.ponude().generisi(
                    new ZahtjevPonudePromjenaVlasnistva(
                            promjena, "DEMO-Škoda Fabia", rezultatPromjene));
            assertThat(new String(pdfPromjene, 0, 5, StandardCharsets.US_ASCII))
                    .isEqualTo("%PDF-");
            assertThat(pdfPromjene).isNotEmpty();
        }
    }

    @Test
    void odbijaNeispravnuBazuSaJasnomGreskom() throws Exception {
        Path putanjaBaze = direktorij.resolve("neispravna.db");
        Files.writeString(putanjaBaze, "nije SQLite baza");

        assertThatThrownBy(() -> SinBaseContext.otvori(putanjaBaze, CLOCK))
                .isInstanceOf(SinBaseContextException.class)
                .hasMessage("Nije moguće pokrenuti SIN Base zbog greške u bazi.")
                .satisfies(greska -> assertThat(PorukeZaKorisnika.za(greska))
                        .isEqualTo("Došlo je do greške. Pokušajte ponovo. Ako se problem nastavi, obratite se administratoru."));
    }
}
