package ba.sinbase.persistence;

import ba.sinbase.core.domain.RezultatIntegriteta;
import ba.sinbase.core.port.RezervneKopijeRepository;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.sqlite.SQLiteConnection;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

public final class SqliteRezervneKopijeRepository implements RezervneKopijeRepository {
    private static final String AUTOMATSKI_PREFIKS = "sinbase-auto-";
    private static final int ZADANI_BROJ_KOPIJA = 10;
    private static final DateTimeFormatter VRIJEME_NAZIVA =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS").withZone(ZoneOffset.UTC);
    private static final Map<String, List<String>> OBAVEZNE_KOLONE = Map.of(
            "stranka", List.of(
                    "broj_polise", "ime", "prezime", "broj_telefona", "osiguravajuca_kuca",
                    "vrsta_vozila", "ime_vozila", "pocetak_registracije", "kraj_registracije",
                    "cijena_registracije_fening", "napomena"),
            "postavke", List.of("kljuc", "vrijednost", "opis"),
            "fiksna_naknada", List.of(
                    "kod", "naziv", "vrsta_vozila", "pogon", "iznos_fening",
                    "zadani_iznos_fening", "redoslijed"),
            "putarina_tabela", List.of(
                    "tabela_br", "naziv", "kategorija", "pogon_grupa", "broj_osovina"),
            "putarina_razred", List.of(
                    "tabela_br", "raspon_od", "raspon_do", "ukupno_fening", "dio60_fening", "dio40_fening"),
            "zastita_okoline", List.of(
                    "tabela_br", "grupa_vozila", "zapremina_od", "zapremina_do", "starost_od",
                    "starost_do", "oldtajmer", "gorivo", "iznos_fening"),
            "ao_podskupina", List.of(
                    "grupa", "podskupina", "naziv", "raspon_preko", "raspon_do", "osnovni_postotak_x100"),
            "ao_razred", List.of("razred", "tip", "postotak"),
            "ao_premija", List.of("grupa", "podskupina", "razred", "iznos_fening"),
            "porez_mv", List.of(
                    "zapremina_od", "zapremina_do", "starost_od", "starost_do", "iznos_fening"));

    private final SinBaseDatabase database;
    private final Path direktorijBackupa;
    private final int brojAutomatskihKopija;
    private final Clock clock;

    public SqliteRezervneKopijeRepository(SinBaseDatabase database) {
        this(
                Objects.requireNonNull(database),
                database.putanja().getParent().resolve("backups").resolve("automatic"),
                ZADANI_BROJ_KOPIJA,
                Clock.systemUTC());
    }

