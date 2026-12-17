package ba.sinbase.app.viewmodel;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ObrasciViewModelTest {
    @Test
    void parsiraDatumUFormatuObrasca() {
        assertThat(ObrasciViewModel.parsirajDatum(" 29. 02. 2028. ")).isEqualTo(LocalDate.of(2028, 2, 29));
        assertThat(ObrasciViewModel.parsirajDatum("")).isNull();
    }

    @Test
    void odbijaNepostojeciDatumIPogresanFormat() {
        assertThatThrownBy(() -> ObrasciViewModel.parsirajDatum("29.02.2027."))
                .isInstanceOf(DateTimeParseException.class);
        assertThatThrownBy(() -> ObrasciViewModel.parsirajDatum("2028-02-29"))
                .isInstanceOf(DateTimeParseException.class);
    }

    @Test
    void provjeraFormataJmbgDozvoljavaSamoCifreIPrazanUnosPrepustaServisu() {
        assertThat(ObrasciViewModel.jmbgImaIspravanFormat("0000000000000")).isTrue();
        assertThat(ObrasciViewModel.jmbgImaIspravanFormat("")).isTrue();
        assertThat(ObrasciViewModel.jmbgImaIspravanFormat("DEMO-JMBG")).isFalse();
    }
}
