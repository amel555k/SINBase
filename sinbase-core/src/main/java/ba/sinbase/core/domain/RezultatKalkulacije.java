package ba.sinbase.core.domain;

import java.util.List;
import java.util.Objects;

public record RezultatKalkulacije(List<Stavka> stavke, Novac ukupno) {
    public RezultatKalkulacije {
        stavke = List.copyOf(stavke);
        Objects.requireNonNull(ukupno);
    }
}