    SqliteRezervneKopijeRepository(
            SinBaseDatabase database, Path direktorijBackupa, int brojAutomatskihKopija, Clock clock) {
        this.database = Objects.requireNonNull(database);
        this.direktorijBackupa = Objects.requireNonNull(direktorijBackupa).toAbsolutePath().normalize();
        if (brojAutomatskihKopija < 1) {
            throw new IllegalArgumentException("Broj automatskih kopija mora biti pozitivan.");
        }
        this.brojAutomatskihKopija = brojAutomatskihKopija;
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public Path napraviAutomatskuKopiju() {
        Path radniDirektorij = null;
        Path privremenaKopija = null;
        try {
            validirajBazu(database.putanja());
            Files.createDirectories(direktorijBackupa);
            Path odrediste = sljedecaPutanjaAutomatskeKopije();
            radniDirektorij = Files.createTempDirectory(direktorijBackupa, ".sinbase-backup-");
            privremenaKopija = radniDirektorij.resolve("sinbase.db");
            napraviSnapshot(privremenaKopija);
            validirajBazu(privremenaKopija);
            premjestiAtomarno(privremenaKopija, odrediste);
            rotirajAutomatskeKopije();
            return odrediste;
        } catch (IOException | SQLException | FlywayException exception) {
            throw new DatabaseGreska("Neuspješno kreiranje automatske rezervne kopije.", exception);
        } finally {
            obrisiPrivremeniDirektorij(radniDirektorij, privremenaKopija);
        }
    }

    @Override
    public void izvezi(Path odrediste) {
        Path radniDirektorij = null;
        Path privremenaKopija = null;
        try {
            Path cilj = odrediste.toAbsolutePath().normalize();
            odbaciAktivnuBazu(cilj);
            validirajBazu(database.putanja());
            Files.createDirectories(cilj.getParent());
            radniDirektorij = Files.createTempDirectory(cilj.getParent(), ".sinbase-export-");
            privremenaKopija = radniDirektorij.resolve("sinbase.db");
            napraviSnapshot(privremenaKopija);
            validirajBazu(privremenaKopija);
            premjestiAtomarno(privremenaKopija, cilj);
        } catch (IOException | SQLException | FlywayException exception) {
            throw new DatabaseGreska("Neuspješan izvoz rezervne kopije baze.", exception);
        } finally {
            obrisiPrivremeniDirektorij(radniDirektorij, privremenaKopija);
        }
    }

    @Override
    public void uvezi(Path izvor) {
        Path radniDirektorij = null;
        Path privremenaBaza = null;
        try {
            Path backup = izvor.toAbsolutePath().normalize();
            if (!Files.isRegularFile(backup)) {
                throw new DatabaseGreska("Datoteka za uvoz ne postoji ili nije datoteka.", null);
            }
            odbaciAktivnuBazu(backup);
            Path aktivnaBaza = database.putanja().toAbsolutePath().normalize();
            Files.createDirectories(aktivnaBaza.getParent());
            radniDirektorij = Files.createTempDirectory(aktivnaBaza.getParent(), ".sinbase-restore-");
            privremenaBaza = radniDirektorij.resolve("restore.db");
            Files.copy(backup, privremenaBaza);
            validirajBazu(privremenaBaza);
            pripremiAktivnuBazuZaZamjenu();
            premjestiAtomarno(privremenaBaza, aktivnaBaza);
        } catch (IOException | SQLException | FlywayException exception) {
            throw new DatabaseGreska("Neuspješan uvoz rezervne kopije baze.", exception);
        } finally {
            obrisiPrivremeniDirektorij(radniDirektorij, privremenaBaza);
        }
    }

    @Override
    public RezultatIntegriteta provjeriIntegritet() {
        return database.provjeriIntegritet();
    }

    private void validirajBazu(Path putanja) {
        RezultatIntegriteta integritet = SqliteIntegrityChecker.provjeri(putanja);
        if (!integritet.ispravno()) {
            throw new DatabaseGreska(
                    "Baza nije ispravna: " + String.join("; ", integritet.nalazi()), null);
        }

        try (Connection connection = DriverManager.getConnection(SqliteIntegrityChecker.jdbcUrl(putanja))) {
            for (Map.Entry<String, List<String>> tabela : OBAVEZNE_KOLONE.entrySet()) {
                Set<String> kolone = new HashSet<>();
                try (var statement = connection.prepareStatement(
                        "SELECT name FROM pragma_table_info(?)")) {
                    statement.setString(1, tabela.getKey());
                    try (ResultSet result = statement.executeQuery()) {
                        while (result.next()) {
                            kolone.add(result.getString("name"));
                        }
                    }
                }
                if (kolone.isEmpty()) {
                    throw new DatabaseGreska(
                            "Datoteka nema očekivanu SIN Base šemu; nedostaje tabela: "
                                    + tabela.getKey(), null);
                }
                List<String> nedostaju = tabela.getValue().stream()
                        .filter(kolona -> !kolone.contains(kolona))
                        .toList();
                if (!nedostaju.isEmpty()) {
                    throw new DatabaseGreska(
                            "Datoteka nema očekivanu SIN Base šemu; tabela " + tabela.getKey()
                                    + " nema kolone: " + String.join(", ", nedostaju), null);
                }
            }
        } catch (SQLException exception) {
            throw new DatabaseGreska("Ne mogu provjeriti šemu rezervne kopije.", exception);
        }

        Flyway flyway = Flyway.configure()
                .dataSource(SqliteIntegrityChecker.jdbcUrl(putanja), null, null)
                .locations("classpath:db/migration")
                .load();
        flyway.validate();
        if (flyway.info().current() == null || flyway.info().pending().length > 0) {
            throw new DatabaseGreska("Rezervna kopija nema aktuelnu šemu SIN Base baze.", null);
        }
    }

    private void napraviSnapshot(Path odrediste) throws SQLException {
        try (Connection connection = database.otvoriVezu()) {
            SQLiteConnection sqlite = connection.unwrap(SQLiteConnection.class);
            int rezultat = sqlite.getDatabase().backup("main", odrediste.toString(), null);
            if (rezultat != 0) {
                throw new SQLException("SQLite backup nije uspio; status: " + rezultat);
            }
        }
    }

    private Path sljedecaPutanjaAutomatskeKopije() {
        String vremenskaOznaka = VRIJEME_NAZIVA.format(clock.instant());
        for (int redniBroj = 0; ; redniBroj++) {
            String naziv = AUTOMATSKI_PREFIKS + vremenskaOznaka
                    + "-" + String.format(java.util.Locale.ROOT, "%06d", redniBroj) + ".db";
            Path odrediste = direktorijBackupa.resolve(naziv);
            if (!Files.exists(odrediste)) {
                return odrediste;
            }
        }
    }

    private void rotirajAutomatskeKopije() throws IOException {
        List<Path> kopije;
        try (Stream<Path> putanje = Files.list(direktorijBackupa)) {
            kopije = putanje
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().startsWith(AUTOMATSKI_PREFIKS))
                    .filter(path -> path.getFileName().toString().endsWith(".db"))
                    .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                    .toList();
        }
        int brojZaBrisanje = kopije.size() - brojAutomatskihKopija;
        for (int indeks = 0; indeks < brojZaBrisanje; indeks++) {
            Files.delete(kopije.get(indeks));
        }
    }

