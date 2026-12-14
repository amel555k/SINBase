package ba.sinbase.context;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Objects;
import java.util.Set;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public final class DnevnikAplikacije implements AutoCloseable {
    private static final int MAKSIMALNA_VELICINA_FAJLA = 1_048_576;
    private static final int MAKSIMALAN_BROJ_FAJLOVA = 5;
    private static final int MAKSIMALAN_BROJ_OKVIRA = 40;
    private static final int MAKSIMALNA_DUBINA_UZROKA = 8;

    private final Logger logger;
    private final FileHandler fileHandler;
    private final Thread.UncaughtExceptionHandler prethodniHandler;
    private final Thread.UncaughtExceptionHandler uncaughtExceptionHandler;
    private volatile boolean zatvoren;

    public static DnevnikAplikacije otvori(Path direktorij) throws IOException {
        return new DnevnikAplikacije(
                direktorij, MAKSIMALNA_VELICINA_FAJLA, MAKSIMALAN_BROJ_FAJLOVA);
    }

    DnevnikAplikacije(Path direktorij, int ogranicenjeBajta, int brojFajlova) throws IOException {
        Objects.requireNonNull(direktorij, "direktorij");
        if (ogranicenjeBajta < 1 || brojFajlova < 1) {
            throw new IllegalArgumentException("Ograničenja rotacije moraju biti pozitivna.");
        }

        Files.createDirectories(direktorij);
        fileHandler = new FileHandler(
                direktorij.resolve("sinbase-%g.log").toString(),
                ogranicenjeBajta,
                brojFajlova,
                true);
        fileHandler.setEncoding(StandardCharsets.UTF_8.name());
        fileHandler.setFormatter(new PrivacyFormatter());

        logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.setLevel(Level.ALL);
        fileHandler.setLevel(Level.ALL);
        logger.addHandler(fileHandler);

        prethodniHandler = Thread.getDefaultUncaughtExceptionHandler();
        uncaughtExceptionHandler = (thread, exception) -> evidentirajGresku(exception);
        Thread.setDefaultUncaughtExceptionHandler(uncaughtExceptionHandler);
    }

    public void evidentirajGresku(Throwable greska) {
        Objects.requireNonNull(greska, "greska");
        if (zatvoren) {
            throw new IllegalStateException("Dnevnik aplikacije je zatvoren.");
        }
        logger.log(Level.SEVERE, siguranOpis(greska));
    }

    private String siguranOpis(Throwable greska) {
        StringBuilder opis = new StringBuilder();
        Set<Throwable> posjeceni = Collections.newSetFromMap(new IdentityHashMap<>());
        dodajIzuzetak(opis, greska, posjeceni, 0);
        return opis.toString();
    }

    private void dodajIzuzetak(
            StringBuilder opis, Throwable greska, Set<Throwable> posjeceni, int dubina) {
        if (!posjeceni.add(greska)) {
            opis.append("Cause cycle omitted").append(System.lineSeparator());
            return;
        }
        if (dubina > MAKSIMALNA_DUBINA_UZROKA) {
            opis.append("Further causes omitted").append(System.lineSeparator());
            return;
        }

        // Exception messages may contain customer data; record only structural details.
        opis.append("Exception type: ").append(greska.getClass().getName())
                .append(System.lineSeparator());
        StackTraceElement[] okviri = greska.getStackTrace();
        int brojOkvira = Math.min(okviri.length, MAKSIMALAN_BROJ_OKVIRA);
        for (int indeks = 0; indeks < brojOkvira; indeks++) {
            opis.append("  at ").append(okviri[indeks]).append(System.lineSeparator());
        }
        if (okviri.length > brojOkvira) {
            opis.append("  remaining stack frames omitted").append(System.lineSeparator());
        }

        for (Throwable potisnuti : greska.getSuppressed()) {
            opis.append("Suppressed: ");
            dodajIzuzetak(opis, potisnuti, posjeceni, dubina + 1);
        }
        Throwable uzrok = greska.getCause();
        if (uzrok != null) {
            opis.append("Caused by: ");
            dodajIzuzetak(opis, uzrok, posjeceni, dubina + 1);
        }
    }

    @Override
    public synchronized void close() {
        if (zatvoren) {
            return;
        }
        zatvoren = true;
        logger.removeHandler(fileHandler);
        fileHandler.close();
        if (Thread.getDefaultUncaughtExceptionHandler() == uncaughtExceptionHandler) {
            Thread.setDefaultUncaughtExceptionHandler(prethodniHandler);
        }
    }

    private static final class PrivacyFormatter extends Formatter {
        @Override
        public String format(LogRecord record) {
            return DateTimeFormatter.ISO_INSTANT.format(record.getInstant())
                    + " " + record.getLevel().getName()
                    + System.lineSeparator()
                    + record.getMessage()
                    + System.lineSeparator();
        }
    }
}
