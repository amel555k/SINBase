package ba.sinbase.core.alerts;

import ba.sinbase.core.domain.Stranka;
import ba.sinbase.core.port.PostavkeRepository;
import ba.sinbase.core.port.StrankaRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public final class ObavjestenjaService {
    private final StrankaRepository strankaRepository;
    private final PostavkeRepository postavkeRepository;
    private final Clock clock;

    public ObavjestenjaService(
            StrankaRepository strankaRepository,
            PostavkeRepository postavkeRepository,
            Clock clock) {
        this.strankaRepository = Objects.requireNonNull(strankaRepository);
        this.postavkeRepository = Objects.requireNonNull(postavkeRepository);
        this.clock = Objects.requireNonNull(clock);
    }

    public List<Stranka> pronadjiStrankeZaUpozorenje() {
        LocalDate danas = LocalDate.now(clock);
        LocalDate krajnjiDatum = danas.plusDays(postavkeRepository.ucitaj().pragUpozorenjaDana());

        return strankaRepository.pronadjiSaIstekomRegistracije(danas, krajnjiDatum);
    }
}
