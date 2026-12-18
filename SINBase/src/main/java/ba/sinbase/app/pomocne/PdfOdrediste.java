package ba.sinbase.app.pomocne;

import javax.swing.filechooser.FileSystemView;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

public final class PdfOdrediste {
    private static final String ZADNJI_FOLDER = "zadnji-folder";

    private PdfOdrediste() {
    }

    public static File pocetniFolder() {
        try {
            String zapamceni = postavke().get(ZADNJI_FOLDER, "");
            if (!zapamceni.isBlank()) {
                Path folder = Path.of(zapamceni);
                if (Files.isDirectory(folder)) {
                    return folder.toFile();
                }
            }
        } catch (InvalidPathException | SecurityException ignored) {
            // Koristi početni folder ako zapamćena putanja nije dostupna.
        }

        File dokumenti = FileSystemView.getFileSystemView().getDefaultDirectory();
        Path documents = Path.of(System.getProperty("user.home"), "Documents");
        if (Files.isDirectory(documents)) {
            return documents.toFile();
        }
        return dokumenti != null && dokumenti.isDirectory() ? dokumenti : null;
    }

    public static void zapamti(Path pdf) {
        try {
            Preferences postavke = postavke();
            postavke.put(ZADNJI_FOLDER, pdf.toAbsolutePath().getParent().toString());
            postavke.flush();
        } catch (BackingStoreException | SecurityException | IllegalArgumentException ignored) {
            // PDF je već sačuvan i ako sistem ne može upisati postavku.
        }
    }

    private static Preferences postavke() {
        return Preferences.userRoot().node("ba/sinbase/app/pdf");
    }
}
