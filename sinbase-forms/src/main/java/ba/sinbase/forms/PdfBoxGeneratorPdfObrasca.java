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
    private static final float NAJMANJI_FONT_POLJA = 6f;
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
        upisi(stream, page, font, 62, 314, data.brojPolice());
        upisi(stream, page, font, 385, 315, format(data.polisaOd()));
        upisi(stream, page, font, 64, 341, format(data.polisaDo()));
        upisi(stream, page, font, 386, 342, data.osiguravajuceDrustvo());
        upisi(stream, page, font, 112, 444, data.vrstaITipVozila());
        upisi(stream, page, font, 112, 478, data.brojSasije());
        upisi(stream, page, font, 112, 512, data.registarskiBroj());
        upisi(stream, page, font, 332, 713, data.brojLicneKarte());
    }

    private void popuniBonusMalus(
            PDPageContentStream stream, PDPage page, PDType0Font font, PodaciZahtjevaBonusMalus data)
            throws IOException {
        upisi(stream, page, font, 144, 297, data.imePrezime());
        upisi(stream, page, font, 181, 331, data.adresa());
        upisi(stream, page, font, 109, 365, data.idJmb());
        upisi(stream, page, font, 167, 399, data.telefon());
        upisi(stream, page, font, 135, 433, data.brojPolice());
        upisi(stream, page, font, 65, 493, String.join(" · ",
                data.vrstaVozila(), data.marka(), data.tipVozila(),
                data.brojSasije(), data.registarskeOznake()));
        upisi(stream, page, font, 348, 533, data.osiguravajuceDrustvo());
        upisi(stream, page, font, 84, 615, data.mjesto());
        upisi(stream, page, font, 101, 647, format(data.datumPodnosenja()));
    }

    private void popuniPovrat(
            PDPageContentStream stream, PDPage page, PDType0Font font, PodaciZahtjevaPovratPremije data)
            throws IOException {
        upisiNaLiniju(stream, page, font, 58, 298, 69, false,
                data.ime() + " " + data.prezime() + ", " + format(data.datumRodjenja()));
        upisiMjestoIDatum(stream, page, font, data.mjesto() + ", " + format(data.datumPodnosenja()));
        upisiNaLiniju(stream, page, font, 58, 270, 113.5f, true,
                data.adresa() + ", " + data.telefon());
        upisi(stream, page, font, 278, 243, data.brojPolice());
        upisi(stream, page, font, 466, 243, format(data.polisaOd()));
        upisi(stream, page, font, 76, 265, format(data.polisaDo()));
        upisi(stream, page, font, 246, 265, format(data.datumOdjave()));
        upisi(stream, page, font, 56, 287, data.markaVozila());
        upisi(stream, page, font, 260, 287, data.registarskeOznake());
        upisi(stream, page, font, 375, 287, razlog(data.razlogOdjave()));
        upisi(stream, page, font, 335, 365, data.brojRacuna());
        upisi(stream, page, font, 61, 386, data.banka());
        upisi(stream, page, font, 389, 437, data.brojPolice());
        upisi(stream, page, font, 323, 685, data.brojLicneKarte());
        upisi(stream, page, font, 226, 711, data.imeRadnika());
    }

    private void upisiMjestoIDatum(
            PDPageContentStream stream, PDPage page, PDType0Font font, String tekst) throws IOException {
        float pocetak = 430;
        if (font.getStringWidth(tekst) / 1000f * NAJMANJI_FONT_POLJA > 82) {
            pocetak = 421;
            float linija = page.getMediaBox().getHeight() - 115.5f;
            stream.setLineWidth(0.5f);
            stream.moveTo(420, linija);
            stream.lineTo(430, linija);
            stream.stroke();
        }
        upisiNaLiniju(stream, page, font, pocetak, 512, 113.5f, false, tekst);
    }

    private void upisi(
            PDPageContentStream stream, PDPage page, PDType0Font font,
            float x, float vrh, String tekst) throws IOException {
        float sirina = font.getStringWidth(tekst) / 1000f * VELICINA_FONTA;
        if (x + sirina > page.getMediaBox().getWidth() - MARGINA) {
            throw new PoslovnaGreska("obrasci.pdf.polje_predugacko");
        }
        upisiTekst(stream, page, font, x, vrh + VELICINA_FONTA, VELICINA_FONTA, tekst);
    }

    private void upisiNaLiniju(
            PDPageContentStream stream, PDPage page, PDType0Font font,
            float lijevo, float desno, float osnovica, boolean poravnajDesno, String tekst)
            throws IOException {
        float sirinaPoTacki = font.getStringWidth(tekst) / 1000f;
        float velicina = Math.min(VELICINA_FONTA, (desno - lijevo) / sirinaPoTacki);
        if (velicina < NAJMANJI_FONT_POLJA) {
            throw new PoslovnaGreska("obrasci.pdf.polje_predugacko");
        }
        float x = poravnajDesno ? desno - sirinaPoTacki * velicina : lijevo;
        upisiTekst(stream, page, font, x, osnovica, velicina, tekst);
    }

    private void upisiTekst(
            PDPageContentStream stream, PDPage page, PDType0Font font,
            float x, float osnovica, float velicina, String tekst) throws IOException {
        stream.beginText();
        stream.setFont(font, velicina);
        stream.newLineAtOffset(x, page.getMediaBox().getHeight() - osnovica);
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
