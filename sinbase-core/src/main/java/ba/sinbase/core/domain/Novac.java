package ba.sinbase.core.domain;

import java.util.Locale;

public record Novac(long fening) {
    public Novac plus(Novac drugi) {
        return new Novac(Math.addExact(fening, drugi.fening));
    }

    public Novac puta(long faktor) {
        return new Novac(Math.multiplyExact(fening, faktor));
    }

    public String formatiraj() {
        return String.format(Locale.forLanguageTag("bs-BA"), "%d,%02d KM", fening / 100, Math.abs(fening % 100));
    }
}