    private void odbaciAktivnuBazu(Path putanja) throws IOException {
        Path aktivnaBaza = database.putanja().toAbsolutePath().normalize();
        if (putanja.equals(aktivnaBaza)
                || Files.exists(putanja) && Files.exists(aktivnaBaza) && Files.isSameFile(putanja, aktivnaBaza)) {
            throw new DatabaseGreska("Izvor i aktivna baza ne mogu biti ista datoteka.", null);
        }
    }

    private void pripremiAktivnuBazuZaZamjenu() throws SQLException, IOException {
        Path aktivnaBaza = database.putanja();
        if (!Files.isRegularFile(aktivnaBaza)) {
            return;
        }

        String journalMode;
        try (Connection connection = database.otvoriVezu();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("PRAGMA journal_mode")) {
            journalMode = result.next() ? result.getString(1) : "";
        }
        if ("wal".equalsIgnoreCase(journalMode)) {
            try (Connection connection = database.otvoriVezu();
                 Statement statement = connection.createStatement();
                 ResultSet checkpoint = statement.executeQuery("PRAGMA wal_checkpoint(TRUNCATE)")) {
                if (checkpoint.next() && checkpoint.getInt(1) != 0) {
                    throw new SQLException("Aktivna baza ima otvorene WAL transakcije.");
                }
            }
        }

        Files.deleteIfExists(Path.of(aktivnaBaza + "-wal"));
        Files.deleteIfExists(Path.of(aktivnaBaza + "-shm"));
    }

    private void premjestiAtomarno(Path izvor, Path odrediste) throws IOException {
        try {
            Files.move(
                    izvor,
                    odrediste,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException exception) {
            throw new IOException("Datotečni sistem ne podržava sigurno atomarno postavljanje baze.", exception);
        }
    }

    private void obrisiPrivremeniDirektorij(Path direktorij, Path privremenaDatoteka) {
        if (direktorij == null) {
            return;
        }
        try {
            if (privremenaDatoteka != null) {
                Files.deleteIfExists(privremenaDatoteka);
            }
            Files.deleteIfExists(direktorij);
        } catch (IOException exception) {
            throw new DatabaseGreska("Ne mogu obrisati privremene datoteke rezervne kopije.", exception);
        }
    }
}
