package ba.sinbase.app.view;

import ba.sinbase.app.navigacija.Navigacija;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

import java.util.Objects;

public final class EkranModulaController {
    private final Navigacija navigacija;
    private final String naslov;
    private final String opis;

    @FXML
    private Label naslovEkrana;
    @FXML
    private Label opisEkrana;

    public EkranModulaController(Navigacija navigacija, String naslov, String opis) {
        this.navigacija = Objects.requireNonNull(navigacija, "navigacija");
        this.naslov = Objects.requireNonNull(naslov, "naslov");
        this.opis = Objects.requireNonNull(opis, "opis");
    }

    @FXML
    private void initialize() {
        naslovEkrana.setText(naslov);
        opisEkrana.setText(opis);
    }

    @FXML
    private void vratiNaGlavniMeni() {
        navigacija.otvori(Navigacija.Ekran.GLAVNI_MENI);
    }
}
