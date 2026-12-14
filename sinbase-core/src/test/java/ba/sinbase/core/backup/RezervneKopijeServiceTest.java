package ba.sinbase.core.backup;

import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.RezultatIntegriteta;
import ba.sinbase.core.port.RezervneKopijeRepository;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RezervneKopijeServiceTest {
    @Test
    void delegiraBackupIzvozUvozIProvjeruIntegriteta() {
        FakeRezervneKopijeRepository repository = new FakeRezervneKopijeRepository();
        RezervneKopijeService service = new RezervneKopijeService(repository);

        assertThat(service.napraviAutomatskuKopiju()).isEqualTo(repository.automatskaKopija);
        Path izvoz = Path.of("izvoz.db");
        service.izvezi(izvoz);
        assertThat(repository.izvezenoNa).isEqualTo(izvoz);
        Path uvoz = Path.of("uvoz.db");
        service.uvezi(uvoz);
        assertThat(repository.uvezenoSa).isEqualTo(uvoz);
        assertThat(service.provjeriIntegritet()).isEqualTo(repository.integritet);
    }

    @Test
    void odbijaNedostajucePutanjeZaRucniIzvozIUvoz() {
        RezervneKopijeService service = new RezervneKopijeService(new FakeRezervneKopijeRepository());

        assertThatThrownBy(() -> service.izvezi(null))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("backup.putanja.obavezna");
        assertThatThrownBy(() -> service.uvezi(null))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("backup.putanja.obavezna");
    }

    private static final class FakeRezervneKopijeRepository implements RezervneKopijeRepository {
        private final Path automatskaKopija = Path.of("backup.db");
        private final RezultatIntegriteta integritet = new RezultatIntegriteta(true, java.util.List.of("ok"));
        private Path izvezenoNa;
        private Path uvezenoSa;

        @Override
        public Path napraviAutomatskuKopiju() {
            return automatskaKopija;
        }

        @Override
        public void izvezi(Path odrediste) {
            izvezenoNa = odrediste;
        }

        @Override
        public void uvezi(Path izvor) {
            uvezenoSa = izvor;
        }

        @Override
        public RezultatIntegriteta provjeriIntegritet() {
            return integritet;
        }
    }
}
