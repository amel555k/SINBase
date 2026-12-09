package ba.sinbase.core.forms;

import java.time.LocalDate;

public record PodaciZahtjevaBonusMalus(
        String imePrezime,
        String adresa,
        String idJmb,
        String telefon,
        String brojPolice,
        String vrstaVozila,
        String marka,
        String tipVozila,
        String brojSasije,
        String registarskeOznake,
        String osiguravajuceDrustvo,
        String mjesto,
        LocalDate datumPodnosenja) implements PodaciObrasca {
    @Override
    public TipObrasca tip() {
        return TipObrasca.ZAHTJEV_BONUS_MALUS;
    }
}
