package ba.sinbase.core.ponude;

import ba.sinbase.core.domain.RezultatKalkulacije;
import ba.sinbase.core.domain.UlazKalkulatora;

public record ZahtjevPonudeRegistracija(
        UlazKalkulatora ulaz,
        RezultatKalkulacije rezultat) implements ZahtjevPonude {
}
