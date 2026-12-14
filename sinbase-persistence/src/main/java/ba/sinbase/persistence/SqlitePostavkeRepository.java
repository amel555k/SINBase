package ba.sinbase.persistence;

import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.port.PostavkeRepository;
import ba.sinbase.core.settings.Postavke;
import ba.sinbase.core.settings.RezimPrikaza;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;

public final class SqlitePostavkeRepository implements PostavkeRepository {
    private final SinBaseDatabase database;

    public SqlitePostavkeRepository(SinBaseDatabase database) {
        this.database = Objects.requireNonNull(database);
    }

    @Override
    public Postavke ucitaj() {
        try (Connection connection = database.otvoriVezu()) {
            int prag = Integer.parseInt(vrijednost(connection, "prag_upozorenja_dana"));
            int rezim = Integer.parseInt(vrijednost(connection, "rezim_prikaza"));
            try {
                return new Postavke(prag, RezimPrikaza.izKoda(rezim));
            } catch (IllegalArgumentException exception) {
                throw new DatabaseGreska("Neispravne vrijednosti postavki u bazi.", exception);
            }
        } catch (SQLException | NumberFormatException exception) {
            throw new DatabaseGreska("Greška pri čitanju postavki.", exception);
        }
    }

    @Override
    public void sacuvaj(Postavke postavke) {
        Objects.requireNonNull(postavke);
        try (Connection connection = database.otvoriVezu()) {
            connection.setAutoCommit(false);
            try {
                azurirajVrijednost(connection, "prag_upozorenja_dana",
                        Integer.toString(postavke.pragUpozorenjaDana()));
                azurirajVrijednost(connection, "rezim_prikaza",
                        Integer.toString(postavke.rezimPrikaza().kod()));
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        } catch (SQLException exception) {
            throw new DatabaseGreska("Greška pri čuvanju postavki.", exception);
        }
    }

    private String vrijednost(Connection connection, String kljuc) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT vrijednost FROM postavke WHERE kljuc = ?")) {
            statement.setString(1, kljuc);
            try (ResultSet rezultat = statement.executeQuery()) {
                if (!rezultat.next()) {
                    throw new DatabaseGreska("Nedostaje obavezna postavka: " + kljuc, null);
                }
                return rezultat.getString("vrijednost");
            }
        }
    }

    private void azurirajVrijednost(Connection connection, String kljuc, String vrijednost)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE postavke SET vrijednost = ? WHERE kljuc = ?")) {
            statement.setString(1, vrijednost);
            statement.setString(2, kljuc);
            if (statement.executeUpdate() != 1) {
                throw new DatabaseGreska("Nedostaje obavezna postavka: " + kljuc, null);
            }
        }
    }

    private void rollback(Connection connection, Throwable uzrok) {
        try {
            connection.rollback();
        } catch (SQLException greskaRollbacka) {
            uzrok.addSuppressed(greskaRollbacka);
        }
    }
}
