package ba.sinbase.forms;

import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.Stavka;
import ba.sinbase.core.port.GeneratorPdfPonude;
import ba.sinbase.core.ponude.PodaciPdfPonude;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;

public final class PdfBoxGeneratorPdfPonude implements GeneratorPdfPonude {
    private static final String PUTANJA_FONTA = "/fonts/DejaVuSans.ttf";
    private static final float MARGINA = 48f;
    private static final float RAZMAK_REDA = 17f;
    private static final DateTimeFormatter FORMAT_DATUMA = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final ResourceBundle PORUKE = ResourceBundle.getBundle(
            "ba.sinbase.forms.messages_bs", Locale.ROOT, PdfBoxGeneratorPdfPonude.class.getModule());

    @Override
    public byte[] generisi(PodaciPdfPonude podaci) {
        Objects.requireNonNull(podaci);
        try (PDDocument dokument = new PDDocument();
             ByteArrayOutputStream izlaz = new ByteArrayOutputStream();
             InputStream fontUlaz = new ByteArrayInputStream(ucitajFont())) {
            PDType0Font font = PDType0Font.load(dokument, fontUlaz);
            try (PageWriter writer = new PageWriter(dokument, font)) {
                writer.tekst(podaci.naslov(), 18f);
                writer.tekst(formatiraj("ponuda.datum", podaci.datum().format(FORMAT_DATUMA)), 10f);
                writer.razmak(8f);
                writer.tekst(PORUKE.getString("ponuda.podaci_vozila"), 12f);
                for (String podatak : podaci.podaciVozila()) {
                    writer.tekst(podatak, 10f);
                }

                if (podaci.iznosPolise().isPresent()) {
                    writer.razmak(8f);
                    writer.tekst(PORUKE.getString("ponuda.opcije_promjene"), 12f);
                    if (podaci.ukljuceneOpcije().isEmpty()) {
                        writer.tekst(PORUKE.getString("ponuda.nema_opcija"), 10f);
                    } else {
                        for (String opcija : podaci.ukljuceneOpcije()) {
                            writer.tekst(formatiraj("ponuda.opcija_stavka", opcija), 10f);
                        }
                    }
                    writer.cijena(
                            PORUKE.getString("ponuda.iznos_polise"),
                            podaci.iznosPolise().orElseThrow().formatiraj(),
                            false);
                }

                writer.razmak(8f);
                writer.tekst(PORUKE.getString("ponuda.stavke_cijene"), 12f);
                for (Stavka stavka : podaci.stavke()) {
                    writer.cijena(
                            formatiraj("ponuda.stavka", stavka.naziv(), stavka.izvor()),
                            stavka.iznos().formatiraj(),
                            false);
                }
                writer.razmak(5f);
                writer.cijena(
                        PORUKE.getString("ponuda.ukupno"),
                        podaci.ukupno().formatiraj(),
                        true);
            }
            dokument.save(izlaz);
            return izlaz.toByteArray();
        } catch (IOException exception) {
            throw new PoslovnaGreska("ponuda.pdf.generisanje_neuspjesno", exception);
        }
    }

    private byte[] ucitajFont() throws IOException {
        try (InputStream ulaz = PdfBoxGeneratorPdfPonude.class.getResourceAsStream(PUTANJA_FONTA)) {
            if (ulaz == null) {
                throw new IOException("Nedostaje ugrađeni font " + PUTANJA_FONTA);
            }
            return ulaz.readAllBytes();
        }
    }

    private static String formatiraj(String kljuc, Object... argumenti) {
        return java.text.MessageFormat.format(PORUKE.getString(kljuc), argumenti);
    }

    private static final class PageWriter implements AutoCloseable {
        private final PDDocument dokument;
        private final PDType0Font font;
        private PDPage stranica;
        private PDPageContentStream stream;
        private float y;

        private PageWriter(PDDocument dokument, PDType0Font font) throws IOException {
            this.dokument = dokument;
            this.font = font;
            novaStranica();
        }

