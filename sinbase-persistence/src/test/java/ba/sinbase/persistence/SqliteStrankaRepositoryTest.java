package ba.sinbase.persistence;

import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.OsiguravajucaKuca;
import ba.sinbase.core.domain.PoljeSortiranjaStranaka;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.PromjenaEvidencije;
import ba.sinbase.core.domain.SmjerSortiranja;
import ba.sinbase.core.domain.SortiranjeStranaka;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.core.domain.VrstaVozilaStranke;
import ba.sinbase.core.evidencija.EvidencijaStranakaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.SoftAssertions.assertSoftly;

class SqliteStrankaRepositoryTest {
    @TempDir
    Path direktorij;

    private SinBaseDatabase database;
    private SqliteStrankaRepository repository;

    @BeforeEach
    void postaviBazu() {
        database = new SinBaseDatabase(direktorij.resolve("sinbase.db"));
        database.migriraj();
        repository = new SqliteStrankaRepository(database);
    }

    @Test
    void obavljaCrudIPersistiraEnumDatumeINullVrijednosti() {
        Stranka stranka = stranka("POLISA-1", "Amina", "Demo", null, null);

        repository.dodaj(stranka);

        assertThat(repository.pronadji("POLISA-1")).contains(stranka);
        Stranka izmijenjena = stranka("POLISA-2", "Amina", "Izmijenjena",
                "061 000 000", "Obnova 2027");
        repository.azuriraj("POLISA-1", izmijenjena);
        assertThat(repository.pronadji("POLISA-1")).isEmpty();
        assertThat(repository.pronadji("POLISA-2")).contains(izmijenjena);
        assertThat(repository.obrisi("POLISA-2")).isTrue();
        assertThat(repository.pronadji("POLISA-2")).isEmpty();
        assertThat(repository.obrisi("POLISA-2")).isFalse();
    }

    @Test
    void cuvaDodavanjeUredjivanjeIBrisanjeZajedno() {
        Stranka zaUrediti = stranka("POLISA-1", "Test", "Demo", null, null);
        Stranka zaObrisati = stranka("POLISA-2", "Test", "Demo", null, null);
        Stranka uredjena = stranka("POLISA-1", "Test", "Demo", null, "Izmjena");
        Stranka nova = stranka("POLISA-3", "Test", "Demo", null, null);
        repository.dodaj(zaUrediti);
        repository.dodaj(zaObrisati);

        new EvidencijaStranakaService(repository).sacuvajPromjene(List.of(
                new PromjenaEvidencije(null, nova),
                new PromjenaEvidencije(zaUrediti, uredjena),
                new PromjenaEvidencije(zaObrisati, null)));

        assertThat(repository.pronadjiSve(podrazumijevano()))
                .containsExactlyInAnyOrder(uredjena, nova);
    }

    @Test
    void ponistavaSvePrethodneUpiseAkoBrojPoliseVecPostoji() {
        Stranka zaUrediti = stranka("POLISA-1", "Test", "Demo", null, null);
        Stranka zaObrisati = stranka("POLISA-2", "Test", "Demo", null, null);
        Stranka postojeca = stranka("POLISA-3", "Test", "Demo", null, null);
        Stranka uredjena = stranka("POLISA-1", "Test", "Demo", null, "Izmjena");
        Stranka duplikat = stranka("POLISA-3", "Test", "Demo", null, "Duplikat");
        repository.dodaj(zaUrediti);
        repository.dodaj(zaObrisati);
        repository.dodaj(postojeca);

        EvidencijaStranakaService service = new EvidencijaStranakaService(repository);
        assertThatThrownBy(() -> service.sacuvajPromjene(List.of(
                new PromjenaEvidencije(zaUrediti, uredjena),
                new PromjenaEvidencije(zaObrisati, null),
                new PromjenaEvidencije(null, duplikat))))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.broj_polise_zauzet");

        assertThat(repository.pronadjiSve(podrazumijevano()))
                .containsExactlyInAnyOrder(zaUrediti, zaObrisati, postojeca);
    }

