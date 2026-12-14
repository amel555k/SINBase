package ba.sinbase.persistence;

import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.OsiguravajucaKuca;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.core.domain.VrstaVozilaStranke;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

final class StrankaMapper {
    private StrankaMapper() {
    }

    static Stranka izReda(ResultSet red) throws SQLException {
        return new Stranka(
                red.getString("broj_polise"),
                red.getString("ime"),
                red.getString("prezime"),
                red.getString("broj_telefona"),
                OsiguravajucaKuca.izKoda(red.getInt("osiguravajuca_kuca")),
                VrstaVozilaStranke.izKoda(red.getInt("vrsta_vozila")),
                red.getString("ime_vozila"),
                LocalDate.parse(red.getString("pocetak_registracije")),
                LocalDate.parse(red.getString("kraj_registracije")),
                new Novac(red.getLong("cijena_registracije_fening")),
                red.getString("napomena"));
    }
}
