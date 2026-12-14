package ba.sinbase.context;

import ba.sinbase.core.domain.PoslovnaGreska;

import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;

public final class PorukeZaKorisnika {
    private static final ResourceBundle PORUKE = ResourceBundle.getBundle(
            "ba.sinbase.context.messages_bs", Locale.ROOT, PorukeZaKorisnika.class.getModule());

    private PorukeZaKorisnika() {
    }

    public static String za(Throwable greska) {
        Objects.requireNonNull(greska, "greska");
        if (greska instanceof PoslovnaGreska poslovnaGreska) {
            return poslovnaGreska.porukaKorisniku();
        }
        return PORUKE.getString("greska.tehnicka");
    }
}
