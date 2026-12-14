package ba.sinbase.core.settings;

import ba.sinbase.core.domain.FiksnaNaknada;
import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.port.FiksneNaknadeRepository;
import ba.sinbase.core.port.PostavkeRepository;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PostavkeServiceTest {
    @Test
    void citaICuvaPostavke() {
        FakePostavkeRepository repository = new FakePostavkeRepository();
        PostavkeService service = new PostavkeService(repository, new FakeNaknadeRepository());
        Postavke promijenjene = new Postavke(30, RezimPrikaza.NOCNI);

        assertThat(service.ucitajPostavke()).isEqualTo(repository.postavke);
        service.sacuvajPostavke(promijenjene);
        assertThat(service.ucitajPostavke()).isEqualTo(promijenjene);
    }

    @Test
    void citaIAzuriraFiksnuNaknadu() {
        FakeNaknadeRepository repository = new FakeNaknadeRepository();
        PostavkeService service = new PostavkeService(new FakePostavkeRepository(), repository);

        assertThat(service.ucitajFiksneNaknade()).containsExactly(
                new FiksnaNaknada("taksa", "Taksa", new Novac(2000)));
        service.azurirajIznosNaknade("taksa", new Novac(2500));
        assertThat(service.ucitajFiksneNaknade()).containsExactly(
                new FiksnaNaknada("taksa", "Taksa", new Novac(2500)));
    }

    @Test
    void vracaPojedinacnuINaknadeNaZadano() {
        FakeNaknadeRepository repository = new FakeNaknadeRepository();
        PostavkeService service = new PostavkeService(new FakePostavkeRepository(), repository);
        service.azurirajIznosNaknade("taksa", new Novac(2500));

        service.vratiIznosNaknadeNaZadano("taksa");

        assertThat(service.ucitajFiksneNaknade()).containsExactly(
                new FiksnaNaknada("taksa", "Taksa", new Novac(2000)));
        service.azurirajIznosNaknade("taksa", new Novac(2500));
        service.vratiSveNaknadeNaZadano();
        assertThat(service.ucitajFiksneNaknade()).containsExactly(
                new FiksnaNaknada("taksa", "Taksa", new Novac(2000)));
    }

    @Test
    void odbijaNeispravanIznosNaknadePrijeRepozitorija() {
        FakeNaknadeRepository repository = new FakeNaknadeRepository();
        PostavkeService service = new PostavkeService(new FakePostavkeRepository(), repository);

        assertThatThrownBy(() -> service.azurirajIznosNaknade("taksa", new Novac(-1)))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("postavke.naknada.iznos_neispravan");
        assertThatThrownBy(() -> service.azurirajIznosNaknade(" ", new Novac(100)))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("postavke.naknada.kod_obavezan");
        assertThat(repository.azuriranKod).isNull();
    }

    @Test
    void odbijaPovratNaknadeBezKodaPrijeRepozitorija() {
        FakeNaknadeRepository repository = new FakeNaknadeRepository();
        PostavkeService service = new PostavkeService(new FakePostavkeRepository(), repository);

        assertThatThrownBy(() -> service.vratiIznosNaknadeNaZadano(" "))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("postavke.naknada.kod_obavezan");
        assertThat(repository.vracenKod).isNull();
    }

    @Test
    void odbijaPostavkeBezRezimaprikaza() {
        assertThatThrownBy(() -> new Postavke(20, null))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("postavke.rezim_obavezan");
    }

    private static final class FakePostavkeRepository implements PostavkeRepository {
        private Postavke postavke = new Postavke(20, RezimPrikaza.DNEVNI);

        @Override
        public Postavke ucitaj() {
            return postavke;
        }

        @Override
        public void sacuvaj(Postavke postavke) {
            this.postavke = postavke;
        }
    }

    private static final class FakeNaknadeRepository implements FiksneNaknadeRepository {
        private final List<FiksnaNaknada> naknade = new ArrayList<>(
                List.of(new FiksnaNaknada("taksa", "Taksa", new Novac(2000))));
        private String azuriranKod;
        private String vracenKod;

        @Override
        public List<FiksnaNaknada> pronadjiSve() {
            return List.copyOf(naknade);
        }

        @Override
        public void azurirajIznos(String kod, Novac iznos) {
            azuriranKod = kod;
            FiksnaNaknada postojeca = naknade.getFirst();
            naknade.set(0, new FiksnaNaknada(postojeca.kod(), postojeca.naziv(), iznos));
        }

        @Override
        public void vratiIznosNaZadano(String kod) {
            vracenKod = kod;
            FiksnaNaknada postojeca = naknade.getFirst();
            naknade.set(0, new FiksnaNaknada(postojeca.kod(), postojeca.naziv(), new Novac(2000)));
        }

        @Override
        public void vratiSveNaZadano() {
            vratiIznosNaZadano("taksa");
        }
    }
}
