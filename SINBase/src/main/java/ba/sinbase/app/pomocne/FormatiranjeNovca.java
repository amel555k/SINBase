package ba.sinbase.app.pomocne;

import ba.sinbase.core.domain.Novac;

import java.util.Objects;

public final class FormatiranjeNovca {
    private FormatiranjeNovca() {
    }

    public static String formatiraj(Novac novac) {
        return Objects.requireNonNull(novac, "novac").formatiraj();
    }
}
