package ba.sinbase.core.alerts;

import ba.sinbase.core.domain.PoljeSortiranjaStranaka;
import ba.sinbase.core.domain.SmjerSortiranja;
import ba.sinbase.core.domain.SortiranjeStranaka;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.core.port.PostavkeRepository;
import ba.sinbase.core.port.StrankaRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public final class ObavjestenjaService {
    private static final SortiranjeStranaka SORTIRANJE_PO_ISTEKU =
            new SortiranjeStranaka(PoljeSortiranjaStranaka.KRAJ_REGISTRACIJE, SmjerSortiranja.RASTUCE);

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

        return strankaRepository.pronadjiSve(SORTIRANJE_PO_ISTEKU).stream()
                .filter(stranka -> !stranka.krajRegistracije().isBefore(danas)
                        && !stranka.krajRegistracije().isAfter(krajnjiDatum))
                .sorted(Comparator.comparing(Stranka::krajRegistracije))
                .toList();
    }
}
