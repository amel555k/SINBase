package ba.sinbase.core.forms;

import java.time.LocalDate;

public record PodaciIzjaveGubitakPolice(
        String imePrezime,
        String jmbg,
        String adresa,
        String brojPolice,
        LocalDate polisaOd,
        LocalDate polisaDo,
        String osiguravajuceDrustvo,
        String vrstaITipVozila,
        String brojSasije,
        String registarskiBroj,
        String brojLicneKarte) implements PodaciObrasca {
    @Override
    public TipObrasca tip() {
        return TipObrasca.IZJAVA_GUBITAK_POLICE;
    }
}
