package ba.sinbase.app.view;

import ba.sinbase.app.navigacija.Navigacija;
import javafx.fxml.FXML;

import java.util.Objects;

public final class EkranModulaController {
    private final Navigacija navigacija;

    public EkranModulaController(Navigacija navigacija) {
        this.navigacija = Objects.requireNonNull(navigacija, "navigacija");
    }

    @FXML
    private void vratiNaGlavniMeni() {
        navigacija.otvori(Navigacija.Ekran.GLAVNI_MENI);
    }
}
