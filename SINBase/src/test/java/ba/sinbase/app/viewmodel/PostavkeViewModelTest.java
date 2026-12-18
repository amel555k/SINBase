package ba.sinbase.app.viewmodel;

import ba.sinbase.core.domain.Novac;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PostavkeViewModelTest {
    @Test
    void prihvataSamoCijelePragoveUDozvoljenomRasponu() {
        assertThat(PostavkeViewModel.parsirajPrag(" 1 ")).hasValue(1);
        assertThat(PostavkeViewModel.parsirajPrag("365")).hasValue(365);
        assertThat(PostavkeViewModel.parsirajPrag("0")).isEmpty();
        assertThat(PostavkeViewModel.parsirajPrag("366")).isEmpty();
        assertThat(PostavkeViewModel.parsirajPrag("20,5")).isEmpty();
        assertThat(PostavkeViewModel.parsirajPrag("")).isEmpty();
    }

    @Test
    void pretvaraKMUFeningeBezZaokruzivanja() {
        assertThat(PostavkeViewModel.parsirajIznos("0")).contains(new Novac(0));
        assertThat(PostavkeViewModel.parsirajIznos("25,05")).contains(new Novac(2505));
        assertThat(PostavkeViewModel.parsirajIznos("25.5")).contains(new Novac(2550));
        assertThat(PostavkeViewModel.parsirajIznos("99999999,99")).contains(new Novac(9_999_999_999L));
    }

    @Test
    void odbijaNegativanPrevelikIliNeprecizanIznos() {
        assertThat(PostavkeViewModel.parsirajIznos("-0,01")).isEmpty();
        assertThat(PostavkeViewModel.parsirajIznos("100000000,00")).isEmpty();
        assertThat(PostavkeViewModel.parsirajIznos("0,001")).isEmpty();
        assertThat(PostavkeViewModel.parsirajIznos("")).isEmpty();
    }
}
