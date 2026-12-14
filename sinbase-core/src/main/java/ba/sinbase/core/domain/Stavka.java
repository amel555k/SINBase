package ba.sinbase.core.domain;

import java.util.Objects;

public record Stavka(String kod, String naziv, Novac iznos, String izvor) {
    public Stavka {
        Objects.requireNonNull(kod);
        Objects.requireNonNull(naziv);
        Objects.requireNonNull(iznos);
        Objects.requireNonNull(izvor);
    }
}
