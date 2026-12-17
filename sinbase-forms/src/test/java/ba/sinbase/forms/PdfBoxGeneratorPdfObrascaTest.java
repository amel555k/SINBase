package ba.sinbase.forms;

import ba.sinbase.core.forms.PodaciIzjaveGubitakPolice;
import ba.sinbase.core.forms.PodaciZahtjevaBonusMalus;
import ba.sinbase.core.forms.PodaciZahtjevaPovratPremije;
import ba.sinbase.core.forms.RazlogOdjave;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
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

            assertThat(tekstPolja(document, 62, 147, 338, 352)).isEqualTo("12.05.2026.");
            assertThat(tekstPolja(document, 330, 534, 709, 724)).isEqualTo("DEMO-LK");
            assertThat(tekstPolja(document, 61, 172, 319, 325)).isEqualTo("DEMO-POLISA");
            assertThat(tekstPolja(document, 384, 535, 346, 352)).isEqualTo("EUROS");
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
            assertThat(tekstPolja(document, 142, 535, 302, 308)).isEqualTo("Amina Demo");
            assertThat(tekstPolja(document, 179, 535, 336, 342)).isEqualTo("Demo adresa");
            assertThat(tekstPolja(document, 107, 535, 370, 376)).isEqualTo("DEMO-ID");
            assertThat(tekstPolja(document, 165, 535, 404, 410)).isEqualTo("061 000 000");
            assertThat(tekstPolja(document, 133, 535, 438, 444)).isEqualTo("DEMO-POLISA");
            assertThat(tekstPolja(document, 64, 535, 497, 504)).contains("Škoda", "DEMO-001");
            assertThat(tekstPolja(document, 346, 535, 538, 544)).isEqualTo("EUROS");
            assertThat(tekstPolja(document, 83, 220, 620, 626)).isEqualTo("Travnik");
            assertThat(tekstPolja(document, 99, 220, 652, 658)).isEqualTo("09.12.2026.");
        }
    }

    @Test
    void generiseA4ZahtjevZaPovratIOstavljaZakonskiTekst() throws Exception {
        byte[] pdf = generator.generisi(new PodaciZahtjevaPovratPremije(
                "Amina", "Demo", LocalDate.of(1990, 1, 1), "Demo adresa", "061 000 000",
                "Istočno Sarajevo", LocalDate.of(2026, 12, 9), "DEMO-POLISA",
                LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 1), LocalDate.of(2025, 11, 25),
                "Škoda Fabia", "DEMO-001", RazlogOdjave.PRODAJA,
                "DEMO-RACUN", "Demo banka", "DEMO-LK", "Demo Radnik"));

        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertA4(document);
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains("Amina Demo", "Škoda Fabia", "prodaja",
                    "DEMO-RACUN", "čl 45.", "Pod materijalnom i krivičnom odgovornošću");
            assertThat(tekstPolja(document, 57, 299, 66, 72)).isEqualTo("Amina Demo, 01.01.1990.");
            assertThat(tekstPolja(document, 130, 271, 109, 115)).isEqualTo("Demo adresa, 061 000 000");
            assertThat(tekstPolja(document, 420, 514, 109, 115)).isEqualTo("Istočno Sarajevo, 09.12.2026.");
            assertThat(tekstPolja(document, 333, 501, 370, 376)).isEqualTo("DEMO-RACUN");
            assertThat(tekstPolja(document, 58, 225, 391, 398)).isEqualTo("Demo banka");
            assertThat(tekstPolja(document, 387, 496, 442, 448)).isEqualTo("DEMO-POLISA");
            assertThat(tekstPolja(document, 321, 440, 690, 696)).isEqualTo("DEMO-LK");
            assertThat(tekstPolja(document, 224, 372, 716, 722)).isEqualTo("Demo Radnik");
        }
    }

    private String tekstPolja(PDDocument document, float lijevo, float desno, float vrh, float dno)
            throws Exception {
        StringBuilder sadrzaj = new StringBuilder();
        new PDFTextStripper() {
            @Override
            protected void processTextPosition(TextPosition polozaj) {
                float x = polozaj.getXDirAdj();
                float y = polozaj.getYDirAdj();
                if (x >= lijevo && x < desno && y >= vrh && y < dno) {
                    sadrzaj.append(polozaj.getUnicode());
                }
            }
        }.getText(document);
        return sadrzaj.toString().strip();
    }

    private void assertA4(PDDocument document) {
        assertThat(document.getNumberOfPages()).isEqualTo(1);
        assertThat(document.getPage(0).getMediaBox().getWidth()).isBetween(595f, 596f);
        assertThat(document.getPage(0).getMediaBox().getHeight()).isBetween(841f, 843f);
    }
}