    @Test
    void primarniKljucOdbijaDuplikatIBacaPoslovnuGresku() {
        repository.dodaj(stranka("POLISA-1", "Amina", "Demo", null, null));

        assertThatThrownBy(() -> repository.dodaj(stranka("POLISA-1", "Drugo", "Ime", null, null)))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.broj_polise_zauzet");
    }

    @Test
    void ogranicenjeBazeOdbijaNepostojeciKodEnuma() {
        assertThatThrownBy(() -> dodajSiroviZapis("POLISA-ENUM", 99, "2027-01-01"))
                .isInstanceOf(SQLException.class);
        assertThat(repository.pronadji("POLISA-ENUM")).isEmpty();
    }

    @Test
    void ogranicenjeBazeOdbijaNeispravanDatum() {
        assertThatThrownBy(() -> dodajSiroviZapis("POLISA-DATUM", 2, "nije-datum"))
                .isInstanceOf(SQLException.class);
        assertThat(repository.pronadji("POLISA-DATUM")).isEmpty();
    }

    @Test
    void mapiraSveStabilneKodoveEnumVrijednosti() {
        int redniBroj = 0;
        for (OsiguravajucaKuca kuca : OsiguravajucaKuca.values()) {
            for (VrstaVozilaStranke vrsta : VrstaVozilaStranke.values()) {
                String brojPolise = "KOD-" + redniBroj++;
                Stranka stranka = new Stranka(
                        brojPolise, "Ime", "Prezime", null, kuca, vrsta, "Vozilo",
                        LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), new Novac(0), "");
                repository.dodaj(stranka);
                assertThat(repository.pronadji(brojPolise)).contains(stranka);
            }
        }
    }

    @Test
    void traziPoBrojuPoliseImenuIliPrezimenu() {
        repository.dodaj(stranka("POLISA-1", "Amina", "Demo", null, null));
        repository.dodaj(stranka("POLISA-2", "Drugo", "Prezime", null, null));

        assertThat(repository.pretrazi("POLISA-1", podrazumijevano()))
                .extracting(Stranka::brojPolise).containsExactly("POLISA-1");
        assertThat(repository.pretrazi("Amina", podrazumijevano()))
                .extracting(Stranka::brojPolise).containsExactly("POLISA-1");
        assertThat(repository.pretrazi("Prezime", podrazumijevano()))
                .extracting(Stranka::brojPolise).containsExactly("POLISA-2");
    }

    @Test
    void pretrazujeBosanskaSlovaBezRazlikeVelikihIMalihSlova() {
        Stranka stranka = new Stranka(
                "POLISA-DIJAKRITIKA", "Čedo", "Ćosić Šarić Đurić Žunić", "061 000 000",
                OsiguravajucaKuca.EUROS, VrstaVozilaStranke.PUTNICKO, "Škoda",
                LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), new Novac(12345), "Napomena Ž");
        repository.dodaj(stranka);

        assertSoftly(softly -> {
            for (String izraz : List.of("čedo", "ćosić", "ŠARIĆ", "đurić", "ŽUNIĆ", "ž")) {
                softly.assertThat(repository.pretrazi(izraz, podrazumijevano()))
                        .as("pretraga '%s' treba ignorisati razliku velikih i malih slova", izraz)
                        .extracting(Stranka::brojPolise)
                        .containsExactly("POLISA-DIJAKRITIKA");
            }
        });
    }

    @Test
    void pretragaTretiraLikeZnakoveKaoObicanTekst() {
        repository.dodaj(stranka("POL%1", "Amina", "Demo", null, null));
        repository.dodaj(stranka("POLX1", "Drugo", "Ime", null, null));

        assertThat(repository.pretrazi("%", podrazumijevano()))
                .extracting(Stranka::brojPolise).containsExactly("POL%1");
    }

    @Test
    void sortiraPoZadanomPoljuISmjeruSaDeterministickimRedoslijedom() {
        repository.dodaj(stranka("POLISA-2", "Zana", "Zec", null, null));
        repository.dodaj(stranka("POLISA-1", "Amina", "Zec", null, null));

        assertThat(repository.pronadjiSve(new SortiranjeStranaka(
                PoljeSortiranjaStranaka.IME, SmjerSortiranja.RASTUCE)))
                .extracting(Stranka::ime).containsExactly("Amina", "Zana");
        List<Stranka> silazno = repository.pronadjiSve(new SortiranjeStranaka(
                PoljeSortiranjaStranaka.IME, SmjerSortiranja.OPADAJUCE));
        assertThat(silazno).extracting(Stranka::ime).containsExactly("Zana", "Amina");
    }

    @Test
    void sortiraPoSvakojKoloniURastucomIOpadajucemSmjeru() {
        repository.dodaj(new Stranka(
                "POLISA-Z", "Zoe", "Zec", "062", OsiguravajucaKuca.TRIGLAV,
                VrstaVozilaStranke.PRIKOLICA, "Z-car",
                LocalDate.of(2026, 2, 1), LocalDate.of(2027, 2, 1), new Novac(200), "Z-napomena"));
        repository.dodaj(new Stranka(
                "POLISA-A", "Amina", "A", "061", OsiguravajucaKuca.ASA,
                VrstaVozilaStranke.PUTNICKO, "A-car",
                LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), new Novac(100), "A-napomena"));

        for (PoljeSortiranjaStranaka polje : PoljeSortiranjaStranaka.values()) {
            assertThat(repository.pronadjiSve(new SortiranjeStranaka(polje, SmjerSortiranja.RASTUCE)))
                    .as("rastuce po %s", polje)
                    .extracting(Stranka::brojPolise)
                    .containsExactly("POLISA-A", "POLISA-Z");
            assertThat(repository.pronadjiSve(new SortiranjeStranaka(polje, SmjerSortiranja.OPADAJUCE)))
                    .as("opadajuce po %s", polje)
                    .extracting(Stranka::brojPolise)
                    .containsExactly("POLISA-Z", "POLISA-A");
        }
    }

    @Test
    void upozorenjaFiltrirajuPoRasponuDatumaKoristeciIndeks() throws SQLException {
        repository.dodaj(strankaSaIstekom("POLISA-1", LocalDate.of(2026, 3, 15)));
        repository.dodaj(strankaSaIstekom("POLISA-2", LocalDate.of(2026, 3, 20)));
        repository.dodaj(strankaSaIstekom("POLISA-3", LocalDate.of(2026, 3, 21)));

        assertThat(repository.pronadjiSaIstekomRegistracije(
                        LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 20)))
                .extracting(Stranka::brojPolise)
                .containsExactly("POLISA-1", "POLISA-2");

        List<String> plan = new ArrayList<>();
        try (Connection connection = database.otvoriVezu();
             PreparedStatement statement = connection.prepareStatement("""
                     EXPLAIN QUERY PLAN
                     SELECT broj_polise FROM stranka
                     WHERE kraj_registracije >= ? AND kraj_registracije <= ?
                     ORDER BY kraj_registracije ASC, broj_polise COLLATE NOCASE ASC
                     """)) {
            statement.setString(1, "2026-03-15");
            statement.setString(2, "2026-03-20");
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    plan.add(rows.getString("detail"));
                }
            }
        }
        assertThat(String.join("\n", plan)).contains("idx_stranka_kraj_registracije");
    }

    @Test
    void prihvataMaksimalneDuzinePoljaIOdbijaPredugaInepraznaObaveznaPolja() {
        String brojPolise = "P".repeat(30);
        Stranka maksimalna = new Stranka(
                brojPolise, "I".repeat(50), "P".repeat(60), "0".repeat(20),
                OsiguravajucaKuca.EUROS, VrstaVozilaStranke.PUTNICKO, "V".repeat(255),
                LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), new Novac(0), "N".repeat(255));
        repository.dodaj(maksimalna);
        assertThat(repository.pronadji(brojPolise)).contains(maksimalna);

        assertThatThrownBy(() -> new Stranka(
                "P".repeat(31), "Ime", "Prezime", null, OsiguravajucaKuca.EUROS,
                VrstaVozilaStranke.PUTNICKO, "Vozilo", LocalDate.of(2026, 1, 1),
                LocalDate.of(2027, 1, 1), new Novac(0), null))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.broj_polise_obavezan");
        assertThatThrownBy(() -> new Stranka(
                "POLISA", "I".repeat(51), "Prezime", null, OsiguravajucaKuca.EUROS,
                VrstaVozilaStranke.PUTNICKO, "Vozilo", LocalDate.of(2026, 1, 1),
                LocalDate.of(2027, 1, 1), new Novac(0), null))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.ime_obavezno");
        assertThatThrownBy(() -> new Stranka(
                "POLISA", "Ime", "Prezime", null, OsiguravajucaKuca.EUROS,
                VrstaVozilaStranke.PUTNICKO, "V".repeat(256), LocalDate.of(2026, 1, 1),
                LocalDate.of(2027, 1, 1), new Novac(0), null))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.ime_vozila_obavezno");
        assertThatThrownBy(() -> new Stranka(
                "POLISA", "Ime", "Prezime", null, OsiguravajucaKuca.EUROS,
                VrstaVozilaStranke.PUTNICKO, "Vozilo", LocalDate.of(2026, 2, 1),
                LocalDate.of(2026, 1, 1), new Novac(0), null))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.neispravan_period_registracije");
        assertThatThrownBy(() -> new Stranka(
                "POLISA", " ", "Prezime", null, OsiguravajucaKuca.EUROS,
                VrstaVozilaStranke.PUTNICKO, "Vozilo", LocalDate.of(2026, 1, 1),
                LocalDate.of(2027, 1, 1), new Novac(0), null))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.ime_obavezno");
    }

    @Test
    void updateOdbijaZauzetBrojPoliseIPreslikavaNepromijenjeniZapis() {
        repository.dodaj(stranka("POLISA-1", "Amina", "Demo", null, null));
        repository.dodaj(stranka("POLISA-2", "Drugo", "Ime", null, null));

        assertThatThrownBy(() -> repository.azuriraj(
                "POLISA-1", stranka("POLISA-2", "Amina", "Demo", null, null)))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.broj_polise_zauzet");
        assertThatThrownBy(() -> repository.azuriraj(
                "NEMA", stranka("POLISA-3", "Novo", "Ime", null, null)))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("evidencija.stranka.nije_pronadjena");
    }

    private SortiranjeStranaka podrazumijevano() {
        return SortiranjeStranaka.podrazumijevano();
    }

    private Stranka stranka(String brojPolise, String ime, String prezime, String telefon, String napomena) {
        return new Stranka(brojPolise, ime, prezime, telefon, OsiguravajucaKuca.EUROS,
                VrstaVozilaStranke.PUTNICKO, "Skoda Fabia",
                LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), new Novac(12345), napomena);
    }

    private Stranka strankaSaIstekom(String brojPolise, LocalDate krajRegistracije) {
        return new Stranka(brojPolise, "Ime", "Prezime", null, OsiguravajucaKuca.EUROS,
                VrstaVozilaStranke.PUTNICKO, "Vozilo", LocalDate.of(2025, 3, 15),
                krajRegistracije, new Novac(0), null);
    }

    private void dodajSiroviZapis(String brojPolise, int osiguravajucaKuca, String krajRegistracije)
            throws SQLException {
        try (var connection = database.otvoriVezu();
             var statement = connection.prepareStatement("""
                     INSERT INTO stranka (
                         broj_polise, ime, prezime, broj_telefona, osiguravajuca_kuca, vrsta_vozila,
                         ime_vozila, pocetak_registracije, kraj_registracije,
                         cijena_registracije_fening, napomena
                     ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                     """)) {
            statement.setString(1, brojPolise);
            statement.setString(2, "Amina");
            statement.setString(3, "Demo");
            statement.setNull(4, Types.VARCHAR);
            statement.setInt(5, osiguravajucaKuca);
            statement.setInt(6, VrstaVozilaStranke.PUTNICKO.kod());
            statement.setString(7, "Skoda Fabia");
            statement.setString(8, "2026-01-01");
            statement.setString(9, krajRegistracije);
            statement.setLong(10, 12345);
            statement.setNull(11, Types.VARCHAR);
            statement.executeUpdate();
        }
    }
}
