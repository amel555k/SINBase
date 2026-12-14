package ba.sinbase.persistence;

import ba.sinbase.core.domain.RezultatIntegriteta;
import ba.sinbase.core.settings.Postavke;
import ba.sinbase.core.settings.RezimPrikaza;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SqliteRezervneKopijeRepositoryTest {
    @TempDir
    Path direktorij;

    private SinBaseDatabase database;
    private SqliteRezervneKopijeRepository repository;
    private SqlitePostavkeRepository postavkeRepository;

    @BeforeEach
    void postaviBazu() {
        database = new SinBaseDatabase(direktorij.resolve("sinbase.db"));
        assertThat(database.migriraj().ispravno()).isTrue();
        repository = new SqliteRezervneKopijeRepository(
                database,
                direktorij.resolve("backups"),
                10,
                Clock.fixed(Instant.parse("2026-12-12T12:00:00Z"), ZoneOffset.UTC));
        postavkeRepository = new SqlitePostavkeRepository(database);
    }

    @Test
    void kreiraKonzistentnuAutomatskuKopiju() {
        Path kopija = repository.napraviAutomatskuKopiju();

        assertThat(kopija).isRegularFile();
        assertThat(new SinBaseDatabase(kopija).provjeriIntegritet().ispravno()).isTrue();
        assertThat(new SqlitePostavkeRepository(new SinBaseDatabase(kopija)).ucitaj())
                .isEqualTo(new Postavke(20, RezimPrikaza.DNEVNI));
    }

    @Test
    void rotiraNaDesetNajnovijihAutomatskihKopija() throws Exception {
        List<Path> napravljene = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            napravljene.add(repository.napraviAutomatskuKopiju());
        }

        try (Stream<Path> kopije = Files.list(direktorij.resolve("backups"))) {
            assertThat(kopije.filter(Files::isRegularFile).toList()).hasSize(10);
        }
        assertThat(napravljene.getFirst()).doesNotExist();
        assertThat(napravljene.getLast()).isRegularFile();
    }

    @Test
    void izvoziIUvoziBazuNakonValidacije() {
        Postavke prijeIzvoza = new Postavke(35, RezimPrikaza.NOCNI);
        postavkeRepository.sacuvaj(prijeIzvoza);
        Path izvoz = direktorij.resolve("rucni-izvoz.db");

        repository.izvezi(izvoz);
        postavkeRepository.sacuvaj(new Postavke(45, RezimPrikaza.DNEVNI));
        repository.uvezi(izvoz);

        assertThat(postavkeRepository.ucitaj()).isEqualTo(prijeIzvoza);
        assertThat(repository.provjeriIntegritet().ispravno()).isTrue();
    }

    @Test
    void odbijaKorumpiranFajlBezPromjeneAktivneBaze() throws Exception {
        Postavke prijeUvoza = new Postavke(35, RezimPrikaza.NOCNI);
        postavkeRepository.sacuvaj(prijeUvoza);
        Path korumpiran = direktorij.resolve("korumpiran.db");
        Files.writeString(korumpiran, "nije SQLite baza");

        assertThatThrownBy(() -> repository.uvezi(korumpiran))
                .isInstanceOf(DatabaseGreska.class)
                .hasMessageContaining("Baza nije ispravna");

        assertThat(postavkeRepository.ucitaj()).isEqualTo(prijeUvoza);
    }

    @Test
    void odbijaDatotekuBezSinbaseSemeBezPromjeneAktivneBaze() throws Exception {
        Postavke prijeUvoza = new Postavke(35, RezimPrikaza.NOCNI);
        postavkeRepository.sacuvaj(prijeUvoza);
        Path neispravnaSema = direktorij.resolve("neispravna-sema.db");
        try (var connection = DriverManager.getConnection(SqliteIntegrityChecker.jdbcUrl(neispravnaSema));
             var statement = connection.createStatement()) {
            statement.execute("CREATE TABLE druga_aplikacija (id INTEGER PRIMARY KEY)");
        }

        assertThat(new SinBaseDatabase(neispravnaSema).provjeriIntegritet().ispravno()).isTrue();
        assertThatThrownBy(() -> repository.uvezi(neispravnaSema))
                .isInstanceOf(DatabaseGreska.class)
                .hasMessageContaining("Datoteka nema očekivanu SIN Base šemu");

        assertThat(postavkeRepository.ucitaj()).isEqualTo(prijeUvoza);
    }

    @Test
    void migracijaProvjeravaIntegritetPrijeIPoslijePokretanja() throws Exception {
        assertThat(database.migriraj()).isEqualTo(new RezultatIntegriteta(true, List.of("ok")));
        Files.writeString(database.putanja(), "korumpirana baza");
        SinBaseDatabase ponovnoPokrenutaBaza = new SinBaseDatabase(database.putanja());

        assertThatThrownBy(ponovnoPokrenutaBaza::migriraj)
                .isInstanceOf(DatabaseGreska.class)
                .hasMessageContaining("Baza nije ispravna");
        assertThat(ponovnoPokrenutaBaza.provjeriIntegritet().ispravno()).isFalse();
    }
}
