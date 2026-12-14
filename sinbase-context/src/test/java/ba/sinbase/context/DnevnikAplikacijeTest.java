package ba.sinbase.context;

import ba.sinbase.core.domain.PoslovnaGreska;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class DnevnikAplikacijeTest {
    @TempDir
    Path direktorij;

    @Test
    void logiraTipoveINeuhvaceneGreskeBezPorukaKojeMoguSadrzavatiLicnePodatke()
            throws IOException {
        String jmbg = "JMBG-TEST-123";
        String brojPolise = "POLISA-TEST-456";
        Thread.UncaughtExceptionHandler prethodni =
                Thread.getDefaultUncaughtExceptionHandler();

        try (DnevnikAplikacije dnevnik = new DnevnikAplikacije(direktorij, 4096, 3)) {
            dnevnik.evidentirajGresku(new IOException(
                    "SQL parametri: " + jmbg + ", " + brojPolise));
            Thread.UncaughtExceptionHandler handler =
                    Thread.getDefaultUncaughtExceptionHandler();
            assertThat(handler).isNotNull();
            handler.uncaughtException(Thread.currentThread(), new IllegalStateException(jmbg));
        }

        assertThat(Thread.getDefaultUncaughtExceptionHandler()).isSameAs(prethodni);
        String sadrzaj = sadrzajLogova();
        assertThat(sadrzaj)
                .contains("IOException", "IllegalStateException", "Exception type:")
                .doesNotContain(jmbg, brojPolise, "SQL parametri");
    }

    @Test
    void rotiraFajloveIZadrzavaZadaniBroj() throws IOException {
        try (DnevnikAplikacije dnevnik = new DnevnikAplikacije(direktorij, 256, 3)) {
            for (int indeks = 0; indeks < 20; indeks++) {
                dnevnik.evidentirajGresku(new IllegalArgumentException("tajni unos " + indeks));
            }
        }

        try (var fajlovi = Files.list(direktorij)) {
            List<Path> logFajlovi = fajlovi
                    .filter(path -> path.getFileName().toString().endsWith(".log"))
                    .toList();
            assertThat(logFajlovi).hasSizeGreaterThan(1).hasSizeLessThanOrEqualTo(3);
        }
        assertThat(sadrzajLogova()).doesNotContain("tajni unos");
    }

    @Test
    void mapiraPoslovneGreskeNaBosanskiTekstATehnickeNaOpstuPoruku() {
        PoslovnaGreska poslovna = new PoslovnaGreska(
                "evidencija.stranka.telefon_neispravan",
                new IOException("JMBG-TEST-123"));
        IllegalStateException tehnicka = new IllegalStateException("POLISA-TEST-456");

        assertThat(PorukeZaKorisnika.za(poslovna))
                .isEqualTo("Provjerite uneseni broj telefona.")
                .doesNotContain("JMBG-TEST-123", "IOException");
        assertThat(PorukeZaKorisnika.za(tehnicka))
                .isEqualTo("Došlo je do greške. Pokušajte ponovo. Ako se problem nastavi, obratite se administratoru.")
                .doesNotContain("POLISA-TEST-456", "IllegalStateException");
    }

    private String sadrzajLogova() throws IOException {
        List<String> sadrzaji = new ArrayList<>();
        try (var fajlovi = Files.list(direktorij)) {
            for (Path fajl : fajlovi.filter(path -> path.getFileName().toString().endsWith(".log"))
                    .toList()) {
                sadrzaji.add(Files.readString(fajl));
            }
        }
        return sadrzaji.stream().collect(Collectors.joining(System.lineSeparator()));
    }
}
