package ba.sinbase.core.alerts;

import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.OsiguravajucaKuca;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.SortiranjeStranaka;
import ba.sinbase.core.domain.PromjenaEvidencije;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.core.domain.VrstaVozilaStranke;
import ba.sinbase.core.port.PostavkeRepository;
import ba.sinbase.core.port.StrankaRepository;
import ba.sinbase.core.settings.Postavke;
import ba.sinbase.core.settings.RezimPrikaza;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ObavjestenjaServiceTest {
    private static final LocalDate DANAS = LocalDate.of(2026, 12, 11);
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-12-11T12:00:00Z"), ZoneOffset.UTC);

    @Test
    void ukljucujeDanasnjiIIstekNaGraniciPragaIskljucujuciIstekleISortira() {
        InMemoryStrankaRepository stranke = new InMemoryStrankaRepository();
        stranke.dodaj(stranka("POLISA-20", DANAS.plusDays(20)));
        stranke.dodaj(stranka("POLISA-21", DANAS.plusDays(21)));
        stranke.dodaj(stranka("POLISA-JUCER", DANAS.minusDays(1)));
        stranke.dodaj(stranka("POLISA-SUTRA", DANAS.plusDays(1)));
        stranke.dodaj(stranka("POLISA-DANAS", DANAS));
        ObavjestenjaService service = new ObavjestenjaService(
                stranke, new InMemoryPostavkeRepository(new Postavke(20, RezimPrikaza.DNEVNI)), CLOCK);

        assertThat(service.pronadjiStrankeZaUpozorenje())
                .extracting(Stranka::brojPolise)
                .containsExactly("POLISA-DANAS", "POLISA-SUTRA", "POLISA-20");
    }

    @Test
    void koristiAzuriraniPragIzPostavki() {
        InMemoryStrankaRepository stranke = new InMemoryStrankaRepository();
        stranke.dodaj(stranka("POLISA-8", DANAS.plusDays(8)));
        InMemoryPostavkeRepository postavke =
                new InMemoryPostavkeRepository(new Postavke(5, RezimPrikaza.DNEVNI));
        ObavjestenjaService service = new ObavjestenjaService(stranke, postavke, CLOCK);

        assertThat(service.pronadjiStrankeZaUpozorenje()).isEmpty();

        postavke.sacuvaj(new Postavke(10, RezimPrikaza.DNEVNI));

        assertThat(service.pronadjiStrankeZaUpozorenje())
                .extracting(Stranka::brojPolise)
                .containsExactly("POLISA-8");
    }

    @Test
    void pragJedanI365DanaUkljucujeTacnuGranicuIstrankeBezTelefona() {
        InMemoryStrankaRepository stranke = new InMemoryStrankaRepository();
        stranke.dodaj(stranka("POLISA-JUCER", DANAS.minusDays(1)));
        stranke.dodaj(stranka("POLISA-DANAS", DANAS));
        stranke.dodaj(stranka("POLISA-1", DANAS.plusDays(1)));
        stranke.dodaj(stranka("POLISA-2", DANAS.plusDays(2)));
        stranke.dodaj(stranka("POLISA-365", DANAS.plusDays(365)));
        stranke.dodaj(stranka("POLISA-366", DANAS.plusDays(366)));
        InMemoryPostavkeRepository postavke =
                new InMemoryPostavkeRepository(new Postavke(1, RezimPrikaza.DNEVNI));
        ObavjestenjaService service = new ObavjestenjaService(stranke, postavke, CLOCK);

        assertThat(service.pronadjiStrankeZaUpozorenje())
                .extracting(Stranka::brojPolise)
                .containsExactly("POLISA-DANAS", "POLISA-1");
        assertThat(service.pronadjiStrankeZaUpozorenje().getFirst().brojTelefona()).isNull();

        postavke.sacuvaj(new Postavke(365, RezimPrikaza.DNEVNI));
        assertThat(service.pronadjiStrankeZaUpozorenje())
                .extracting(Stranka::brojPolise)
                .containsExactly("POLISA-DANAS", "POLISA-1", "POLISA-2", "POLISA-365");
    }

    @Test
    void praznaEvidencijaNeVracaObavjestenja() {
        ObavjestenjaService service = new ObavjestenjaService(
                new InMemoryStrankaRepository(),
                new InMemoryPostavkeRepository(new Postavke(20, RezimPrikaza.DNEVNI)),
                CLOCK);

        assertThat(service.pronadjiStrankeZaUpozorenje()).isEmpty();
    }

    private static Stranka stranka(String brojPolise, LocalDate krajRegistracije) {
        return new Stranka(
                brojPolise,
                "Amina",
                "Demo",
                null,
                OsiguravajucaKuca.EUROS,
                VrstaVozilaStranke.PUTNICKO,
                "Skoda Fabia",
                DANAS.minusYears(1),
                krajRegistracije,
                new Novac(12345),
                null);
    }

    private static final class InMemoryStrankaRepository implements StrankaRepository {
        @Override
        public void sacuvajPromjene(List<PromjenaEvidencije> promjene) {
            throw new UnsupportedOperationException();
        }

        private final Map<String, Stranka> stranke = new LinkedHashMap<>();

        @Override
        public void dodaj(Stranka stranka) {
            if (stranke.putIfAbsent(stranka.brojPolise(), stranka) != null) {
                throw new PoslovnaGreska("evidencija.stranka.broj_polise_zauzet");
            }
        }

        @Override
        public void azuriraj(String stariBrojPolise, Stranka stranka) {
            if (!stranke.containsKey(stariBrojPolise)) {
                throw new PoslovnaGreska("evidencija.stranka.nije_pronadjena");
            }
            if (!stariBrojPolise.equals(stranka.brojPolise())
                    && stranke.containsKey(stranka.brojPolise())) {
                throw new PoslovnaGreska("evidencija.stranka.broj_polise_zauzet");
            }
            stranke.remove(stariBrojPolise);
            stranke.put(stranka.brojPolise(), stranka);
        }

        @Override
        public Optional<Stranka> pronadji(String brojPolise) {
            return Optional.ofNullable(stranke.get(brojPolise));
        }

        @Override
        public List<Stranka> pronadjiSve(SortiranjeStranaka sortiranje) {
            return List.copyOf(stranke.values());
        }

        @Override
        public List<Stranka> pronadjiSaIstekomRegistracije(LocalDate od, LocalDate doDatuma) {
            return stranke.values().stream()
                    .filter(stranka -> !stranka.krajRegistracije().isBefore(od)
                            && !stranka.krajRegistracije().isAfter(doDatuma))
                    .sorted(Comparator.comparing(Stranka::krajRegistracije))
                    .toList();
        }

        @Override
        public List<Stranka> pretrazi(String izraz, SortiranjeStranaka sortiranje) {
            return pronadjiSve(sortiranje).stream()
                    .filter(stranka -> stranka.brojPolise().contains(izraz))
                    .sorted(Comparator.comparing(Stranka::krajRegistracije))
                    .toList();
        }

        @Override
        public boolean obrisi(String brojPolise) {
            return stranke.remove(brojPolise) != null;
        }
    }

    private static final class InMemoryPostavkeRepository implements PostavkeRepository {
        private Postavke postavke;

        private InMemoryPostavkeRepository(Postavke postavke) {
            this.postavke = postavke;
        }

        @Override
        public Postavke ucitaj() {
            return postavke;
        }

        @Override
        public void sacuvaj(Postavke postavke) {
            this.postavke = postavke;
        }
    }
}
