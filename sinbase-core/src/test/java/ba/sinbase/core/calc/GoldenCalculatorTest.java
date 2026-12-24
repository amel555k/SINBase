package ba.sinbase.core.calc;

import ba.sinbase.core.domain.FiksnaNaknada;
import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.Pogon;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.PutarinaObracun;
import ba.sinbase.core.domain.PutarinaTarifa;
import ba.sinbase.core.domain.RezultatKalkulacije;
import ba.sinbase.core.domain.Stavka;
import ba.sinbase.core.domain.UlazKalkulatora;
import ba.sinbase.core.domain.UlazPromjeneVlasnistva;
import ba.sinbase.core.domain.VrstaVozila;
import ba.sinbase.core.port.TarifeRepository;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GoldenCalculatorTest {
    private static final Pattern POLJE = Pattern.compile(
            "\"([A-Za-z0-9_]+)\"\\s*:\\s*(\"(?:\\\\.|[^\"])*\"|true|false|-?\\d+)");

    @ParameterizedTest(name = "{0}")
    @MethodSource("goldenPrimjeri")
    void izracunavaSveKomponenteIzGoldenPrimjera(String naziv, Map<String, String> primjer) {
        Assumptions.assumeFalse(primjer.containsKey("otvoreno"),
                "SRS pitanje " + primjer.get("otvoreno") + " jos nije razrijeseno");
        KalkulatorRegistracije kalkulator = new KalkulatorRegistracije(
                new PrimjerTarife(primjer), Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC),
                new PutarinaStrategija(PutarinaObracun.valueOf(
                        primjer.getOrDefault("putarinaObracun", "UKUPNO"))));
        if ("PROMJENA_VLASNISTVA".equals(primjer.get("mod"))) {
            izracunajPromjenuVlasnistva(kalkulator, naziv, primjer);
            return;
        }
        UlazKalkulatora ulaz = new UlazKalkulatora(
                VrstaVozila.valueOf(primjer.get("vrsta")),
                Pogon.valueOf(primjer.get("pogon")),
                broj(primjer, "godinaProizvodnje"),
                broj(primjer, "zapreminaCm3"),
                opcionalniBroj(primjer, "snagaKw"),
                opcionalniBroj(primjer, "masa"),
                opcionalniBroj(primjer, "nosivost"),
                opcionalniBroj(primjer, "osovine"),
                opcionalniBroj(primjer, "mjesta"),
                broj(primjer, "razred"),
                Boolean.parseBoolean(primjer.get("oldtajmer")),
                PutarinaObracun.valueOf(primjer.get("putarinaObracun")),
                Boolean.parseBoolean(primjer.get("potvrdaOVlasnistvu")),
                Boolean.parseBoolean(primjer.get("saobracajnaIskaznica")),
                Boolean.parseBoolean(primjer.get("registarskeTablice")));

        RezultatKalkulacije rezultat = kalkulator.izracunaj(ulaz);

        assertIznos(rezultat, "putarina_60", primjer, "putarina_60");
        assertIznos(rezultat, "putarina_40", primjer, "putarina_40");
        assertIznos(rezultat, "zastita_okoline", primjer, "zastita_okoline");
        assertThat(rezultat.stavke().stream()
                .filter(stavka -> stavka.izvor().equals("Fiksne naknade"))
                .mapToLong(stavka -> stavka.iznos().fening())
                .sum())
                .as("fiksne naknade (%s)", naziv)
                .isEqualTo(broj(primjer, "fiksne"));
        if (VrstaVozila.valueOf(primjer.get("vrsta")) == VrstaVozila.AUTOBUS) {
            assertIznos(rezultat, "polisa_fiksna", primjer, "polisa_fiksna");
            assertIznos(rezultat, "polisa_po_mjestu", primjer, "polisa_po_mjestu");
        } else {
            assertIznos(rezultat, "polisa", primjer, "polisa");
        }
        if (primjer.containsKey("porez")) {
            assertIznos(rezultat, "porez", primjer, "porez");
        }
        assertThat(rezultat.ukupno().fening())
                .as("ukupno (%s)", naziv)
                .isEqualTo(broj(primjer, "ukupno"));
    }

    @Test
    void odbijaNegativanIznosPoliseKodPromjeneVlasnistva() {
        KalkulatorRegistracije kalkulator = new KalkulatorRegistracije(
                new PrimjerTarife(Map.of()),
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC),
                new PutarinaStrategija(PutarinaObracun.UKUPNO));

        assertThatThrownBy(() -> kalkulator.izracunaj(
                new UlazPromjeneVlasnistva(false, false, new Novac(-1))))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("kalkulator.unos.neispravan");
        assertThatThrownBy(() -> kalkulator.izracunaj(
                new UlazPromjeneVlasnistva(false, false, null)))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("kalkulator.unos.neispravan");
    }

    @Test
    void nedostajuciUlazDajePoslovnuGreskuZaObaModa() {
        KalkulatorRegistracije kalkulator = new KalkulatorRegistracije(
                new PrimjerTarife(Map.of()),
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC),
                new PutarinaStrategija(PutarinaObracun.UKUPNO));

        assertThatThrownBy(() -> kalkulator.izracunaj((UlazKalkulatora) null))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("kalkulator.unos.obavezan");
        assertThatThrownBy(() -> kalkulator.izracunaj((UlazPromjeneVlasnistva) null))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("kalkulator.unos.obavezan");
    }

    @Test
    void nulaINegativneVrijednostiNumerickihUlazaSeOdbijaju() {
        assertNeispravan(ulaz(VrstaVozila.PUTNICKO, Pogon.DIZEL, 1000, 0, null, null,
                null, null, 6, false));
        assertNeispravan(ulaz(VrstaVozila.PUTNICKO, Pogon.DIZEL, 0, 2020, 22, null,
                null, null, 6, false));
        assertNeispravan(ulaz(VrstaVozila.PUTNICKO, Pogon.DIZEL, -1, 2020, 22, null,
                null, null, 6, false));
        assertNeispravan(ulaz(VrstaVozila.PUTNICKO, Pogon.DIZEL, 1000, 2020, -1, null,
                null, null, 6, false));
        assertNeispravan(ulaz(VrstaVozila.TERETNO, Pogon.DIZEL, 1800, 2020, null, -1,
                1, null, 6, false));
        assertNeispravan(ulaz(VrstaVozila.TERETNO, Pogon.DIZEL, 1800, 2020, null, 0,
                1, null, 6, false));
        assertNeispravan(ulaz(VrstaVozila.TERETNO, Pogon.DIZEL, 1800, 2020, null, 3500,
                -1, null, 6, false));
        assertNeispravan(ulaz(VrstaVozila.TERETNO, Pogon.DIZEL, 1800, 2020, null, 3500,
                0, null, 6, false));
        assertNeispravan(ulaz(VrstaVozila.AUTOBUS, Pogon.DIZEL, 1800, 2020, null, 5000,
                null, -1, 15, false));
        assertNeispravan(ulaz(VrstaVozila.AUTOBUS, Pogon.DIZEL, 1800, 2020, null, 5000,
                null, 1, 15, false));
        assertNeispravan(ulaz(VrstaVozila.AUTOBUS, Pogon.DIZEL, 1800, 2020, null, 5000,
                null, 2, -1, false));
        assertNeispravan(ulaz(VrstaVozila.AUTOBUS, Pogon.DIZEL, 1800, 2020, null, 5000,
                null, 2, 0, false));
        assertNeispravan(ulaz(VrstaVozila.PUTNICKO, Pogon.DIZEL, 1000, 2020, 22, null,
                null, null, 14, true));
    }

    @Test
    void starostIrazredPremijeOstajuUnutarDozvoljenihGranica() {
        assertNeispravan(ulaz(VrstaVozila.PUTNICKO, Pogon.DIZEL, 1000, 1929, 22, null,
                null, null, 1, false));
        assertNeispravan(ulaz(VrstaVozila.PUTNICKO, Pogon.DIZEL, 1000, -1, 22, null,
                null, null, 1, false));
        assertNeispravan(ulaz(VrstaVozila.PUTNICKO, Pogon.DIZEL, 1000, 2027, 22, null,
                null, null, 1, false));
        assertNeispravan(ulazSaRazredom(1000, 2020, 22, 0, false));
        assertNeispravan(ulazSaRazredom(1000, 2020, 22, 15, false));
    }

    @Test
    void prihvataMinimalnuIGornjuGodinuIrazredePremije() {
        for (int godina : List.of(1930, 2026)) {
            for (int razred : List.of(1, 14)) {
                KalkulatorRegistracije kalkulator = new KalkulatorRegistracije(
                        new PrimjerTarife(Map.of(
                                "putarinaTabela", "1",
                                "putarinaUkupnoFening", "0",
                                "putarina60Fening", "0",
                                "putarina40Fening", "0",
                                "zastitaOkolineFening", "0",
                                "polisaFening", "0",
                                "porezFening", "0")),
                        Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC),
                        new PutarinaStrategija(PutarinaObracun.UKUPNO));

                kalkulator.izracunaj(ulazSaRazredom(1, godina, 1, razred, false));
            }
        }
    }

    @Test
    void odbijaPogonBezTarifneGrupeZaZastituOkoline() {
        KalkulatorRegistracije kalkulator = new KalkulatorRegistracije(
                new PrimjerTarife(Map.of(
                        "putarinaTabela", "1",
                        "putarinaUkupnoFening", "0",
                        "putarina60Fening", "0",
                        "putarina40Fening", "0")),
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC),
                new PutarinaStrategija(PutarinaObracun.UKUPNO));

        assertThatThrownBy(() -> kalkulator.izracunaj(
                ulaz(VrstaVozila.PUTNICKO, Pogon.ALTERNATIVNI, 1000, 2020, 22,
                        null, null, null, null, false)))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("kalkulator.tarifa.zastita_nedostupna");
    }
    private void assertNeispravan(UlazKalkulatora ulaz) {
        KalkulatorRegistracije kalkulator = new KalkulatorRegistracije(
                new PrimjerTarife(Map.of()),
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC),
                new PutarinaStrategija(PutarinaObracun.UKUPNO));

        assertThatThrownBy(() -> kalkulator.izracunaj(ulaz))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("kalkulator.unos.neispravan");
    }

    private UlazKalkulatora ulaz(
            VrstaVozila vrsta, Pogon pogon, int zapremina, int godina,
            Integer snaga, Integer masa, Integer nosivost, Integer osovine,
            Integer mjesta, boolean oldtajmer) {
        return new UlazKalkulatora(
                vrsta, pogon, godina, zapremina, snaga, masa, nosivost, osovine, mjesta,
                6, oldtajmer, PutarinaObracun.UKUPNO, false, false, false);
    }

    private UlazKalkulatora ulazSaRazredom(
            int zapremina, int godina, int snaga, int razred, boolean oldtajmer) {
        return new UlazKalkulatora(
                VrstaVozila.PUTNICKO, Pogon.DIZEL, godina, zapremina, snaga, null, null, null, null,
                razred, oldtajmer, PutarinaObracun.UKUPNO, false, false, false);
    }

    private static void izracunajPromjenuVlasnistva(
            KalkulatorRegistracije kalkulator, String naziv, Map<String, String> primjer) {
        UlazPromjeneVlasnistva ulaz = new UlazPromjeneVlasnistva(
                Boolean.parseBoolean(primjer.get("potvrdaOVlasnistvu")),
                Boolean.parseBoolean(primjer.get("registarskeTablice")),
                new Novac(broj(primjer, "polisaFening")));
        RezultatKalkulacije rezultat = kalkulator.izracunaj(ulaz);

        assertIznos(rezultat, "taksa", primjer, "taksaFening");
        assertIznos(rezultat, "saobracajna_iskaznica", primjer, "saobracajnaIskaznicaFening");
        assertIznos(rezultat, "bankovna_provizija", primjer, "bankovnaProvizijaFening");
        assertOpcionalniIznos(rezultat, "potvrda_o_vlasnistvu", primjer, "potvrdaOVlasnistvuFening");
        assertOpcionalniIznos(rezultat, "registarske_tablice", primjer, "registarskeTabliceFening");
        assertIznos(rezultat, "polisa", primjer, "polisaFening");
        assertThat(rezultat.ukupno().fening())
                .as("ukupno (%s)", naziv)
                .isEqualTo(broj(primjer, "ukupnoFening"));
    }

    private static Stream<org.junit.jupiter.params.provider.Arguments> goldenPrimjeri()
            throws IOException, URISyntaxException {
        Path direktorij = Path.of(GoldenCalculatorTest.class.getResource("/golden").toURI());
        try (Stream<Path> fajlovi = Files.list(direktorij)) {
            List<org.junit.jupiter.params.provider.Arguments> primjeri = fajlovi
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .map(path -> {
                        try {
                            String json = Files.readString(path);
                            Map<String, String> polja = new HashMap<>();
                            Matcher matcher = POLJE.matcher(json);
                            while (matcher.find()) {
                                polja.put(matcher.group(1), matcher.group(2).replaceAll("^\"|\"$", ""));
                            }
                            return org.junit.jupiter.params.provider.Arguments.of(
                                    polja.get("opis"), Map.copyOf(polja));
                        } catch (IOException exception) {
                            throw new IllegalStateException("Ne mogu procitati golden test " + path, exception);
                        }
                    })
                    .toList();
            return primjeri.stream();
        }
    }

    private static int broj(Map<String, String> primjer, String polje) {
        return Integer.parseInt(primjer.get(polje));
    }

    private static Integer opcionalniBroj(Map<String, String> primjer, String polje) {
        return primjer.containsKey(polje) ? broj(primjer, polje) : null;
    }

    private static void assertIznos(
            RezultatKalkulacije rezultat, String kod, Map<String, String> primjer, String ocekivanoPolje) {
        Stavka stavka = rezultat.stavke().stream()
                .filter(item -> item.kod().equals(kod))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Nedostaje komponenta " + kod));
        assertThat(stavka.iznos().fening())
                .as("%s", kod)
                .isEqualTo(broj(primjer, ocekivanoPolje));
    }

    private static void assertOpcionalniIznos(
            RezultatKalkulacije rezultat, String kod, Map<String, String> primjer, String ocekivanoPolje) {
        long ocekivano = broj(primjer, ocekivanoPolje);
        List<Stavka> stavke = rezultat.stavke().stream()
                .filter(item -> item.kod().equals(kod))
                .toList();
        if (ocekivano == 0) {
            assertThat(stavke).as("%s nije uključena", kod).isEmpty();
        } else {
            assertThat(stavke).as("%s", kod).hasSize(1);
            assertThat(stavke.getFirst().iznos().fening()).isEqualTo(ocekivano);
        }
    }

    private static final class PrimjerTarife implements TarifeRepository {
        private final Map<String, String> primjer;

        private PrimjerTarife(Map<String, String> primjer) {
            this.primjer = primjer;
        }

        @Override
        public java.util.Optional<PutarinaTarifa> pronadjiPutarinu(
                int kategorija, int pogonGrupa, Integer brojOsovina, int mjera) {
            return java.util.Optional.of(new PutarinaTarifa(
                    broj(primjer, "putarinaTabela"),
                    new Novac(broj(primjer, "putarinaUkupnoFening")),
                    new Novac(broj(primjer, "putarina60Fening")),
                    new Novac(broj(primjer, "putarina40Fening"))));
        }

        @Override
        public java.util.Optional<Novac> pronadjiZastituOkoline(
                int grupaVozila, int zapreminaCm3, int starostGodina, boolean oldtajmer, int gorivo) {
            return java.util.Optional.of(new Novac(broj(primjer, "zastitaOkolineFening")));
        }

        @Override
        public java.util.Optional<Novac> pronadjiPremijuAo(int grupa, int vrijednost, int razred) {
            return java.util.Optional.of(new Novac(broj(primjer, "polisaFening")));
        }

        @Override
        public java.util.Optional<Novac> pronadjiPremijuAutobusa(int podskupina, int razred) {
            String polje = podskupina == 1 ? "premijaFiksnaFening" : "premijaPoMjestuFening";
            return java.util.Optional.of(new Novac(broj(primjer, polje)));
        }

        @Override
        public java.util.Optional<Novac> pronadjiPorez(int zapreminaCm3, int starostGodina) {
            return primjer.containsKey("porezFening")
                    ? java.util.Optional.of(new Novac(broj(primjer, "porezFening")))
                    : java.util.Optional.empty();
        }

        @Override
        public List<FiksnaNaknada> pronadjiFiksneNaknade(Integer vrstaVozila, int pogon) {
            List<FiksnaNaknada> rezultat = new java.util.ArrayList<>(List.of(
                    new FiksnaNaknada("taksa", "Taksa", new Novac(2000)),
                    new FiksnaNaknada("voda", "Voda", new Novac(2000)),
                    new FiksnaNaknada("stiker", "Stiker", new Novac(500)),
                    new FiksnaNaknada("bankovna_provizija", "Bankovna provizija", new Novac(1500))));
            if (Boolean.parseBoolean(primjer.get("potvrdaOVlasnistvu"))) {
                rezultat.add(new FiksnaNaknada(
                        "potvrda_o_vlasnistvu", "Potvrda o vlasništvu", new Novac(500)));
            }
            if (Boolean.parseBoolean(primjer.get("registarskeTablice"))) {
                rezultat.add(new FiksnaNaknada(
                        "registarske_tablice", "Registarske tablice", new Novac(2000)));
            }
            if (Boolean.parseBoolean(primjer.get("saobracajnaIskaznica"))) {
                rezultat.add(new FiksnaNaknada(
                        "saobracajna_iskaznica", "Saobraćajna iskaznica", new Novac(500)));
            }
            long tehnicki = switch (pogon) {
                case 0 -> 9100;
                case 1 -> 8700;
                case 2 -> 5500;
                default -> throw new IllegalArgumentException("Nepoznat pogon " + pogon);
            };
            rezultat.add(new FiksnaNaknada(
                    "tehnicki_pregled", "Tehnički pregled", new Novac(tehnicki)));
            if (vrstaVozila != null && vrstaVozila == 0) {
                rezultat.add(new FiksnaNaknada("amk_putnicko", "AMK", new Novac(800)));
            } else if (vrstaVozila != null && vrstaVozila == 1) {
                rezultat.add(new FiksnaNaknada("amk_teretno", "AMK", new Novac(1500)));
            }
            return rezultat;
        }

        @Override
        public List<FiksnaNaknada> pronadjiZajednickeFiksneNaknade() {
            return List.of(
                    new FiksnaNaknada("taksa", "Taksa", new Novac(broj(primjer, "taksaFening"))),
                    new FiksnaNaknada(
                            "potvrda_o_vlasnistvu", "Potvrda o vlasništvu",
                            new Novac(broj(primjer, "potvrdaOVlasnistvuFening"))),
                    new FiksnaNaknada(
                            "registarske_tablice", "Registarske tablice",
                            new Novac(broj(primjer, "registarskeTabliceFening"))),
                    new FiksnaNaknada(
                            "saobracajna_iskaznica", "Saobraćajna iskaznica",
                            new Novac(broj(primjer, "saobracajnaIskaznicaFening"))),
                    new FiksnaNaknada(
                            "bankovna_provizija", "Bankovna provizija",
                            new Novac(broj(primjer, "bankovnaProvizijaFening"))));
        }
    }
}
