package ba.sinbase.forms;

import ba.sinbase.core.domain.FiksnaNaknada;
import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.Pogon;
import ba.sinbase.core.domain.PutarinaObracun;
import ba.sinbase.core.domain.PutarinaTarifa;
import ba.sinbase.core.domain.Stavka;
import ba.sinbase.core.domain.UlazKalkulatora;
import ba.sinbase.core.domain.UlazPromjeneVlasnistva;
import ba.sinbase.core.domain.VrstaVozila;
import ba.sinbase.core.port.TarifeRepository;
import ba.sinbase.core.calc.KalkulatorRegistracije;
import ba.sinbase.core.calc.PutarinaStrategija;
import ba.sinbase.core.ponude.PodaciPdfPonude;
import ba.sinbase.core.ponude.PonudaService;
import ba.sinbase.core.ponude.ZahtjevPonudePromjenaVlasnistva;
import ba.sinbase.core.ponude.ZahtjevPonudeRegistracija;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class PdfBoxGeneratorPdfPonudeTest {
    private final PdfBoxGeneratorPdfPonude generator = new PdfBoxGeneratorPdfPonude();

    @Test
    void generiseA4PonuduRegistracijeSaDijakriticimaStavkamaIUkupnimIznosom() throws Exception {
        byte[] pdf = generator.generisi(new PodaciPdfPonude(
                LocalDate.of(2026, 12, 14),
                "Ponuda za registraciju",
                List.of("Vrsta vozila: Putničko", "Vozilo: DEMO-Škoda Fabia"),
                List.of(
                        new Stavka("zastita", "Zaštita okoline", new Novac(1_234), "Tabela 12"),
                        new Stavka("naknada", "Tehnički pregled", new Novac(11_266), "Fiksne naknade")),
                new Novac(12_500),
                List.of(),
                Optional.empty()));

        try (PDDocument dokument = Loader.loadPDF(pdf)) {
            assertA4Uspravno(dokument);
            String tekst = new PDFTextStripper().getText(dokument);
            assertThat(tekst).contains(
                    "Ponuda za registraciju", "14.12.2026.", "Putničko", "DEMO-Škoda Fabia",
                    "Zaštita okoline", "12,34 KM", "Tehnički pregled", "112,66 KM", "125,00 KM");
        }
    }

    @Test
    void generisePonuduPromjeneVlasnistvaSaOdabranimOpcijamaIPolisom() throws Exception {
        byte[] pdf = generator.generisi(new PodaciPdfPonude(
                LocalDate.of(2026, 12, 14),
                "Ponuda za promjenu vlasništva",
                List.of("Vozilo: DEMO-Škoda Fabia"),
                List.of(
                        new Stavka("polisa", "Polisa", new Novac(10_000), "Ručni unos"),
                        new Stavka("taksa", "Taksa", new Novac(500), "Fiksne naknade")),
                new Novac(10_500),
                List.of("Potvrda o vlasništvu", "Registarske tablice"),
                Optional.of(new Novac(10_000))));

        try (PDDocument dokument = Loader.loadPDF(pdf)) {
            assertA4Uspravno(dokument);
            String tekst = new PDFTextStripper().getText(dokument);
            assertThat(tekst).contains(
                    "Ponuda za promjenu vlasništva", "DEMO-Škoda Fabia", "Potvrda o vlasništvu",
                    "Registarske tablice", "Iznos polise", "100,00 KM", "105,00 KM");
        }
    }

    @Test
    void pdfUkupnoJeUkupnoIzKalkulatoraZaObaRejima() throws Exception {
        Clock clock = Clock.fixed(Instant.parse("2026-12-14T10:00:00Z"), ZoneOffset.UTC);
        KalkulatorRegistracije kalkulator = new KalkulatorRegistracije(
                tarife(), clock, new PutarinaStrategija(PutarinaObracun.UKUPNO));

        UlazKalkulatora ulazRegistracije = new UlazKalkulatora(
                VrstaVozila.PUTNICKO,
                Pogon.BENZIN,
                2020,
                1598,
                81,
                null,
                null,
                null,
                null,
                6,
                false,
                PutarinaObracun.UKUPNO,
                false,
                false,
                false);
        var rezultatRegistracije = kalkulator.izracunaj(ulazRegistracije);
        PonudaService service = new PonudaService(generator, clock);
        byte[] pdfRegistracije = service.generisi(
                new ZahtjevPonudeRegistracija(ulazRegistracije, rezultatRegistracije));
        try (PDDocument dokument = Loader.loadPDF(pdfRegistracije)) {
            assertA4Uspravno(dokument);
            String tekst = new PDFTextStripper().getText(dokument);
            assertThat(tekst).contains(rezultatRegistracije.ukupno().formatiraj());
            rezultatRegistracije.stavke().forEach(stavka -> assertThat(tekst).contains(stavka.naziv()));
        }

        UlazPromjeneVlasnistva ulaz = new UlazPromjeneVlasnistva(true, true, new Novac(10_000));
        var rezultat = kalkulator.izracunaj(ulaz);

        byte[] pdf = service.generisi(
                new ZahtjevPonudePromjenaVlasnistva(ulaz, "DEMO-Škoda Fabia", rezultat));

        try (PDDocument dokument = Loader.loadPDF(pdf)) {
            assertA4Uspravno(dokument);
            String tekst = new PDFTextStripper().getText(dokument);
            assertThat(tekst).contains(rezultat.ukupno().formatiraj());
            rezultat.stavke().forEach(stavka -> assertThat(tekst).contains(stavka.naziv()));
        }
    }

    private void assertA4Uspravno(PDDocument dokument) {
        assertThat(dokument.getNumberOfPages()).isPositive();
        assertThat(dokument.getPage(0).getMediaBox().getWidth()).isBetween(595f, 596f);
        assertThat(dokument.getPage(0).getMediaBox().getHeight()).isBetween(841f, 843f);
    }

    private TarifeRepository tarife() {
        return new TarifeRepository() {
            @Override
            public Optional<PutarinaTarifa> pronadjiPutarinu(
                    int kategorija, int pogonGrupa, Integer brojOsovina, int mjera) {
                return Optional.of(new PutarinaTarifa(
                        1, new Novac(5_000), new Novac(3_000), new Novac(2_000)));
            }

            @Override
            public Optional<Novac> pronadjiZastituOkoline(
                    int grupaVozila, int zapreminaCm3, int starostGodina, boolean oldtajmer, int gorivo) {
                return Optional.of(new Novac(125));
            }

            @Override
            public Optional<Novac> pronadjiPremijuAo(int grupa, int vrijednost, int razred) {
                return Optional.of(new Novac(2_500));
            }

            @Override
            public Optional<Novac> pronadjiPremijuAutobusa(int podskupina, int razred) {
                return Optional.of(new Novac(3_000));
            }

            @Override
            public Optional<Novac> pronadjiPorez(int zapreminaCm3, int starostGodina) {
                return Optional.of(new Novac(375));
            }

            @Override
            public List<FiksnaNaknada> pronadjiFiksneNaknade(Integer vrstaVozila, int pogon) {
                return List.of(new FiksnaNaknada(
                        "tehnicki_pregled", "Tehnički pregled", new Novac(1_000)));
            }

            @Override
            public List<FiksnaNaknada> pronadjiZajednickeFiksneNaknade() {
                return List.of(
                        new FiksnaNaknada("taksa", "Taksa", new Novac(200)),
                        new FiksnaNaknada("saobracajna_iskaznica", "Saobraćajna iskaznica", new Novac(300)),
                        new FiksnaNaknada(
                                "potvrda_o_vlasnistvu", "Potvrda o vlasništvu", new Novac(400)),
                        new FiksnaNaknada("registarske_tablice", "Registarske tablice", new Novac(500)),
                        new FiksnaNaknada("bankovna_provizija", "Bankovna provizija", new Novac(100)));
            }
        };
    }
}
