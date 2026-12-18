package ba.sinbase.app.viewmodel;

import ba.sinbase.app.pomocne.PdfOdrediste;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.forms.ObrasciService;
import ba.sinbase.core.forms.PodaciObrasca;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.concurrent.Task;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.function.Consumer;

public final class ObrasciViewModel {
    private static final DateTimeFormatter FORMAT_DATUMA =
            DateTimeFormatter.ofPattern("d.M.uuuu.").withResolverStyle(ResolverStyle.STRICT);
    private final ObrasciService servis;
    private final Consumer<Throwable> obradaGreske;
    private final ReadOnlyBooleanWrapper zauzeto = new ReadOnlyBooleanWrapper(false);
    private byte[] dokument;

    public ObrasciViewModel(ObrasciService servis, Consumer<Throwable> obradaGreske) {
        this.servis = servis;
        this.obradaGreske = obradaGreske;
    }

    public ReadOnlyBooleanProperty zauzetoProperty() {
        return zauzeto.getReadOnlyProperty();
    }

    public void generisi(PodaciObrasca podaci, Runnable priUspjehu, Consumer<String> priNeispravnomUnosu) {
        pokreni(new Task<byte[]>() {
            @Override
            protected byte[] call() {
                byte[] pdf = servis.generisi(podaci);
                if (pdf == null || pdf.length == 0) {
                    throw new IllegalStateException("Servis je vratio prazan PDF.");
                }
                return pdf;
            }
        }, pdf -> {
            dokument = pdf;
            priUspjehu.run();
        }, greska -> {
            if (greska instanceof PoslovnaGreska poslovnaGreska) {
                priNeispravnomUnosu.accept(poslovnaGreska.porukaKorisniku());
            } else {
                obradaGreske.accept(greska);
            }
        });
    }

    public void sacuvaj(Path putanja, boolean zamijeni, Runnable priUspjehu, Runnable priGresci) {
        byte[] pdf = dokument;
        pokreni(new Task<Void>() {
            @Override
            protected Void call() throws IOException {
                upisiPdf(putanja, pdf, zamijeni);
                PdfOdrediste.zapamti(putanja);
                return null;
            }
        }, rezultat -> priUspjehu.run(), greska -> priGresci.run());
    }

    public void otvori(Runnable priUspjehu, Runnable priGresci) {
        byte[] pdf = dokument;
        pokreni(new Task<Void>() {
            @Override
            protected Void call() throws IOException {
                if (!Desktop.isDesktopSupported()
                        || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                    throw new IOException("Sistemsko otvaranje PDF-a nije dostupno.");
                }
                Path kopija = Files.createTempFile("sinbase-obrazac-", ".pdf");
                kopija.toFile().deleteOnExit();
                Files.write(kopija, pdf);
                Desktop.getDesktop().open(kopija.toFile());
                return null;
            }
        }, rezultat -> priUspjehu.run(), greska -> priGresci.run());
    }

    public void odbaciPdf() {
        dokument = null;
    }

    public static String predlozeniNazivPdfa(String nazivObrasca, LocalDate datum) {
        return nazivObrasca + "-" + datum + ".pdf";
    }

    public static Path putanjaPdfa(Path putanja) {
        String naziv = putanja.getFileName().toString();
        return naziv.toLowerCase(Locale.ROOT).endsWith(".pdf")
                ? putanja : putanja.resolveSibling(naziv + ".pdf");
    }

    static void upisiPdf(Path odrediste, byte[] pdf, boolean zamijeni) throws IOException {
        Path privremena = Files.createTempFile(odrediste.toAbsolutePath().getParent(), ".sinbase-", ".tmp");
        try {
            Files.write(privremena, pdf);
            if (zamijeni) {
                try {
                    Files.move(privremena, odrediste, StandardCopyOption.ATOMIC_MOVE,
                            StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException greska) {
                    Files.move(privremena, odrediste, StandardCopyOption.REPLACE_EXISTING);
                }
            } else {
                Files.move(privremena, odrediste);
            }
        } finally {
            Files.deleteIfExists(privremena);
        }
    }

    private <T> void pokreni(Task<T> zadatak, Consumer<T> priUspjehu, Consumer<Throwable> priGresci) {
        if (zauzeto.get()) {
            return;
        }
        zauzeto.set(true);
        zadatak.setOnSucceeded(dogadaj -> {
            zauzeto.set(false);
            priUspjehu.accept(zadatak.getValue());
        });
        zadatak.setOnFailed(dogadaj -> {
            zauzeto.set(false);
            priGresci.accept(zadatak.getException());
        });
        Thread radnik = new Thread(zadatak, "sinbase-obrazac-pdf");
        radnik.setDaemon(true);
        radnik.start();
    }

    public static LocalDate parsirajDatum(String unos) {
        String datum = unos.strip().replaceAll("\\s*\\.\\s*", ".");
        return datum.isEmpty() ? null : LocalDate.parse(datum, FORMAT_DATUMA);
    }

    public static boolean jmbgImaIspravanFormat(String jmbg) {
        // Prazan unos obrađuje servis zajedno s ostalim obaveznim poljima.
        return jmbg.matches("[0-9]*");
    }
}
