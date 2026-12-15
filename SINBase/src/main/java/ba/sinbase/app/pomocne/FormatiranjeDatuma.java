package ba.sinbase.app.pomocne;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

public final class FormatiranjeDatuma {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern(
            "dd. MM. yyyy.", Locale.forLanguageTag("bs-BA"));

    private FormatiranjeDatuma() {
    }

    public static String formatiraj(LocalDate datum) {
        return Objects.requireNonNull(datum, "datum").format(FORMAT);
    }
}
