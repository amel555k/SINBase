package ba.sinbase.app.pomocne;

import ba.sinbase.app.tema.ThemeManager;
import ba.sinbase.context.DnevnikAplikacije;
import ba.sinbase.context.PorukeZaKorisnika;
import ba.sinbase.context.SinBaseContextException;
import ba.sinbase.core.domain.PoslovnaGreska;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.Objects;
import java.util.ResourceBundle;

public final class ObradaGresaka {
    private static final ResourceBundle PORUKE =
            ResourceBundle.getBundle("ba.sinbase.app.messages_bs");

    private ObradaGresaka() {
    }

    public static void prikazi(
            Throwable greska, Window vlasnik, DnevnikAplikacije dnevnik) {
        prikazi(greska, vlasnik, dnevnik, null);
    }

    public static void prikazi(
            Throwable greska,
            Window vlasnik,
            DnevnikAplikacije dnevnik,
            ThemeManager themeManager) {
        Objects.requireNonNull(greska, "greska");
        String poruka;
        if (greska instanceof PoslovnaGreska) {
            poruka = PorukeZaKorisnika.za(greska);
        } else if (greska instanceof SinBaseContextException) {
            poruka = greska.getMessage();
        } else {
            if (dnevnik != null) {
                dnevnik.evidentirajGresku(greska);
            }
            poruka = PorukeZaKorisnika.za(greska);
        }

        Alert dijalog = new Alert(Alert.AlertType.ERROR);
        if (vlasnik != null && (!(vlasnik instanceof Stage stage) || stage.isShowing())) {
            dijalog.initOwner(vlasnik);
        }
        dijalog.setTitle(PORUKE.getString("greska.naslov"));
        dijalog.setHeaderText(null);
        dijalog.setContentText(poruka);
        if (themeManager != null) {
            themeManager.registruj(dijalog);
        }
        dijalog.showAndWait();
    }
}
