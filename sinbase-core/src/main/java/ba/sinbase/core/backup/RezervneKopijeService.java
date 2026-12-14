package ba.sinbase.core.backup;

import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.RezultatIntegriteta;
import ba.sinbase.core.port.RezervneKopijeRepository;

import java.nio.file.Path;
import java.util.Objects;

public final class RezervneKopijeService {
    private final RezervneKopijeRepository repository;

    public RezervneKopijeService(RezervneKopijeRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    public Path napraviAutomatskuKopiju() {
        return repository.napraviAutomatskuKopiju();
    }

    public void izvezi(Path odrediste) {
        if (odrediste == null) {
            throw new PoslovnaGreska("backup.putanja.obavezna");
        }
        repository.izvezi(odrediste);
    }

    public void uvezi(Path izvor) {
        if (izvor == null) {
            throw new PoslovnaGreska("backup.putanja.obavezna");
        }
        repository.uvezi(izvor);
    }

    public RezultatIntegriteta provjeriIntegritet() {
        return repository.provjeriIntegritet();
    }
}
