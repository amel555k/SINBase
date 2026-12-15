package ba.sinbase.app.galerija;

import ba.sinbase.core.settings.Postavke;
import ba.sinbase.core.settings.RezimPrikaza;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GalerijaViewModelTest {
    @Test
    @DisplayName("promjena teme čuva postojeći prag upozorenja")
    void promjenaTemeCuvaPragUpozorenja() {
        Postavke trenutne = new Postavke(20, RezimPrikaza.DNEVNI);

        assertThat(GalerijaViewModel.saRezimom(trenutne, RezimPrikaza.NOCNI))
                .isEqualTo(new Postavke(20, RezimPrikaza.NOCNI));
    }
}
