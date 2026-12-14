package ba.sinbase.core.domain;

public enum OsiguravajucaKuca {
    ASA(0),
    EUROHERC(1),
    EUROS(2),
    GRAWE(3),
    TRIGLAV(4);

    private final int kod;

    OsiguravajucaKuca(int kod) {
        this.kod = kod;
    }

    public int kod() {
        return kod;
    }

    public static OsiguravajucaKuca izKoda(int kod) {
        for (OsiguravajucaKuca kuca : values()) {
            if (kuca.kod == kod) {
                return kuca;
            }
        }
        throw new IllegalArgumentException("Nepoznat kod osiguravajuce kuce: " + kod);
    }
}
