package ba.sinbase.core.domain;

import java.time.LocalDate;

public record Stranka(
        String brojPolise,
        String ime,
        String prezime,
        String brojTelefona,
        OsiguravajucaKuca osiguravajucaKuca,
        VrstaVozilaStranke vrstaVozila,
        String imeVozila,
        LocalDate pocetakRegistracije,
        LocalDate krajRegistracije,
        Novac cijenaRegistracije,
        String napomena) {

    public Stranka {
        tekst(brojPolise, "evidencija.stranka.broj_polise_obavezan", 30, true);
        tekst(ime, "evidencija.stranka.ime_obavezno", 50, false);
        tekst(prezime, "evidencija.stranka.prezime_obavezno", 60, false);
        opcioniTekst(brojTelefona, "evidencija.stranka.telefon_neispravan", 20);
        obavezno(osiguravajucaKuca, "evidencija.stranka.osiguravajuca_kuca_obavezna");
        obavezno(vrstaVozila, "evidencija.stranka.vrsta_vozila_obavezna");
        tekst(imeVozila, "evidencija.stranka.ime_vozila_obavezno", 255, false);
        obavezno(pocetakRegistracije, "evidencija.stranka.datum_obavezan");
        obavezno(krajRegistracije, "evidencija.stranka.datum_obavezan");
        if (krajRegistracije.isBefore(pocetakRegistracije)) {
            throw new PoslovnaGreska("evidencija.stranka.neispravan_period_registracije");
        }
        obavezno(cijenaRegistracije, "evidencija.stranka.cijena_obavezna");
        if (cijenaRegistracije.fening() < 0 || cijenaRegistracije.fening() > 9_999_999_999L) {
            throw new PoslovnaGreska("evidencija.stranka.cijena_neispravna");
        }
        opcioniTekst(napomena, "evidencija.stranka.napomena_predugacka", 255, true);
    }

    private static void tekst(String vrijednost, String kljuc, int maksimum, boolean moraBitiTrimovan) {
        if (vrijednost == null) {
            throw new PoslovnaGreska(kljuc);
        }
        String sadrzajZaDuzinu = moraBitiTrimovan ? vrijednost : vrijednost.trim();
        int duzina = sadrzajZaDuzinu.codePointCount(0, sadrzajZaDuzinu.length());
        if (duzina < 1 || duzina > maksimum
                || vrijednost.trim().isEmpty()
                || (moraBitiTrimovan && !vrijednost.equals(vrijednost.trim()))) {
            throw new PoslovnaGreska(kljuc);
        }
    }

    private static void opcioniTekst(String vrijednost, String kljuc, int maksimum) {
        opcioniTekst(vrijednost, kljuc, maksimum, false);
    }

    private static void opcioniTekst(String vrijednost, String kljuc, int maksimum, boolean dozvoliPrazno) {
        if (vrijednost == null) {
            return;
        }
        int duzina = vrijednost.codePointCount(0, vrijednost.length());
        if ((!dozvoliPrazno && duzina < 1) || duzina > maksimum) {
            throw new PoslovnaGreska(kljuc);
        }
    }

    private static <T> void obavezno(T vrijednost, String kljuc) {
        if (vrijednost == null) {
            throw new PoslovnaGreska(kljuc);
        }
    }
}
