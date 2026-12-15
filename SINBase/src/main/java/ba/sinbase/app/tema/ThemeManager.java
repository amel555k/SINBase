package ba.sinbase.app.tema;

import ba.sinbase.core.settings.RezimPrikaza;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.Scene;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.text.Font;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;

public final class ThemeManager {
    private static final String RESURSI = "/ba/sinbase/app/";
    private static final String OSNOVNI_STIL = stylesheet("css/base.css");
    private static final String DNEVNI_STIL = stylesheet("css/light.css");
    private static final String NOCNI_STIL = stylesheet("css/dark.css");
    private static final String[] FONTOVI = {
            "fonts/Inter-Regular.ttf",
            "fonts/Inter-Medium.ttf",
            "fonts/Inter-SemiBold.ttf"
    };

    private final Set<Scene> scene = Collections.newSetFromMap(new WeakHashMap<>());
    private final Set<DialogPane> dijalozi =
            Collections.newSetFromMap(new WeakHashMap<>());
    private final ReadOnlyObjectWrapper<RezimPrikaza> rezim;

    public ThemeManager(RezimPrikaza pocetniRezim) {
        rezim = new ReadOnlyObjectWrapper<>(
                Objects.requireNonNull(pocetniRezim, "pocetniRezim"));
        ucitajFontove();
    }

    public void registruj(Scene scena) {
        scene.add(Objects.requireNonNull(scena, "scena"));
        primijeniStilove(scena.getStylesheets());
    }

    public void registruj(Dialog<?> dijalog) {
        Objects.requireNonNull(dijalog, "dijalog");
        DialogPane panel = dijalog.getDialogPane();
        dijalozi.add(panel);
        primijeniStilove(panel.getStylesheets());
        dijalog.setOnShowing(dogadaj -> primijeniStilove(panel.getStylesheets()));
    }

    public void primijeni(RezimPrikaza noviRezim) {
        rezim.set(Objects.requireNonNull(noviRezim, "noviRezim"));
        scene.forEach(scena -> primijeniStilove(scena.getStylesheets()));
        dijalozi.forEach(panel -> primijeniStilove(panel.getStylesheets()));
    }

    public RezimPrikaza rezim() {
        return rezim.get();
    }

    public ReadOnlyObjectProperty<RezimPrikaza> rezimProperty() {
        return rezim.getReadOnlyProperty();
    }

    private void primijeniStilove(java.util.List<String> stilovi) {
        stilovi.clear();
        stilovi.add(OSNOVNI_STIL);
        stilovi.add(rezim.get() == RezimPrikaza.DNEVNI ? DNEVNI_STIL : NOCNI_STIL);
    }

    private static void ucitajFontove() {
        for (String font : FONTOVI) {
            try (InputStream ulaz = ThemeManager.class.getResourceAsStream(RESURSI + font)) {
                if (ulaz == null || Font.loadFont(ulaz, 14) == null) {
                    throw new IllegalStateException();
                }
            } catch (IOException greska) {
                throw new IllegalStateException(greska);
            }
        }
    }

    private static String stylesheet(String putanja) {
        URL resurs = ThemeManager.class.getResource(RESURSI + putanja);
        if (resurs == null) {
            throw new IllegalStateException();
        }
        return resurs.toExternalForm();
    }
}
