package ba.sinbase.core.domain;

import java.util.Objects;

public record SortiranjeStranaka(PoljeSortiranjaStranaka polje, SmjerSortiranja smjer) {
    public SortiranjeStranaka {
        Objects.requireNonNull(polje);
        Objects.requireNonNull(smjer);
    }

    public static SortiranjeStranaka podrazumijevano() {
        return new SortiranjeStranaka(PoljeSortiranjaStranaka.PREZIME, SmjerSortiranja.RASTUCE);
    }
}
