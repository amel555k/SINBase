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
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
