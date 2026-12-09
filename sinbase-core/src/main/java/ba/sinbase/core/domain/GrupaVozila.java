package ba.sinbase.core.domain;

public enum GrupaVozila {
    PUTNICKO(0, 1),
    TERETNO(1, 2),
    AUTOBUS(2, 3);

    private final int zastitaKod;
    private final int aoKod;

    GrupaVozila(int zastitaKod, int aoKod) {
        this.zastitaKod = zastitaKod;
        this.aoKod = aoKod;
    }

    public int zastitaKod() {
        return zastitaKod;
    }

    public int aoKod() {
        return aoKod;
    }

    public static GrupaVozila iz(VrstaVozila vrsta) {
        return switch (vrsta) {
            case PUTNICKO -> PUTNICKO;
            case TERETNO -> TERETNO;
            case AUTOBUS -> AUTOBUS;
        };
    }
}
