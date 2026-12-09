package ba.sinbase.core.domain;

public record UlazKalkulatora(
        VrstaVozila vrsta,
        Pogon pogon,
        int godinaProizvodnje,
        int zapreminaCm3,
        Integer snagaKw,
        Integer najvecaDozvoljenaMasaKg,
        Integer nosivostKg,
        Integer brojOsovina,
        Integer brojRegistrovanihMjesta,
        int bonusMalusRazred,
        boolean oldtajmer,
        PutarinaObracun putarinaObracun,
        boolean potvrdaOVlasnistvu,
        boolean saobracajnaIskaznica,
        boolean registarskeTablice) {
}
