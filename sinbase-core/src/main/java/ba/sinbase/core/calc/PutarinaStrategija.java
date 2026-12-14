package ba.sinbase.core.calc;

import ba.sinbase.core.domain.PutarinaObracun;
import ba.sinbase.core.domain.PutarinaTarifa;
import ba.sinbase.core.domain.Stavka;

import java.util.List;

public final class PutarinaStrategija {
    private final PutarinaObracun obracun;

    public PutarinaStrategija(PutarinaObracun obracun) {
        this.obracun = obracun;
    }

    public List<Stavka> primijeni(PutarinaTarifa tarifa) {
        return switch (obracun) {
            // TODO(SRS-Q1): Klijent treba potvrditi da li se koristi Ukupno ili se prikazuju dijelovi 60% i 40%.
            case UKUPNO -> List.of(new Stavka(
                    "putarina", "Putarina", tarifa.ukupno(), "Tabela " + tarifa.tabela() + ", Ukupno"));
            case DIJELOVI_60_40 -> List.of(
                    new Stavka("putarina_60", "Putarina (60%)", tarifa.dio60(), "Tabela " + tarifa.tabela()),
                    new Stavka("putarina_40", "Putarina (40%)", tarifa.dio40(), "Tabela " + tarifa.tabela()));
        };
    }
}
