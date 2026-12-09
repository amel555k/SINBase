package ba.sinbase.persistence;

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

    public void migriraj() {
        try {
            Files.createDirectories(putanja.getParent());
            Flyway.configure()
                    .dataSource(jdbcUrl(), null, null)
                    .locations("classpath:db/migration")
                    .load()
                    .migrate();
        } catch (IOException | FlywayException exception) {
            throw new DatabaseGreska("Neuspješna inicijalizacija SIN Base baze.", exception);
        }
    }

    public Connection otvoriVezu() throws SQLException {
        return DriverManager.getConnection(jdbcUrl());
    }

    private String jdbcUrl() {
        return "jdbc:sqlite:" + putanja + "?foreign_keys=on";
    }
}
