package ba.sinbase.persistence;

import ba.sinbase.core.domain.FiksnaNaknada;
import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.PutarinaTarifa;
import ba.sinbase.core.port.TarifeRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class SqliteTarifeRepository implements TarifeRepository {
    private final SinBaseDatabase database;

    public SqliteTarifeRepository(SinBaseDatabase database) {
        this.database = database;
    }

    @Override
    public Optional<PutarinaTarifa> pronadjiPutarinu(
            int kategorija, int pogonGrupa, Integer brojOsovina, int mjera) {
        return izvrsi(connection -> {
            String sql = """
                    SELECT t.tabela_br, r.ukupno_fening, r.dio60_fening, r.dio40_fening
                    FROM putarina_tabela t
                    JOIN putarina_razred r ON r.tabela_br = t.tabela_br
                    WHERE t.kategorija = ?
                      AND (t.pogon_grupa IS NULL OR t.pogon_grupa = ?)
                      AND (t.broj_osovina IS NULL OR t.broj_osovina = ?)
                      AND ? >= r.raspon_od
                      AND (r.raspon_do IS NULL OR ? <= r.raspon_do)
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, kategorija);
                statement.setInt(2, pogonGrupa);
                if (brojOsovina == null) {
                    statement.setNull(3, java.sql.Types.INTEGER);
                } else {
                    statement.setInt(3, brojOsovina);
                }
                statement.setInt(4, mjera);
                statement.setInt(5, mjera);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        return Optional.empty();
                    }
                    PutarinaTarifa tarifa = new PutarinaTarifa(
                            result.getInt("tabela_br"),
                            new Novac(result.getLong("ukupno_fening")),
                            new Novac(result.getLong("dio60_fening")),
                            new Novac(result.getLong("dio40_fening")));
                    if (result.next()) {
                        throw new DatabaseGreska("Više tarifa putarine odgovara ulazu.", null);
                    }
                    return Optional.of(tarifa);
                }
            }
        });
    }

    @Override
    public Optional<Novac> pronadjiZastituOkoline(
            int grupaVozila, int zapreminaCm3, int starostGodina, boolean oldtajmer, int gorivo) {
        return pronadjiIznos("""
                SELECT iznos_fening
                FROM zastita_okoline
                WHERE grupa_vozila = ?
                  AND ? >= zapremina_od
                  AND (zapremina_do IS NULL OR ? <= zapremina_do)
                  AND ? >= starost_od
                  AND (starost_do IS NULL OR ? <= starost_do)
                  AND oldtajmer = ?
                  AND gorivo = ?
                """, statement -> {
            statement.setInt(1, grupaVozila);
            statement.setInt(2, zapreminaCm3);
            statement.setInt(3, zapreminaCm3);
            statement.setInt(4, starostGodina);
            statement.setInt(5, starostGodina);
            statement.setInt(6, oldtajmer ? 1 : 0);
            statement.setInt(7, gorivo);
        });
    }

    @Override
    public Optional<Novac> pronadjiPremijuAo(int grupa, int vrijednost, int razred) {
        return pronadjiIznos("""
                SELECT premija.iznos_fening
                FROM ao_podskupina podskupina
                JOIN ao_premija premija
                  ON premija.grupa = podskupina.grupa
                 AND premija.podskupina = podskupina.podskupina
                WHERE podskupina.grupa = ?
                  AND podskupina.raspon_preko < ?
                  AND (podskupina.raspon_do IS NULL OR ? <= podskupina.raspon_do)
                  AND premija.razred = ?
                """, statement -> {
            statement.setInt(1, grupa);
            statement.setInt(2, vrijednost);
            statement.setInt(3, vrijednost);
            statement.setInt(4, razred);
        });
    }

    @Override
    public Optional<Novac> pronadjiPremijuAutobusa(int podskupina, int razred) {
        return pronadjiIznos("""
                SELECT iznos_fening FROM ao_premija
                WHERE grupa = 3 AND podskupina = ? AND razred = ?
                """, statement -> {
            statement.setInt(1, podskupina);
            statement.setInt(2, razred);
        });
    }

    @Override
    public Optional<Novac> pronadjiPorez(int zapreminaCm3, int starostGodina) {
        return pronadjiIznos("""
                SELECT iznos_fening FROM porez_mv
                WHERE ? >= zapremina_od
                  AND (zapremina_do IS NULL OR ? <= zapremina_do)
                  AND ? >= starost_od
                  AND (starost_do IS NULL OR ? <= starost_do)
                """, statement -> {
            statement.setInt(1, zapreminaCm3);
            statement.setInt(2, zapreminaCm3);
            statement.setInt(3, starostGodina);
            statement.setInt(4, starostGodina);
        });
    }

    @Override
    public List<FiksnaNaknada> pronadjiFiksneNaknade(Integer vrstaVozila, int pogon) {
        return izvrsi(connection -> {
            String sql = """
                    SELECT kod, naziv, iznos_fening, zadani_iznos_fening
                    FROM fiksna_naknada
                    WHERE (vrsta_vozila IS NULL OR vrsta_vozila = ?)
                      AND (pogon IS NULL OR pogon = ?)
                    ORDER BY redoslijed
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (vrstaVozila == null) {
                    statement.setNull(1, java.sql.Types.INTEGER);
                } else {
                    statement.setInt(1, vrstaVozila);
                }
                statement.setInt(2, pogon);
                try (ResultSet result = statement.executeQuery()) {
                    List<FiksnaNaknada> naknade = new ArrayList<>();
                    while (result.next()) {
                        naknade.add(new FiksnaNaknada(
                                result.getString("kod"),
                                result.getString("naziv"),
                                new Novac(result.getLong("iznos_fening")),
                                new Novac(result.getLong("zadani_iznos_fening"))));
                    }
                    return List.copyOf(naknade);
                }
            }
        });
    }

    @Override
    public List<FiksnaNaknada> pronadjiZajednickeFiksneNaknade() {
        return izvrsi(connection -> {
            String sql = """
                    SELECT kod, naziv, iznos_fening, zadani_iznos_fening
                    FROM fiksna_naknada
                    WHERE vrsta_vozila IS NULL AND pogon IS NULL
                    ORDER BY redoslijed
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {
                List<FiksnaNaknada> naknade = new ArrayList<>();
                while (result.next()) {
                    naknade.add(new FiksnaNaknada(
                            result.getString("kod"),
                            result.getString("naziv"),
                            new Novac(result.getLong("iznos_fening")),
                            new Novac(result.getLong("zadani_iznos_fening"))));
                }
                return List.copyOf(naknade);
            }
        });
    }

    private Optional<Novac> pronadjiIznos(String sql, Binder binder) {
        return izvrsi(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                binder.bind(statement);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        return Optional.empty();
                    }
                    Novac iznos = new Novac(result.getLong("iznos_fening"));
                    if (result.next()) {
                        throw new DatabaseGreska("Više zakonskih tarifa odgovara ulazu.", null);
                    }
                    return Optional.of(iznos);
                }
            }
        });
    }

    private <T> T izvrsi(SqlFunction<Connection, T> upit) {
        try (Connection connection = database.otvoriVezu()) {
            return upit.apply(connection);
        } catch (SQLException exception) {
            throw new DatabaseGreska("Greška pri čitanju zakonskih tarifa.", exception);
        }
    }

    @FunctionalInterface
    private interface SqlFunction<T, R> {
        R apply(T value) throws SQLException;
    }

    @FunctionalInterface
    private interface Binder {
        void bind(PreparedStatement statement) throws SQLException;
    }
}
