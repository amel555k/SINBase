package ba.sinbase.core.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PoslovnaGreskaTest {
    @Test
    void dajeSigurnuBosanskuPorukuBezPromjeneKljucevaKompatibilnosti() {
        PoslovnaGreska greska = new PoslovnaGreska("evidencija.stranka.telefon_neispravan");

        assertThat(greska.kljucPoruke()).isEqualTo("evidencija.stranka.telefon_neispravan");
        assertThat(greska.getMessage()).isEqualTo("evidencija.stranka.telefon_neispravan");
        assertThat(greska.porukaKorisniku()).isEqualTo("Provjerite uneseni broj telefona.");
    }

    @Test
    void nepoznatKljucNeIzlazeSadrzajKljucaKorisniku() {
        assertThat(new PoslovnaGreska("interni.tehnicki.kljuc").porukaKorisniku())
                .isEqualTo("Zahtjev nije moguće izvršiti. Provjerite unesene podatke i pokušajte ponovo.");
    }
}
