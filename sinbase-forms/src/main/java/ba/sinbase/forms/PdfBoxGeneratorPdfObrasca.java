package ba.sinbase.forms;

import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.forms.PodaciIzjaveGubitakPolice;
import ba.sinbase.core.forms.PodaciObrasca;
import ba.sinbase.core.forms.PodaciZahtjevaBonusMalus;
import ba.sinbase.core.forms.PodaciZahtjevaPovratPremije;
import ba.sinbase.core.forms.RazlogOdjave;
import ba.sinbase.core.forms.TipObrasca;
import ba.sinbase.core.port.GeneratorPdfObrasca;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.PDPageContentStream.AppendMode;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public final class PdfBoxGeneratorPdfObrasca implements GeneratorPdfObrasca {
    private static final float VELICINA_FONTA = 8.5f;
    private static final float MARGINA = 42f;
    private static final DateTimeFormatter FORMAT_DATUMA = DateTimeFormatter.ofPattern("dd.MM.yyyy.");

    @Override
    public byte[] generisi(PodaciObrasca podaci) {
        Objects.requireNonNull(podaci);
        try {
            byte[] sablon = ucitajResurs(sablon(podaci.tip()));
            byte[] fontBytes = ucitajResurs("/fonts/DejaVuSans.ttf");
            try (PDDocument dokument = Loader.loadPDF(sablon);
                 ByteArrayOutputStream izlaz = new ByteArrayOutputStream();
                 InputStream fontUlaz = new java.io.ByteArrayInputStream(fontBytes)) {
                PDPage stranica = dokument.getPage(0);
                PDType0Font font = PDType0Font.load(dokument, fontUlaz);
                try (PDPageContentStream sadrzaj = new PDPageContentStream(
                        dokument, stranica, AppendMode.APPEND, true, true)) {
                    if (podaci instanceof PodaciIzjaveGubitakPolice izjava) {
                        popuniIzjavu(sadrzaj, stranica, font, izjava);
                    } else if (podaci instanceof PodaciZahtjevaBonusMalus zahtjev) {
                        popuniBonusMalus(sadrzaj, stranica, font, zahtjev);
                    } else if (podaci instanceof PodaciZahtjevaPovratPremije zahtjev) {
                        popuniPovrat(sadrzaj, stranica, font, zahtjev);
                    } else {
                        throw new PoslovnaGreska("obrasci.tip.nije_podrzan");
                    }
                }
                dokument.save(izlaz);
                return izlaz.toByteArray();
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private void popuniIzjavu(
            PDPageContentStream stream, PDPage page, PDType0Font font, PodaciIzjaveGubitakPolice data)
            throws IOException {
        upisi(stream, page, font, 116, 234, data.imePrezime());
        upisi(stream, page, font, 371, 234, data.jmbg());
        upisi(stream, page, font, 98, 261, data.adresa());
        upisi(stream, page, font, 62, 307, data.brojPolice());
        upisi(stream, page, font, 385, 315, format(data.polisaOd()));
        upisi(stream, page, font, 500, 315, format(data.polisaDo()));
        upisi(stream, page, font, 375, 342, data.osiguravajuceDrustvo());
        upisi(stream, page, font, 112, 444, data.vrstaITipVozila());
        upisi(stream, page, font, 112, 478, data.brojSasije());
        upisi(stream, page, font, 112, 512, data.registarskiBroj());
        upisi(stream, page, font, 375, 690, data.brojLicneKarte());
    }

    private void popuniBonusMalus(
            PDPageContentStream stream, PDPage page, PDType0Font font, PodaciZahtjevaBonusMalus data)
            throws IOException {
        upisi(stream, page, font, 65, 313, data.imePrezime());
        upisi(stream, page, font, 65, 347, data.adresa());
        upisi(stream, page, font, 65, 381, data.idJmb());
        upisi(stream, page, font, 65, 415, data.telefon());
        upisi(stream, page, font, 65, 449, data.brojPolice());
        upisi(stream, page, font, 65, 483, String.join(" · ",
                data.vrstaVozila(), data.marka(), data.tipVozila(),
                data.brojSasije(), data.registarskeOznake()));
        upisi(stream, page, font, 65, 549, data.osiguravajuceDrustvo());
        upisi(stream, page, font, 84, 619, data.mjesto());
        upisi(stream, page, font, 84, 651, format(data.datumPodnosenja()));
    }

    private void popuniPovrat(
            PDPageContentStream stream, PDPage page, PDType0Font font, PodaciZahtjevaPovratPremije data)
            throws IOException {
        upisi(stream, page, font, 257, 78, data.ime() + " " + data.prezime()
                + ", rođen/a " + format(data.datumRodjenja()));
        upisi(stream, page, font, 430, 105, data.mjesto());
        upisi(stream, page, font, 430, 121, format(data.datumPodnosenja()));
        upisi(stream, page, font, 56, 137, data.adresa() + ", " + data.telefon());
        upisi(stream, page, font, 278, 243, data.brojPolice());
        upisi(stream, page, font, 466, 243, format(data.polisaOd()));
        upisi(stream, page, font, 76, 265, format(data.polisaDo()));
        upisi(stream, page, font, 246, 265, format(data.datumOdjave()));
        upisi(stream, page, font, 56, 287, data.markaVozila());
        upisi(stream, page, font, 260, 287, data.registarskeOznake());
        upisi(stream, page, font, 375, 287, razlog(data.razlogOdjave()));
        upisi(stream, page, font, 310, 365, data.brojRacuna());
        upisi(stream, page, font, 56, 391, data.banka());
        upisi(stream, page, font, 260, 448, data.brojPolice());
        upisi(stream, page, font, 300, 685, data.brojLicneKarte());
        upisi(stream, page, font, 268, 727, data.imeRadnika());
    }

    private void upisi(
            PDPageContentStream stream, PDPage page, PDType0Font font,
            float x, float vrh, String tekst) throws IOException {
        float sirina = font.getStringWidth(tekst) / 1000f * VELICINA_FONTA;
        if (x + sirina > page.getMediaBox().getWidth() - MARGINA) {
            throw new PoslovnaGreska("obrasci.pdf.polje_predugacko");
        }
        stream.beginText();
        stream.setFont(font, VELICINA_FONTA);
        stream.newLineAtOffset(x, page.getMediaBox().getHeight() - vrh - VELICINA_FONTA);
        stream.showText(tekst);
        stream.endText();
    }

    private String razlog(RazlogOdjave razlog) {
        return switch (razlog) {
            case PRODAJA -> "prodaja";
            case MIROVANJE -> "mirovanje";
            case RASHODOVANJE -> "rashodovanje";
            case UNISTENJE -> "uništenje";
        };
    }

    private String format(LocalDate datum) {
        return datum.format(FORMAT_DATUMA);
    }

    private String sablon(TipObrasca tip) {
        return switch (tip) {
            case IZJAVA_GUBITAK_POLICE -> "/templates/izjava_gubitak_police.pdf";
            case ZAHTJEV_BONUS_MALUS -> "/templates/zahtjev_bonus_malus.pdf";
            case ZAHTJEV_POVRAT_PREMIJE -> "/templates/zahtjev_povrat_premije.pdf";
        };
    }

    private byte[] ucitajResurs(String putanja) throws IOException {
        try (InputStream ulaz = PdfBoxGeneratorPdfObrasca.class.getResourceAsStream(putanja)) {
            if (ulaz == null) {
                throw new IOException("Nedostaje resurs " + putanja);
            }
            return ulaz.readAllBytes();
        }
    }
}
