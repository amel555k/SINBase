package ba.sinbase.persistence;

import ba.sinbase.core.domain.FiksnaNaknada;
import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.port.FiksneNaknadeRepository;
import ba.sinbase.core.settings.Postavke;
import ba.sinbase.core.settings.RezimPrikaza;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SqlitePostavkeRepositoryTest {
    @TempDir
    Path direktorij;

    private SinBaseDatabase database;
    private SqlitePostavkeRepository postavkeRepository;
    private FiksneNaknadeRepository naknadeRepository;

    @BeforeEach
    void postaviBazu() {
        database = new SinBaseDatabase(direktorij.resolve("sinbase.db"));
        database.migriraj();
        postavkeRepository = new SqlitePostavkeRepository(database);
        naknadeRepository = new SqliteFiksneNaknadeRepository(database);
    }

    @Test
    void ucitavaSeedanePostavkeICuvaObjeVrijednosti() {
        assertThat(postavkeRepository.ucitaj())
                .isEqualTo(new Postavke(20, RezimPrikaza.DNEVNI));

        Postavke nove = new Postavke(45, RezimPrikaza.NOCNI);
        postavkeRepository.sacuvaj(nove);

        assertThat(postavkeRepository.ucitaj()).isEqualTo(nove);
    }

    @Test
    void cuvanjePostavkiJeAtomskoAkoNedostajeJedanKljuc() throws Exception {
        try (var connection = database.otvoriVezu();
             var statement = connection.prepareStatement("DELETE FROM postavke WHERE kljuc = ?")) {
            statement.setString(1, "rezim_prikaza");
            statement.executeUpdate();
        }

        assertThatThrownBy(() -> postavkeRepository.sacuvaj(new Postavke(60, RezimPrikaza.NOCNI)))
                .isInstanceOf(DatabaseGreska.class);
        assertThat(readValue("prag_upozorenja_dana")).isEqualTo("20");
    }

    @Test
    void pragOdbijaVrijednostiVanDozvoljenogRaspona() {
        assertThatThrownBy(() -> new Postavke(0, RezimPrikaza.DNEVNI))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("postavke.prag_neispravan");
        assertThatThrownBy(() -> new Postavke(366, RezimPrikaza.DNEVNI))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("postavke.prag_neispravan");
    }

    @Test
    void ucitavaIAzuriraFiksneNaknadeBezPromjeneZadanogIznosa() throws Exception {
        assertThat(naknadeRepository.pronadjiSve()).hasSize(12)
                .extracting(FiksnaNaknada::kod).contains("taksa", "tehnicki_pregled_dizel", "amk_putnicko");

        naknadeRepository.azurirajIznos("tehnicki_pregled_dizel", new Novac(9900));

        assertThat(naknadeRepository.pronadjiSve())
                .filteredOn(naknada -> naknada.kod().equals("tehnicki_pregled_dizel"))
                .containsExactly(new FiksnaNaknada("tehnicki_pregled_dizel",
                        "Tehnički pregled, dizel vozila", new Novac(9900), new Novac(9100)));
        assertThat(readFixedAmounts()).containsEntry("tehnicki_pregled_dizel", 9900L);
        assertThat(readDefaultFixedAmount()).isEqualTo(9100L);
        assertThat(new SqliteTarifeRepository(database).pronadjiFiksneNaknade(null, 0))
                .filteredOn(naknada -> naknada.kod().equals("tehnicki_pregled_dizel"))
                .extracting(FiksnaNaknada::iznos).containsExactly(new Novac(9900));
    }

    @Test
    void vracaPojedinacnuINaknadeNaZadaneIznose() throws Exception {
        naknadeRepository.azurirajIznos("taksa", new Novac(2500));
        naknadeRepository.azurirajIznos("tehnicki_pregled_dizel", new Novac(9900));

        naknadeRepository.vratiIznosNaZadano("taksa");

        assertThat(readFixedAmount("taksa")).isEqualTo(readDefaultFixedAmount("taksa"));
        assertThat(readFixedAmount("tehnicki_pregled_dizel")).isEqualTo(9900L);

        naknadeRepository.vratiSveNaZadano();

        assertThat(readFixedAmount("taksa")).isEqualTo(readDefaultFixedAmount("taksa"));
        assertThat(readFixedAmount("tehnicki_pregled_dizel"))
                .isEqualTo(readDefaultFixedAmount("tehnicki_pregled_dizel"));
    }

    @Test
    void pronalaziSamoZajednickeFiksneNaknadeZaKalkulator() {
        assertThat(new SqliteTarifeRepository(database).pronadjiZajednickeFiksneNaknade())
                .extracting(FiksnaNaknada::kod)
                .containsExactly(
                        "taksa",
                        "voda",
                        "potvrda_o_vlasnistvu",
                        "registarske_tablice",
                        "stiker",
                        "saobracajna_iskaznica",
                        "bankovna_provizija");
    }

    @Test
    void nepostojecaFiksnaNaknadaNeMijenjaBazu() {
        assertThatThrownBy(() -> naknadeRepository.azurirajIznos("nepostojeca", new Novac(100)))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("postavke.naknada.nije_pronadjena");
        assertThat(naknadeRepository.pronadjiSve()).hasSize(12);
    }

    @Test
    void nepostojecaNaknadaSeNeMozeVratitiNaZadano() {
        assertThatThrownBy(() -> naknadeRepository.vratiIznosNaZadano("nepostojeca"))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("postavke.naknada.nije_pronadjena");
    }

    @Test
    void sqliteOdbijaNegativanIznosNaknade() {
        assertThatThrownBy(() -> naknadeRepository.azurirajIznos("taksa", new Novac(-1)))
                .isInstanceOf(DatabaseGreska.class);
        assertThat(naknadeRepository.pronadjiSve())
                .filteredOn(naknada -> naknada.kod().equals("taksa"))
                .extracting(FiksnaNaknada::iznos).containsExactly(new Novac(2000));
    }

    private String readValue(String kljuc) throws Exception {
        try (var connection = database.otvoriVezu();
             var statement = connection.prepareStatement("SELECT vrijednost FROM postavke WHERE kljuc = ?")) {
            statement.setString(1, kljuc);
            try (var result = statement.executeQuery()) {
                return result.next() ? result.getString(1) : null;
            }
        }
    }

    private java.util.Map<String, Long> readFixedAmounts() throws Exception {
        try (var connection = database.otvoriVezu();
             var statement = connection.prepareStatement(
                     "SELECT iznos_fening FROM fiksna_naknada WHERE kod = ?")) {
            statement.setString(1, "tehnicki_pregled_dizel");
            try (var result = statement.executeQuery()) {
                return java.util.Map.of("tehnicki_pregled_dizel", result.getLong(1));
            }
        }
    }

    private long readDefaultFixedAmount() throws Exception {
        return readFixedAmount("tehnicki_pregled_dizel", true);
    }

    private long readFixedAmount(String kod) throws Exception {
        return readFixedAmount(kod, false);
    }

    private long readDefaultFixedAmount(String kod) throws Exception {
        return readFixedAmount(kod, true);
    }

    private long readFixedAmount(String kod, boolean zadani) throws Exception {
        try (var connection = database.otvoriVezu();
             var statement = connection.prepareStatement(
                     "SELECT iznos_fening, zadani_iznos_fening FROM fiksna_naknada WHERE kod = ?")) {
            statement.setString(1, kod);
            try (var result = statement.executeQuery()) {
                return result.getLong(zadani ? "zadani_iznos_fening" : "iznos_fening");
            }
        }
    }
}
