package ba.sinbase.core.port;

import ba.sinbase.core.domain.RezultatIntegriteta;

import java.nio.file.Path;

public interface RezervneKopijeRepository {
    Path napraviAutomatskuKopiju();

    void izvezi(Path odrediste);

    void uvezi(Path izvor);

    RezultatIntegriteta provjeriIntegritet();
}
