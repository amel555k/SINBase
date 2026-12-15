package ba.sinbase.app.view;

import ba.sinbase.app.navigacija.Navigacija;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;

import java.util.Objects;

public final class GlavniMeniController {
    private final Navigacija navigacija;

    public GlavniMeniController(Navigacija navigacija) {
        this.navigacija = Objects.requireNonNull(navigacija, "navigacija");
    }

    @FXML
    private void otvoriEkran(ActionEvent dogadaj) {
        Button dugme = (Button) dogadaj.getSource();
        navigacija.otvori((String) dugme.getUserData());
    }
}
