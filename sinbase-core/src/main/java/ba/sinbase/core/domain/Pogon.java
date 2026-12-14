package ba.sinbase.core.domain;

public enum Pogon {
    DIZEL(0, 0, 0, 0),
    BENZIN(0, 1, 1, 1),
    ALTERNATIVNI(1, 2, null, null),
    ELEKTROMOTOR(1, 2, 2, 2);

    private final int putarinaGrupa;
    private final int fiksniKod;
    private final Integer zastitaGorivo;
    private final Integer aoFuelCode;

    Pogon(int putarinaGrupa, int fiksniKod, Integer zastitaGorivo, Integer aoFuelCode) {
        this.putarinaGrupa = putarinaGrupa;
        this.fiksniKod = fiksniKod;
        this.zastitaGorivo = zastitaGorivo;
        this.aoFuelCode = aoFuelCode;
    }

    public int putarinaGrupa() {
        return putarinaGrupa;
    }

    public int fiksniKod() {
        return fiksniKod;
    }

    public Integer zastitaGorivo() {
        return zastitaGorivo;
    }
}
