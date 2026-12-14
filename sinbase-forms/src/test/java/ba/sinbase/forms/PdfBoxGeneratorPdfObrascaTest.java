package ba.sinbase.forms;

import ba.sinbase.core.forms.PodaciIzjaveGubitakPolice;
import ba.sinbase.core.forms.PodaciZahtjevaBonusMalus;
import ba.sinbase.core.forms.PodaciZahtjevaPovratPremije;
import ba.sinbase.core.forms.RazlogOdjave;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class PdfBoxGeneratorPdfObrascaTest {
    private final PdfBoxGeneratorPdfObrasca generator = new PdfBoxGeneratorPdfObrasca();

    @Test
    void generiseA4IzjavuSaUnicodePoljimaIFiksnimTekstom() throws Exception {
        byte[] pdf = generator.generisi(new PodaciIzjaveGubitakPolice(
                "Željko Čović", "DEMO-ID", "Ulica čempresa 1", "DEMO-POLISA",
                LocalDate.of(2025, 5, 12), LocalDate.of(2026, 5, 12),
                "EUROS", "Putničko vozilo · Škoda", "DEMO-ŠASIJA", "DEMO-001", "DEMO-LK"));

        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertA4(document);
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains("Željko Čović", "Ulica čempresa 1", "DEMO-ŠASIJA",
                    "pod punom moralnom", "izgubio pod neutvrđenim okolnostima");
        }
    }

    @Test
    void generiseA4ZahtjevBonusMalusSaVozilomIDatumom() throws Exception {
        byte[] pdf = generator.generisi(new PodaciZahtjevaBonusMalus(
                "Amina Demo", "Demo adresa", "DEMO-ID", "061 000 000", "DEMO-POLISA",
                "Putničko", "Škoda", "Fabia", "DEMO-SASIJA", "DEMO-001",
                "EUROS", "Travnik", LocalDate.of(2026, 12, 9)));

        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertA4(document);
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains("Amina Demo", "Škoda", "DEMO-SASIJA",
                    "Travnik", "09.12.2026.", "Z A H T J E V");
        }
    }

    @Test
    void generiseA4ZahtjevZaPovratIOstavljaZakonskiTekst() throws Exception {
        byte[] pdf = generator.generisi(new PodaciZahtjevaPovratPremije(
                "Amina", "Demo", LocalDate.of(1990, 1, 1), "Demo adresa", "061 000 000",
                "Travnik", LocalDate.of(2026, 12, 9), "DEMO-POLISA",
                LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 1), LocalDate.of(2025, 11, 25),
                "Škoda Fabia", "DEMO-001", RazlogOdjave.PRODAJA,
                "DEMO-RACUN", "Demo banka", "DEMO-LK", "Demo Radnik"));

        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertA4(document);
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains("Amina Demo", "Škoda Fabia", "prodaja",
                    "DEMO-RACUN", "čl 45.", "Pod materijalnom i krivičnom odgovornošću");
        }
    }

    private void assertA4(PDDocument document) {
        assertThat(document.getNumberOfPages()).isEqualTo(1);
        assertThat(document.getPage(0).getMediaBox().getWidth()).isBetween(595f, 596f);
        assertThat(document.getPage(0).getMediaBox().getHeight()).isBetween(841f, 843f);
    }
}
