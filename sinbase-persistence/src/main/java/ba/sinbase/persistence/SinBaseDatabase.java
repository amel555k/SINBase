package ba.sinbase.persistence;

import ba.sinbase.core.domain.RezultatIntegriteta;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class SinBaseDatabase {
    private final Path putanja;

    public SinBaseDatabase(Path putanja) {
        this.putanja = putanja.toAbsolutePath();
    }

    public static SinBaseDatabase podrazumijevana() {
        String appData = System.getenv("LOCALAPPDATA");
        Path direktorij = appData == null || appData.isBlank()
                ? Path.of(System.getProperty("user.home"), ".sinbase")
                : Path.of(appData, "SinBase");
        return new SinBaseDatabase(direktorij.resolve("sinbase.db"));
    }

    public Path putanja() {
        return putanja;
    }

    public RezultatIntegriteta migriraj() {
        try {
            Files.createDirectories(putanja.getParent());
            if (Files.exists(putanja) && Files.size(putanja) > 0) {
                RezultatIntegriteta prijeMigracije = provjeriIntegritet();
                if (!prijeMigracije.ispravno()) {
                    throw new DatabaseGreska("Baza nije ispravna; migracija je zaustavljena.", null);
                }
            }
            Flyway.configure()
                    .dataSource(jdbcUrl(), null, null)
                    .locations("classpath:db/migration")
                    .load()
                    .migrate();
            RezultatIntegriteta nakonMigracije = provjeriIntegritet();
            if (!nakonMigracije.ispravno()) {
                throw new DatabaseGreska("Baza nije ispravna nakon migracije.", null);
            }
            return nakonMigracije;
        } catch (IOException | FlywayException exception) {
            throw new DatabaseGreska("Neuspješna inicijalizacija SIN Base baze.", exception);
        }
    }

    public RezultatIntegriteta provjeriIntegritet() {
        return SqliteIntegrityChecker.provjeri(putanja);
    }

    public Connection otvoriVezu() throws SQLException {
        return DriverManager.getConnection(jdbcUrl());
    }

    private String jdbcUrl() {
        return "jdbc:sqlite:" + putanja + "?foreign_keys=on";
    }
}