        private void tekst(String tekst, float velicina) throws IOException {
            for (String red : prelomi(tekst, velicina, sirinaSadrzaja())) {
                osigurajProstor(RAZMAK_REDA);
                upisi(red, MARGINA, y, velicina);
                y -= RAZMAK_REDA;
            }
        }

        private void cijena(String naziv, String iznos, boolean ukupno) throws IOException {
            float velicina = ukupno ? 12f : 10f;
            float sirinaIznosa = sirina(iznos, velicina);
            float sirinaNaziva = sirinaSadrzaja() - sirinaIznosa - 16f;
            List<String> redovi = prelomi(naziv, velicina, sirinaNaziva);
            osigurajProstor(redovi.size() * RAZMAK_REDA);
            for (int indeks = 0; indeks < redovi.size(); indeks++) {
                upisi(redovi.get(indeks), MARGINA, y, velicina);
                if (indeks == 0) {
                    upisi(iznos, PDRectangle.A4.getWidth() - MARGINA - sirinaIznosa, y, velicina);
                }
                y -= RAZMAK_REDA;
            }
        }

        private void razmak(float iznos) throws IOException {
            osigurajProstor(iznos);
            y -= iznos;
        }

        private void osigurajProstor(float visina) throws IOException {
            if (y - visina < MARGINA) {
                novaStranica();
            }
        }

        private void novaStranica() throws IOException {
            if (stream != null) {
                stream.close();
            }
            stranica = new PDPage(PDRectangle.A4);
            dokument.addPage(stranica);
            stream = new PDPageContentStream(dokument, stranica);
            y = stranica.getMediaBox().getHeight() - MARGINA;
        }

        private void upisi(String tekst, float x, float baseline, float velicina) throws IOException {
            stream.beginText();
            stream.setFont(font, velicina);
            stream.newLineAtOffset(x, baseline);
            stream.showText(tekst);
            stream.endText();
        }

        private List<String> prelomi(String tekst, float velicina, float maksimalnaSirina) throws IOException {
            List<String> redovi = new ArrayList<>();
            StringBuilder red = new StringBuilder();
            for (String rijec : tekst.split("\\s+")) {
                if (sirina(rijec, velicina) > maksimalnaSirina) {
                    if (!red.isEmpty()) {
                        redovi.add(red.toString());
                        red.setLength(0);
                    }
                    redovi.addAll(prelomiDuguRijec(rijec, velicina, maksimalnaSirina));
                    continue;
                }
                String kandidat = red.isEmpty() ? rijec : red + " " + rijec;
                if (!red.isEmpty() && sirina(kandidat, velicina) > maksimalnaSirina) {
                    redovi.add(red.toString());
                    red.setLength(0);
                    red.append(rijec);
                } else {
                    red.setLength(0);
                    red.append(kandidat);
                }
            }
            if (!red.isEmpty()) {
                redovi.add(red.toString());
            }
            return redovi;
        }

        private List<String> prelomiDuguRijec(
                String rijec, float velicina, float maksimalnaSirina) throws IOException {
            List<String> dijelovi = new ArrayList<>();
            StringBuilder dio = new StringBuilder();
            for (int znak : rijec.codePoints().toArray()) {
                String karakter = new String(Character.toChars(znak));
                if (!dio.isEmpty() && sirina(dio + karakter, velicina) > maksimalnaSirina) {
                    dijelovi.add(dio.toString());
                    dio.setLength(0);
                }
                dio.append(karakter);
            }
            if (!dio.isEmpty()) {
                dijelovi.add(dio.toString());
            }
            return dijelovi;
        }

        private float sirinaSadrzaja() {
            return stranica.getMediaBox().getWidth() - 2 * MARGINA;
        }

        private float sirina(String tekst, float velicina) throws IOException {
            return font.getStringWidth(tekst) / 1000f * velicina;
        }

        @Override
        public void close() throws IOException {
            if (stream != null) {
                stream.close();
                stream = null;
            }
        }
    }
}
