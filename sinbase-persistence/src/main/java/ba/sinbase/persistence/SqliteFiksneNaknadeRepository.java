package ba.sinbase.persistence;

import ba.sinbase.core.domain.FiksnaNaknada;
import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.port.FiksneNaknadeRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class SqliteFiksneNaknadeRepository implements FiksneNaknadeRepository {
    private final SinBaseDatabase database;

    public SqliteFiksneNaknadeRepository(SinBaseDatabase database) {
        this.database = Objects.requireNonNull(database);
    }

    @Override
    public List<FiksnaNaknada> pronadjiSve() {
        try (Connection connection = database.otvoriVezu();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT kod, naziv, iznos_fening, zadani_iznos_fening
                     FROM fiksna_naknada
                     ORDER BY redoslijed, kod
                     """);
             ResultSet rezultat = statement.executeQuery()) {
            List<FiksnaNaknada> naknade = new ArrayList<>();
            while (rezultat.next()) {
                naknade.add(new FiksnaNaknada(
                        rezultat.getString("kod"),
                        rezultat.getString("naziv"),
                        new Novac(rezultat.getLong("iznos_fening")),
                        new Novac(rezultat.getLong("zadani_iznos_fening"))));
            }
            return List.copyOf(naknade);
        } catch (SQLException exception) {
            throw new DatabaseGreska("Greška pri čitanju fiksnih naknada.", exception);
        }
    }

    @Override
    public void azurirajIznos(String kod, Novac iznos) {
        Objects.requireNonNull(kod);
        Objects.requireNonNull(iznos);
        try (Connection connection = database.otvoriVezu();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE fiksna_naknada SET iznos_fening = ? WHERE kod = ?")) {
            statement.setLong(1, iznos.fening());
            statement.setString(2, kod);
            if (statement.executeUpdate() != 1) {
                throw new PoslovnaGreska("postavke.naknada.nije_pronadjena");
            }
        } catch (SQLException exception) {
            throw new DatabaseGreska("Greška pri ažuriranju fiksne naknade.", exception);
        }
    }

    @Override
    public void vratiIznosNaZadano(String kod) {
        Objects.requireNonNull(kod);
        try (Connection connection = database.otvoriVezu();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE fiksna_naknada SET iznos_fening = zadani_iznos_fening WHERE kod = ?")) {
            statement.setString(1, kod);
            if (statement.executeUpdate() != 1) {
                throw new PoslovnaGreska("postavke.naknada.nije_pronadjena");
            }
        } catch (SQLException exception) {
            throw new DatabaseGreska("Greška pri vraćanju fiksne naknade na zadano.", exception);
        }
    }

    @Override
    public void vratiSveNaZadano() {
        try (Connection connection = database.otvoriVezu();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE fiksna_naknada SET iznos_fening = zadani_iznos_fening")) {
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new DatabaseGreska("Greška pri vraćanju svih fiksnih naknada na zadano.", exception);
        }
    }
}
