package ba.sinbase.core.domain;

public enum VrstaVozilaStranke {
    PUTNICKO(0),
    TERETNO(1),
    MOPED(2),
    MOTOCIKL(3),
    PRIKOLICA(4),
    RADNA_MASINA(5);

    private final int kod;

    VrstaVozilaStranke(int kod) {
        this.kod = kod;
    }

    public int kod() {
        return kod;
    }

    public static VrstaVozilaStranke izKoda(int kod) {
        for (VrstaVozilaStranke vrsta : values()) {
            if (vrsta.kod == kod) {
                return vrsta;
            }
        }
        throw new IllegalArgumentException("Nepoznat kod vrste vozila: " + kod);
    }
}
