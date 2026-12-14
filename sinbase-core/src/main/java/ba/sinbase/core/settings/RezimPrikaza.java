package ba.sinbase.core.settings;

public enum RezimPrikaza {
    DNEVNI(0),
    NOCNI(1);

    private final int kod;

    RezimPrikaza(int kod) {
        this.kod = kod;
    }

    public int kod() {
        return kod;
    }

    public static RezimPrikaza izKoda(int kod) {
        for (RezimPrikaza rezim : values()) {
            if (rezim.kod == kod) {
                return rezim;
            }
        }
        throw new IllegalArgumentException("Nepoznat kod režima prikaza: " + kod);
    }
}
