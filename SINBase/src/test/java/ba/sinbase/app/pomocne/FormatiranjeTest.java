package ba.sinbase.app.pomocne;

import ba.sinbase.core.domain.Novac;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class FormatiranjeTest {
    @Test
    @DisplayName("formatira novac u KM bez decimalnog tipa")
    void formatiraNovac() {
        assertThat(FormatiranjeNovca.formatiraj(new Novac(1215)))
                .isEqualTo("12,15 KM");
    }

    @Test
    @DisplayName("formatira datum prema bosanskom obrascu")
    void formatiraDatum() {
        assertThat(FormatiranjeDatuma.formatiraj(LocalDate.of(2026, 12, 15)))
                .isEqualTo("15. 12. 2026.");
    }
}
