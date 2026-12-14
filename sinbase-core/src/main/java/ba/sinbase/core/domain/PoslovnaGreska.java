package ba.sinbase.core.domain;

import java.util.Locale;
import java.util.ResourceBundle;

public final class PoslovnaGreska extends RuntimeException {
    private static final ResourceBundle PORUKE = ResourceBundle.getBundle(
            "ba.sinbase.core.domain.messages_bs", Locale.ROOT, PoslovnaGreska.class.getModule());

    private final String kljucPoruke;

    public PoslovnaGreska(String kljucPoruke) {
        super(kljucPoruke);
        this.kljucPoruke = kljucPoruke;
    }

    public PoslovnaGreska(String kljucPoruke, Throwable uzrok) {
        super(kljucPoruke, uzrok);
        this.kljucPoruke = kljucPoruke;
    }

    public String kljucPoruke() {
        return kljucPoruke;
    }

    public String porukaKorisniku() {
        return PORUKE.containsKey(kljucPoruke)
                ? PORUKE.getString(kljucPoruke)
                : PORUKE.getString("greska.nepoznata");
    }
}
