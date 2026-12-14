package ba.sinbase.persistence;

import ba.sinbase.core.domain.FiksnaNaknada;
import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.PutarinaTarifa;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class SqliteTarifeRepositoryTest {
    @TempDir
    Path direktorij;

    private SqliteTarifeRepository repository;

    @BeforeEach
    void postaviBazu() {
        SinBaseDatabase database = new SinBaseDatabase(direktorij.resolve("sinbase.db"));
        database.migriraj();
        repository = new SqliteTarifeRepository(database);
    }

    @Test
    void putarinaPokrivaGraniceRasponaIOtvoreniZadnjiRaspon() {
        assertPutarina(1000, 4800);
        assertPutarina(1001, 6000);
        assertPutarina(1600, 6000);
        assertPutarina(1601, 7500);
        assertPutarina(2501, 21000);
    }

    @Test
    void aoPremijaKoristiEkskluzivnuDonjuGraniciPodskupine() {
        assertThat(repository.pronadjiPremijuAo(1, 22, 6)).contains(new Novac(24400));
        assertThat(repository.pronadjiPremijuAo(1, 23, 6)).contains(new Novac(34900));
        assertThat(repository.pronadjiPremijuAo(1, 111, 6)).contains(new Novac(88300));
    }

    @Test
    void porezKoristiUkljuceneGraniceZapremineIStarosti() {
        assertThat(repository.pronadjiPorez(1600, 7)).contains(new Novac(6000));
        assertThat(repository.pronadjiPorez(1601, 7)).contains(new Novac(8000));
        assertThat(repository.pronadjiPorez(1600, 8)).contains(new Novac(3000));
        assertThat(repository.pronadjiPorez(3001, 8)).contains(new Novac(5000));
    }

    @Test
    void zastitaOkolineKoristiPosebnoSeedaneVrijednostiZaElektromotor() {
        assertThat(repository.pronadjiZastituOkoline(2, 100, 7, false, 0)).contains(new Novac(4848));
        assertThat(repository.pronadjiZastituOkoline(2, 100, 7, false, 2)).contains(new Novac(972));
    }

    @Test
    void fiksneNaknadeUcitaIzSeedaPoVrstiIPogonu() {
        var naknade = repository.pronadjiFiksneNaknade(0, 1);
        assertThat(naknade).hasSize(9);
        assertThat(naknade.stream().map(FiksnaNaknada::iznos).mapToLong(Novac::fening).sum())
                .isEqualTo(18500);
    }

    private void assertPutarina(int zapremina, long ocekivano) {
        PutarinaTarifa tarifa = repository.pronadjiPutarinu(0, 0, null, zapremina).orElseThrow();
        assertThat(tarifa.ukupno().fening()).isEqualTo(ocekivano);
    }
}
