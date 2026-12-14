package ba.sinbase.core.forms;

import java.time.LocalDate;

public record PodaciZahtjevaPovratPremije(
        String ime,
        String prezime,
        LocalDate datumRodjenja,
        String adresa,
        String telefon,
        String mjesto,
        LocalDate datumPodnosenja,
        String brojPolice,
        LocalDate polisaOd,
        LocalDate polisaDo,
        LocalDate datumOdjave,
        String markaVozila,
        String registarskeOznake,
        RazlogOdjave razlogOdjave,
        String brojRacuna,
        String banka,
        String brojLicneKarte,
        String imeRadnika) implements PodaciObrasca {
    @Override
    public TipObrasca tip() {
        return TipObrasca.ZAHTJEV_POVRAT_PREMIJE;
    }
}
