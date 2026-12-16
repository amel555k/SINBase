package ba.sinbase.core.domain;

/** Dodavanje nema prethodni zapis, a brisanje nema novi zapis. */
public record PromjenaEvidencije(Stranka prije, Stranka poslije) {
    public PromjenaEvidencije {
        if (prije == null && poslije == null) {
            throw new PoslovnaGreska("evidencija.stranka.podaci_obavezni");
        }
    }
}
