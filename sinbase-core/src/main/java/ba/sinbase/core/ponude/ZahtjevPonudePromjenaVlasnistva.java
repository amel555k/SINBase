package ba.sinbase.core.ponude;

import ba.sinbase.core.domain.RezultatKalkulacije;
import ba.sinbase.core.domain.UlazPromjeneVlasnistva;

public record ZahtjevPonudePromjenaVlasnistva(
        UlazPromjeneVlasnistva ulaz,
        String opisVozila,
        RezultatKalkulacije rezultat) implements ZahtjevPonude {
}
