package ba.sinbase.app.view;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class EvidencijaDijalogControllerTest {
    @Test
    @DisplayName("parsira datum istim formatom kojim ga DatePicker prikazuje")
    void parsiraPrikazaniFormatDatuma() {
        assertThat(EvidencijaDijalogController.parsirajDatum("16. 12. 2026."))
                .isEqualTo(LocalDate.of(2026, 12, 16));
    }

    @Test
    @DisplayName("ne prihvata neispravan unos datuma")
    void odbijaNeispravanDatum() {
        assertThat(EvidencijaDijalogController.parsirajDatum("31. 02. 2026."))
                .isNull();
    }
}
