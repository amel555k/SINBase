package ba.sinbase.core.domain;

public final class PoslovnaGreska extends RuntimeException {
    private final String kljucPoruke;

    public PoslovnaGreska(String kljucPoruke) {
        super(kljucPoruke);
        this.kljucPoruke = kljucPoruke;
    }

    public String kljucPoruke() {
        return kljucPoruke;
    }
}
