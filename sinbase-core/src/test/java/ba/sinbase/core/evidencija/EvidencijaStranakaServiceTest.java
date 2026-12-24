package ba.sinbase.core.evidencija;

import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.OsiguravajucaKuca;
import ba.sinbase.core.domain.PoljeSortiranjaStranaka;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.SmjerSortiranja;
import ba.sinbase.core.domain.SortiranjeStranaka;
import ba.sinbase.core.domain.PromjenaEvidencije;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.core.domain.VrstaVozilaStranke;
import ba.sinbase.core.port.StrankaRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EvidencijaStranakaServiceTest {
    @Test
    void dodajeStrankuIOdbijaDuplikatBrojaPolise() {
        InMemoryStrankaRepository repository = new InMemoryStrankaRepository();
        EvidencijaStranakaService service = new EvidencijaStranakaService(repository);
        Stranka stranka = stranka("POLISA-1", "Amina", "Demo");

        assertThat(service.dodaj(stranka)).isEqualTo(stranka);
        assertThatThrownBy(() -> service.dodaj(stranka("POLISA-1", "Drugo", "Ime")))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.broj_polise_zauzet");
        assertThat(repository.pronadji("POLISA-1")).contains(stranka);
    }

    @Test
    void azuriraZapisIMozePromijenitiBrojPoliseAkoJeSlobodan() {
        InMemoryStrankaRepository repository = new InMemoryStrankaRepository();
        repository.dodaj(stranka("POLISA-1", "Amina", "Demo"));
        EvidencijaStranakaService service = new EvidencijaStranakaService(repository);
        Stranka izmijenjena = stranka("POLISA-2", "Amina", "Izmijenjena");

        assertThat(service.azuriraj("POLISA-1", izmijenjena)).isEqualTo(izmijenjena);
        assertThat(repository.pronadji("POLISA-1")).isEmpty();
        assertThat(repository.pronadji("POLISA-2")).contains(izmijenjena);
    }

    @Test
    void azuriranjeOdbijaNepostojeciZapisIDuplikat() {
        InMemoryStrankaRepository repository = new InMemoryStrankaRepository();
        repository.dodaj(stranka("POLISA-1", "Amina", "Demo"));
        repository.dodaj(stranka("POLISA-2", "Drugo", "Ime"));
        EvidencijaStranakaService service = new EvidencijaStranakaService(repository);

        assertThatThrownBy(() -> service.azuriraj("NEMA", stranka("POLISA-3", "Novo", "Ime")))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.nije_pronadjena");
        assertThatThrownBy(() -> service.azuriraj("POLISA-1", stranka("POLISA-2", "Amina", "Demo")))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.broj_polise_zauzet");
    }

    @Test
    void pronalaziPretrazujeSortiraIBriseZapise() {
        InMemoryStrankaRepository repository = new InMemoryStrankaRepository();
        repository.dodaj(stranka("POLISA-2", "Zana", "Zec"));
        repository.dodaj(stranka("POLISA-1", "Amina", "Zec"));
        EvidencijaStranakaService service = new EvidencijaStranakaService(repository);
        SortiranjeStranaka sortiranje = new SortiranjeStranaka(
                PoljeSortiranjaStranaka.IME, SmjerSortiranja.RASTUCE);

        assertThat(service.pronadji("POLISA-1")).contains(repository.pronadji("POLISA-1").orElseThrow());
        assertThat(service.pronadjiSve(sortiranje)).extracting(Stranka::ime)
                .containsExactly("Amina", "Zana");
        assertThat(service.pretrazi("POLISA-2", sortiranje)).extracting(Stranka::brojPolise)
                .containsExactly("POLISA-2");
        assertThat(service.obrisi("POLISA-2")).isTrue();
        assertThat(service.obrisi("POLISA-2")).isFalse();
    }

    @Test
    void validiraObaveznaPoljaPeriodCijenuIDuzine() {
        assertThatThrownBy(() -> stranka(null, "Amina", "Demo"))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.broj_polise_obavezan");
        assertThatThrownBy(() -> stranka("POLISA", "Amina", "Demo",
                LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1), new Novac(1)))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.neispravan_period_registracije");
        assertThatThrownBy(() -> stranka("POLISA", "Amina", "Demo",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 1), new Novac(-1)))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.cijena_neispravna");
    }

    @Test
    void neispravneGraniceServisaDajuPoslovneGreske() {
        EvidencijaStranakaService service = new EvidencijaStranakaService(new InMemoryStrankaRepository());

        assertThatThrownBy(() -> service.dodaj(null))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.podaci_obavezni");
        assertThatThrownBy(() -> service.pronadji(" "))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.broj_polise_obavezan");
        assertThatThrownBy(() -> service.pretrazi(null,
                new SortiranjeStranaka(PoljeSortiranjaStranaka.IME, SmjerSortiranja.RASTUCE)))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.pretraga_obavezna");
    }

    private Stranka stranka(String brojPolise, String ime, String prezime) {
        return stranka(brojPolise, ime, prezime,
                LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), new Novac(12345));
    }

    private Stranka stranka(
            String brojPolise, String ime, String prezime,
            LocalDate pocetak, LocalDate kraj, Novac cijena) {
        return new Stranka(brojPolise, ime, prezime, null, OsiguravajucaKuca.EUROS,
                VrstaVozilaStranke.PUTNICKO, "Skoda Fabia", pocetak, kraj, cijena, null);
    }

    private static final class InMemoryStrankaRepository implements StrankaRepository {
        @Override
        public void sacuvajPromjene(List<PromjenaEvidencije> promjene) {
            throw new UnsupportedOperationException();
        }

        private final Map<String, Stranka> stranke = new HashMap<>();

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
            return stranke.values().stream()
                    .sorted(Comparator.comparing(Stranka::ime))
                    .toList();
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
                    .filter(stranka -> stranka.brojPolise().contains(izraz)
                            || stranka.ime().contains(izraz) || stranka.prezime().contains(izraz))
                    .toList();
        }

        @Override
        public boolean obrisi(String brojPolise) {
            return stranke.remove(brojPolise) != null;
        }
    }
}
