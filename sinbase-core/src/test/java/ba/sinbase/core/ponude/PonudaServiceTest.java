package ba.sinbase.core.ponude;

import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.Pogon;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.PutarinaObracun;
import ba.sinbase.core.domain.RezultatKalkulacije;
import ba.sinbase.core.domain.Stavka;
import ba.sinbase.core.domain.UlazKalkulatora;
import ba.sinbase.core.domain.UlazPromjeneVlasnistva;
import ba.sinbase.core.domain.VrstaVozila;
import ba.sinbase.core.port.GeneratorPdfPonude;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PonudaServiceTest {
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-14T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void pripremaPonuduRegistracijeSaDatumomVozilomIRezultatom() {
        AtomicReference<PodaciPdfPonude> primljeno = new AtomicReference<>();
        PonudaService service = new PonudaService(generator(primljeno), CLOCK);
        RezultatKalkulacije rezultat = rezultat();
        UlazKalkulatora ulaz = new UlazKalkulatora(
                VrstaVozila.PUTNICKO, Pogon.BENZIN, 2020, 1598, 81,
                null, null, null, null, 6, false, PutarinaObracun.UKUPNO, false, false, false);

        byte[] pdf = service.generisi(new ZahtjevPonudeRegistracija(ulaz, rezultat));

        assertThat(pdf).containsExactly(1, 2, 3);
        assertThat(primljeno.get().datum()).isEqualTo(LocalDate.of(2026, 12, 14));
        assertThat(primljeno.get().naslov()).isEqualTo("Ponuda za registraciju");
        assertThat(primljeno.get().podaciVozila()).contains(
                "Vrsta vozila: Putničko", "Pogon: Benzin", "Godina proizvodnje: 2020",
                "Zapremina: 1598 cm³", "Snaga: 81 kW");
        assertThat(primljeno.get().stavke()).isEqualTo(rezultat.stavke());
        assertThat(primljeno.get().ukupno()).isEqualTo(rezultat.ukupno());
        assertThat(primljeno.get().ukljuceneOpcije()).isEmpty();
        assertThat(primljeno.get().iznosPolise()).isEmpty();
    }

    @Test
    void pripremaPonuduPromjeneVlasnistvaSaOpcijamaIVozilom() {
        AtomicReference<PodaciPdfPonude> primljeno = new AtomicReference<>();
        PonudaService service = new PonudaService(generator(primljeno), CLOCK);
        UlazPromjeneVlasnistva ulaz =
                new UlazPromjeneVlasnistva(true, false, new Novac(10_000));

        service.generisi(new ZahtjevPonudePromjenaVlasnistva(ulaz, "DEMO-Škoda Fabia", rezultat()));

        assertThat(primljeno.get().naslov()).isEqualTo("Ponuda za promjenu vlasništva");
        assertThat(primljeno.get().podaciVozila()).containsExactly("Vozilo: DEMO-Škoda Fabia");
        assertThat(primljeno.get().ukljuceneOpcije()).containsExactly("Potvrda o vlasništvu");
        assertThat(primljeno.get().iznosPolise()).contains(new Novac(10_000));
    }

    @Test
    void odbijaUkupnoKojeNeOdgovaraStavkama() {
        AtomicReference<PodaciPdfPonude> primljeno = new AtomicReference<>();
        PonudaService service = new PonudaService(generator(primljeno), CLOCK);
        RezultatKalkulacije neispravan = new RezultatKalkulacije(
                List.of(new Stavka("taksa", "Taksa", new Novac(100), "Fiksna naknada")),
                new Novac(99));
        UlazPromjeneVlasnistva ulaz =
                new UlazPromjeneVlasnistva(false, false, new Novac(0));

        assertThatThrownBy(() -> service.generisi(
                new ZahtjevPonudePromjenaVlasnistva(ulaz, "Demo vozilo", neispravan)))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("ponuda.rezultat.neispravan");
        assertThat(primljeno).hasValue(null);
    }

    @Test
    void odbijaGeneratorKojiNeVratiPdf() {
        PonudaService service = new PonudaService(podaci -> new byte[0], CLOCK);

        assertThatThrownBy(() -> service.generisi(new ZahtjevPonudeRegistracija(
                new UlazKalkulatora(
                        VrstaVozila.PUTNICKO, Pogon.BENZIN, 2020, 1598, 81,
                        null, null, null, null, 6, false, PutarinaObracun.UKUPNO, false, false, false),
                rezultat())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("PDF generator nije vratio sadržaj.");
    }

    private GeneratorPdfPonude generator(AtomicReference<PodaciPdfPonude> primljeno) {
        return podaci -> {
            primljeno.set(podaci);
            return new byte[]{1, 2, 3};
        };
    }

    private RezultatKalkulacije rezultat() {
        return new RezultatKalkulacije(
                List.of(
                        new Stavka("putarina", "Putarina", new Novac(12_000), "Tabela 1"),
                        new Stavka("porez", "Porez", new Novac(500), "Tabela 21")),
                new Novac(12_500));
    }
}
