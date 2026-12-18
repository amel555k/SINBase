package ba.sinbase.app.pomocne;

import ba.sinbase.app.tema.ThemeManager;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.Button;
import javafx.stage.Window;

import java.util.ResourceBundle;

public final class DijalogPravilaKalkulatora {
    private DijalogPravilaKalkulatora() {
    }

    public static void prikazi(Window vlasnik, ThemeManager tema, ResourceBundle poruke) {
        Alert dijalog = new Alert(Alert.AlertType.INFORMATION);
        if (vlasnik != null) {
            dijalog.initOwner(vlasnik);
        }
        dijalog.setTitle(poruke.getString("kalkulator.pravila.naslov"));
        dijalog.setHeaderText(null);
        dijalog.setContentText(poruke.getString("kalkulator.pravila.opis"));
        ButtonType zatvori = new ButtonType(
                poruke.getString("kalkulator.pravila.zatvori"), ButtonBar.ButtonData.CANCEL_CLOSE);
        dijalog.getButtonTypes().setAll(zatvori);
        ((Button) dijalog.getDialogPane().lookupButton(zatvori)).setDefaultButton(true);
        tema.registruj(dijalog);
        dijalog.showAndWait();
    }
}
