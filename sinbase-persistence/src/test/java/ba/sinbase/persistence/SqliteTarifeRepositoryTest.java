package ba.sinbase.persistence;

import ba.sinbase.core.domain.FiksnaNaknada;
import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.PutarinaTarifa;
import ba.sinbase.core.domain.Pogon;
import ba.sinbase.core.domain.PutarinaObracun;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.UlazKalkulatora;
import ba.sinbase.core.domain.VrstaVozila;
import ba.sinbase.core.calc.KalkulatorRegistracije;
import ba.sinbase.core.calc.PutarinaStrategija;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SqliteTarifeRepositoryTest {
    @TempDir
    Path direktorij;

    private SqliteTarifeRepository repository;
    private SinBaseDatabase database;

    @BeforeEach
    void postaviBazu() {
        database = new SinBaseDatabase(direktorij.resolve("sinbase.db"));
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
    void sveTabelePutarinePokrivajuGornjuGranicuIprvuVrijednostIznad() {
        assertGranice(0, 0, null, 0, 1, new int[]{1000, 1600, 2000, 2500},
                new long[]{4800, 6000, 7500, 14010, 21000}, true);
        assertGranice(0, 1, null, 0, 2, new int[]{1000, 1600, 2000, 2500},
                new long[]{6000, 7500, 9375, 17515, 26250}, true);
        assertGranice(1, 0, null, 0, 3, new int[]{1000, 2000, 3000, 3500},
                new long[]{5490, 8100, 10500, 11760}, false);
        assertGranice(1, 1, null, 0, 4, new int[]{1000, 2000, 3000, 3500},
                new long[]{6860, 10125, 13125, 14700}, false);
        assertGranice(2, 0, null, 3501, 5, new int[]{5000, 6000, 7000, 8000, 9000, 10000, 11000, 12000},
                new long[]{12000, 14010, 15990, 18000, 21990, 24990, 28500, 32010}, false);
        assertGranice(3, 0, 2, 12001, 6, new int[]{13000, 14000, 15000, 16000, 17000, 18000},
                new long[]{36000, 39990, 44010, 48000, 51990, 56010, 60000}, true);
        assertGranice(3, 0, 3, 12001, 7,
                new int[]{13000, 14000, 15000, 16000, 17000, 18000, 19000, 20000, 21000, 22000,
                        23000, 24000, 25000, 26000},
                new long[]{35700, 39690, 43710, 47700, 51690, 55710, 59700, 63690, 67710, 71700,
                        75690, 79710, 84000, 87990, 92000}, true);
        assertGranice(3, 0, 4, 12001, 8,
                new int[]{13000, 14000, 15000, 16000, 17000, 18000, 19000, 20000, 21000, 22000,
                        23000, 24000, 25000, 26000, 27000, 28000, 29000, 30000, 31000, 32000},
                new long[]{35700, 39690, 43710, 47700, 51690, 55710, 59700, 63690, 67710, 71700,
                        75690, 79710, 84000, 87990, 92010, 96000, 99990, 104010, 108000, 111990,
                        116010}, true);
        int[] autobusGranice = {5000, 6000, 7000, 8000, 9000, 10000, 11000, 12000, 13000, 14000,
                15000, 16000, 17000, 18000};
        long[] autobusDvijeOsovine = {11250, 13560, 13470, 14670, 18540, 21150, 21570, 25860,
                26340, 27390, 29940, 30270, 30570, 31350, 32610};
        assertGranice(4, 0, 2, 0, 9, autobusGranice, autobusDvijeOsovine, true);
        long[] autobusTriOsovine = {11250, 13470, 13560, 14670, 18540, 21150, 21570, 25860,
                26340, 27390, 29940, 30270, 30570, 31350, 32610, 33450, 34260, 36330, 37800,
                39750, 40410, 41670, 50100};
        assertGranice(4, 0, 3, 0, 10,
                new int[]{5000, 6000, 7000, 8000, 9000, 10000, 11000, 12000, 13000, 14000,
                        15000, 16000, 17000, 18000, 19000, 20000, 21000, 22000, 23000, 24000,
                        25000, 26000},
                autobusTriOsovine, true);
        long[] autobusCetiriOsovine = {11250, 13470, 13560, 14670, 18540, 21150, 21570, 25860,
                26340, 27390, 29940, 30270, 30570, 31350, 32610, 33450, 34260, 36330, 37800,
                39750, 40410, 41670, 50100, 53100, 56100, 59100, 62100, 65100, 68100};
        assertGranice(4, 0, 4, 0, 11,
                new int[]{5000, 6000, 7000, 8000, 9000, 10000, 11000, 12000, 13000, 14000,
                        15000, 16000, 17000, 18000, 19000, 20000, 21000, 22000, 23000, 24000,
                        25000, 26000, 27000, 28000, 29000, 30000, 31000, 32000},
                autobusCetiriOsovine, true);
    }

    @Test
    void premijeAoPokrivajuSvePodskupineIrazrede() {
        int[] snage = {22, 23, 33, 34, 44, 45, 55, 56, 66, 67, 84, 85, 110, 111};
        int[] p14 = {48800, 69800, 69800, 84200, 84200, 97800, 97800, 111600, 111600,
                122800, 122800, 147000, 147000, 176600};
        int[] p6 = {24400, 34900, 34900, 42100, 42100, 48900, 48900, 55800, 55800,
                61400, 61400, 73500, 73500, 88300};
        int[] p1 = {12200, 17500, 17500, 21100, 21100, 24500, 24500, 27900, 27900,
                30700, 30700, 36800, 36800, 44200};
        for (int i = 0; i < snage.length; i++) {
            assertThat(repository.pronadjiPremijuAo(1, snage[i], 14)).contains(new Novac(p14[i]));
            assertThat(repository.pronadjiPremijuAo(1, snage[i], 6)).contains(new Novac(p6[i]));
            assertThat(repository.pronadjiPremijuAo(1, snage[i], 1)).contains(new Novac(p1[i]));
        }
        assertThat(repository.pronadjiPremijuAo(1, Integer.MAX_VALUE, 6))
                .contains(new Novac(88300));

        int[] nosivosti = {1, 500, 501, 1000, 1001, 2000, 2001, 3000, 3001, 5000,
                5001, 7000, 7001, 10000, 10001, 15000, 15001};
        int[] p6Teretno = {51700, 51700, 54500, 54500, 73500, 73500, 84900, 84900,
                107300, 107300, 140000, 140000, 202500, 202500, 265400, 265400, 344000};
        for (int i = 0; i < nosivosti.length; i++) {
            assertThat(repository.pronadjiPremijuAo(2, nosivosti[i], 6))
                    .contains(new Novac(p6Teretno[i]));
        }

        assertThat(repository.pronadjiPremijuAutobusa(1, 14)).contains(new Novac(343200));
        assertThat(repository.pronadjiPremijuAutobusa(1, 6)).contains(new Novac(171600));
        assertThat(repository.pronadjiPremijuAutobusa(1, 1)).contains(new Novac(85800));
        assertThat(repository.pronadjiPremijuAutobusa(2, 14)).contains(new Novac(3600));
        assertThat(repository.pronadjiPremijuAutobusa(2, 6)).contains(new Novac(1800));
        assertThat(repository.pronadjiPremijuAutobusa(2, 1)).contains(new Novac(900));
    }

    @Test
    void zastitaOkolinePokrivaSveGrupeStarostiPogonaIoldtajmerRedove() {
        int[] godine = {0, 5, 6, 8, 9, 10, 11, 15, 16, 20, 21, 30, 31};
        int[] putnicko = {1283, 1283, 1355, 1355, 1425, 1425, 1568, 1568, 1710, 1710,
                1995, 1995, 2280};
        for (int i = 0; i < godine.length; i++) {
            assertThat(repository.pronadjiZastituOkoline(0, 1000, godine[i], false, 0))
                    .contains(new Novac(putnicko[i]));
            assertThat(repository.pronadjiZastituOkoline(0, 1000, godine[i], false, 1))
                    .contains(new Novac(putnicko[i]));
        }
        assertThat(repository.pronadjiZastituOkoline(0, 1000, 31, true, 0))
                .contains(new Novac(143));

        int[] teretnoDizel = {8100, 8100, 8550, 8550, 9000, 9000, 9900, 9900, 10800,
                10800, 12600, 12600, 14400};
        int[] teretnoElektro = {1620, 1620, 1710, 1710, 1800, 1800, 1980, 1980, 2160,
                2160, 2520, 2520, 2880};
        int[] autobusDizel = {9720, 9720, 10260, 10260, 10800, 10800, 11880, 11880, 12960,
                12960, 15120, 15120, 17280};
        int[] autobusElektro = {1944, 1944, 2052, 2052, 2160, 2160, 2376, 2376, 2592,
                2592, 3024, 3024, 3456};
        for (int i = 0; i < godine.length; i++) {
            assertThat(repository.pronadjiZastituOkoline(1, 1800, godine[i], false, 0))
                    .contains(new Novac(teretnoDizel[i]));
            assertThat(repository.pronadjiZastituOkoline(1, 1800, godine[i], false, 2))
                    .contains(new Novac(teretnoElektro[i]));
            assertThat(repository.pronadjiZastituOkoline(2, 12001, godine[i], false, 0))
                    .contains(new Novac(autobusDizel[i]));
            assertThat(repository.pronadjiZastituOkoline(2, 12001, godine[i], false, 2))
                    .contains(new Novac(autobusElektro[i]));
        }
        assertThat(repository.pronadjiZastituOkoline(1, 1800, 31, true, 0))
                .contains(new Novac(900));
        assertThat(repository.pronadjiZastituOkoline(1, 1800, 31, true, 2))
                .contains(new Novac(180));
        assertThat(repository.pronadjiZastituOkoline(2, 12001, 31, true, 0))
                .contains(new Novac(1080));
        assertThat(repository.pronadjiZastituOkoline(2, 12001, 31, true, 2))
                .contains(new Novac(216));
    }

    @Test
    void zastitaPutnickihVozilaPoklapaGraniceZapremine() {
        assertThat(repository.pronadjiZastituOkoline(0, 250, 7, false, 0)).isEmpty();
        assertThat(repository.pronadjiZastituOkoline(0, 251, 7, false, 0)).contains(new Novac(1283));
        assertThat(repository.pronadjiZastituOkoline(0, 750, 7, false, 0)).contains(new Novac(1283));
        assertThat(repository.pronadjiZastituOkoline(0, 751, 7, false, 0)).contains(new Novac(1355));
        assertThat(repository.pronadjiZastituOkoline(0, 1400, 7, false, 0)).contains(new Novac(1355));
        assertThat(repository.pronadjiZastituOkoline(0, 1401, 7, false, 0)).contains(new Novac(1425));
        assertThat(repository.pronadjiZastituOkoline(0, 2000, 7, false, 0)).contains(new Novac(1425));
        assertThat(repository.pronadjiZastituOkoline(0, 2001, 7, false, 0)).contains(new Novac(1710));
        assertThat(repository.pronadjiZastituOkoline(0, 4000, 7, false, 0)).contains(new Novac(1710));
        assertThat(repository.pronadjiZastituOkoline(0, 4001, 7, false, 0)).isEmpty();
    }

    @Test
    void putnickiKalkulatorJasnoOdbijaZapreminuIzvanTarife() {
        KalkulatorRegistracije kalkulator = new KalkulatorRegistracije(
                repository, Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC),
                new PutarinaStrategija(PutarinaObracun.UKUPNO));
        UlazKalkulatora ulaz = new UlazKalkulatora(
                VrstaVozila.PUTNICKO, Pogon.DIZEL, 2020, 4001, 22, null, null, null, null,
                6, false, PutarinaObracun.UKUPNO, false, false, false);

        assertThatThrownBy(() -> kalkulator.izracunaj(ulaz))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("kalkulator.tarifa.zastita_nedostupna");
    }

    @Test
    void porezPokrivaGornjeGraniceSvihZapreminskihRasponaIotvoreniVrh() {
        int[] gornjeGranice = {1600, 1800, 2000, 3000, 4000};
        long[] doSedamGodina = {6000, 8000, 10000, 20000, 30000};
        long[] prekoSedamGodina = {3000, 5000, 5000, 5000, 5000};
        for (int i = 0; i < gornjeGranice.length; i++) {
            assertThat(repository.pronadjiPorez(gornjeGranice[i], 7))
                    .contains(new Novac(doSedamGodina[i]));
            assertThat(repository.pronadjiPorez(gornjeGranice[i] + 1, 7))
                    .contains(new Novac(i == 0 ? doSedamGodina[1]
                            : i == 1 ? doSedamGodina[2]
                            : i == 2 ? doSedamGodina[3]
                            : doSedamGodina[4]));
            assertThat(repository.pronadjiPorez(gornjeGranice[i], 8))
                    .contains(new Novac(prekoSedamGodina[i]));
            assertThat(repository.pronadjiPorez(gornjeGranice[i] + 1, 8))
                    .contains(new Novac(5000));
        }
        assertThat(repository.pronadjiPorez(Integer.MAX_VALUE, 8)).contains(new Novac(5000));
    }

    @Test
    void promjenaFiksneNaknadeMijenjaRezultatIVracanjeNaZadanoGaVraca() {
        SqliteFiksneNaknadeRepository naknade = new SqliteFiksneNaknadeRepository(database);
        KalkulatorRegistracije kalkulator = new KalkulatorRegistracije(
                repository, Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC),
                new PutarinaStrategija(PutarinaObracun.UKUPNO));
        UlazKalkulatora ulaz = new UlazKalkulatora(
                VrstaVozila.PUTNICKO, Pogon.DIZEL, 2020, 1397, 44, null, null, null, null,
                6, false, PutarinaObracun.UKUPNO, false, false, false);
        long pocetniIznos = kalkulator.izracunaj(ulaz).ukupno().fening();

        naknade.azurirajIznos("tehnicki_pregled_dizel", new Novac(10000));
        assertThat(kalkulator.izracunaj(ulaz).ukupno().fening()).isEqualTo(pocetniIznos + 900);

        naknade.vratiIznosNaZadano("tehnicki_pregled_dizel");
        assertThat(kalkulator.izracunaj(ulaz).ukupno().fening()).isEqualTo(pocetniIznos);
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

    private void assertGranice(
            int kategorija, int pogon, Integer osovine, int pocetak, int tabela,
            int[] krajevi, long[] iznosi, boolean otvorenKraj) {
        assertThat(iznosi).hasSize(krajevi.length + (otvorenKraj ? 1 : 0));
        if (pocetak > 0) {
            assertThat(repository.pronadjiPutarinu(kategorija, pogon, osovine, pocetak - 1)).isEmpty();
        }
        assertPutarina(kategorija, pogon, osovine, pocetak, tabela, iznosi[0]);
        for (int i = 0; i < krajevi.length; i++) {
            assertPutarina(kategorija, pogon, osovine, krajevi[i], tabela, iznosi[i]);
            if (i + 1 < iznosi.length) {
                assertPutarina(kategorija, pogon, osovine, krajevi[i] + 1, tabela, iznosi[i + 1]);
            } else if (otvorenKraj) {
                assertPutarina(kategorija, pogon, osovine, krajevi[i] + 1, tabela, iznosi[i + 1]);
                assertPutarina(kategorija, pogon, osovine, Integer.MAX_VALUE, tabela, iznosi[i + 1]);
            } else {
                assertThat(repository.pronadjiPutarinu(kategorija, pogon, osovine, krajevi[i] + 1))
                        .isEmpty();
            }
        }
    }

    private void assertPutarina(
            int kategorija, int pogon, Integer osovine, int mjera, int tabela, long iznos) {
        PutarinaTarifa tarifa = repository.pronadjiPutarinu(kategorija, pogon, osovine, mjera).orElseThrow();
        assertThat(tarifa.tabela()).isEqualTo(tabela);
        assertThat(tarifa.ukupno().fening()).isEqualTo(iznos);
    }
}
