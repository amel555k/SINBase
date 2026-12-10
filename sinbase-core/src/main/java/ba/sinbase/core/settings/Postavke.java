package ba.sinbase.core.settings;

import ba.sinbase.core.domain.PoslovnaGreska;

public record Postavke(int pragUpozorenjaDana, RezimPrikaza rezimPrikaza) {
    public Postavke {
        if (pragUpozorenjaDana < 1 || pragUpozorenjaDana > 365) {
            throw new PoslovnaGreska("postavke.prag_neispravan");
        }
        if (rezimPrikaza == null) {
            throw new PoslovnaGreska("postavke.rezim_obavezan");
        }
    }
}
