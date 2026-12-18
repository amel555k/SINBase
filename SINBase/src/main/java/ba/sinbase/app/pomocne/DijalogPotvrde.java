package ba.sinbase.app.pomocne;

import ba.sinbase.app.tema.ThemeManager;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.stage.Window;

import java.util.ResourceBundle;

public final class DijalogPotvrde {
    private DijalogPotvrde() {
    }

    public static boolean prikazi(
            Window vlasnik, ThemeManager tema, ResourceBundle poruke, String naslov,
            String opis, String potvrda, String detalji) {
        ButtonType odustani = new ButtonType(
                poruke.getString("evidencija.dialog.odustani"), ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType potvrdi = new ButtonType(poruke.getString(potvrda), ButtonBar.ButtonData.OK_DONE);
        Alert dijalog = new Alert(Alert.AlertType.CONFIRMATION, "", odustani, potvrdi);
        dijalog.initOwner(vlasnik);
        String naslovDijaloga = poruke.getString(naslov);
        dijalog.setTitle(naslovDijaloga);
        dijalog.setHeaderText(detalji == null ? naslovDijaloga : naslovDijaloga + "\n" + detalji);
        Label sadrzaj = new Label(poruke.getString(opis));
        sadrzaj.setWrapText(true);
        sadrzaj.getStyleClass().add("message-error");
        dijalog.getDialogPane().setContent(sadrzaj);
        Button dugmeOdustani = (Button) dijalog.getDialogPane().lookupButton(odustani);
        Button dugmePotvrdi = (Button) dijalog.getDialogPane().lookupButton(potvrdi);
        dugmeOdustani.getStyleClass().add("button-secondary");
        dugmePotvrdi.getStyleClass().add("button-danger");
        dugmeOdustani.setDefaultButton(true);
        dugmePotvrdi.setDefaultButton(false);
        tema.registruj(dijalog);
        return dijalog.showAndWait().filter(potvrdi::equals).isPresent();
    }
}
