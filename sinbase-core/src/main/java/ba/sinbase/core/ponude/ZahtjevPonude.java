package ba.sinbase.core.ponude;

import ba.sinbase.core.domain.RezultatKalkulacije;

public sealed interface ZahtjevPonude
        permits ZahtjevPonudeRegistracija, ZahtjevPonudePromjenaVlasnistva {
    RezultatKalkulacije rezultat();
}
