package ba.sinbase.app.view;

import javafx.animation.PauseTransition;
import javafx.css.PseudoClass;
import javafx.scene.control.Label;
import javafx.util.Duration;

public final class Obavijesti {
    private static final PseudoClass USPJEH = PseudoClass.getPseudoClass("uspjeh");
    private final Label poruka;
    private final PauseTransition trajanje = new PauseTransition(Duration.seconds(4));

    public Obavijesti(Label poruka) {
        this.poruka = poruka;
        trajanje.setOnFinished(dogadaj -> poruka.setVisible(false));
    }

    public void uspjeh(String tekst) {
        prikazi(tekst, true);
    }

    public void informacija(String tekst) {
        prikazi(tekst, false);
    }

    private void prikazi(String tekst, boolean uspjeh) {
        poruka.pseudoClassStateChanged(USPJEH, uspjeh);
        poruka.setText(tekst);
        poruka.setVisible(true);
        trajanje.playFromStart();
    }
}
