package ba.sinbase.persistence;

import ba.sinbase.core.domain.RezultatIntegriteta;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

final class SqliteIntegrityChecker {
    private SqliteIntegrityChecker() {
    }

    static RezultatIntegriteta provjeri(Path putanja) {
        if (!Files.isRegularFile(putanja)) {
            return new RezultatIntegriteta(false, List.of("Datoteka baze ne postoji."));
        }

        List<String> nalazi = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection(jdbcUrl(putanja))) {
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("PRAGMA integrity_check")) {
                boolean imaRezultat = false;
                while (result.next()) {
                    imaRezultat = true;
                    String nalaz = result.getString(1);
                    if (!"ok".equalsIgnoreCase(nalaz)) {
                        nalazi.add(nalaz);
                    }
                }
                if (!imaRezultat) {
                    nalazi.add("PRAGMA integrity_check nije vratio rezultat.");
                }
            }

            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("PRAGMA foreign_key_check")) {
                while (result.next()) {
                    nalazi.add("foreign_key_check: " + result.getString(1)
                            + ", rowid=" + result.getString(2)
                            + ", parent=" + result.getString(3)
                            + ", fkid=" + result.getString(4));
                }
            }
        } catch (SQLException exception) {
            nalazi.add("Provjera baze nije uspjela: " + exception.getMessage());
        }

        return nalazi.isEmpty()
                ? new RezultatIntegriteta(true, List.of("ok"))
                : new RezultatIntegriteta(false, nalazi);
    }

    static String jdbcUrl(Path putanja) {
        return "jdbc:sqlite:" + putanja.toAbsolutePath().normalize() + "?foreign_keys=on";
    }
}
