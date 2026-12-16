package ba.sinbase.core.evidencija;

import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.PromjenaEvidencije;
import ba.sinbase.core.domain.SortiranjeStranaka;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.core.port.StrankaRepository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class EvidencijaStranakaService {
    private final StrankaRepository repository;

    public EvidencijaStranakaService(StrankaRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    public void sacuvajPromjene(List<PromjenaEvidencije> promjene) {
        List<PromjenaEvidencije> zapisi = List.copyOf(promjene);
        if (!zapisi.isEmpty()) {
            repository.sacuvajPromjene(zapisi);
        }
    }

    public Stranka dodaj(Stranka stranka) {
        if (stranka == null) {
            throw new PoslovnaGreska("evidencija.stranka.podaci_obavezni");
        }
        if (repository.pronadji(stranka.brojPolise()).isPresent()) {
            throw new PoslovnaGreska("evidencija.stranka.broj_polise_zauzet");
        }
        repository.dodaj(stranka);
        return stranka;
    }

    public Stranka azuriraj(String stariBrojPolise, Stranka stranka) {
        if (stariBrojPolise == null || stariBrojPolise.isBlank()) {
            throw new PoslovnaGreska("evidencija.stranka.broj_polise_obavezan");
        }
        if (stranka == null) {
            throw new PoslovnaGreska("evidencija.stranka.podaci_obavezni");
        }
        if (repository.pronadji(stariBrojPolise).isEmpty()) {
            throw new PoslovnaGreska("evidencija.stranka.nije_pronadjena");
        }
        if (!stariBrojPolise.equals(stranka.brojPolise())
                && repository.pronadji(stranka.brojPolise()).isPresent()) {
            throw new PoslovnaGreska("evidencija.stranka.broj_polise_zauzet");
        }
        repository.azuriraj(stariBrojPolise, stranka);
        return stranka;
    }

    public Optional<Stranka> pronadji(String brojPolise) {
        if (brojPolise == null || brojPolise.isBlank()) {
            throw new PoslovnaGreska("evidencija.stranka.broj_polise_obavezan");
        }
        return repository.pronadji(brojPolise);
    }

    public List<Stranka> pronadjiSve(SortiranjeStranaka sortiranje) {
        if (sortiranje == null) {
            throw new PoslovnaGreska("evidencija.stranka.podaci_obavezni");
        }
        return repository.pronadjiSve(sortiranje);
    }

    public List<Stranka> pretrazi(String izraz, SortiranjeStranaka sortiranje) {
        if (izraz == null || izraz.isBlank()) {
            throw new PoslovnaGreska("evidencija.stranka.pretraga_obavezna");
        }
        if (sortiranje == null) {
            throw new PoslovnaGreska("evidencija.stranka.podaci_obavezni");
        }
        return repository.pretrazi(izraz, sortiranje);
    }

    public boolean obrisi(String brojPolise) {
        if (brojPolise == null || brojPolise.isBlank()) {
            throw new PoslovnaGreska("evidencija.stranka.broj_polise_obavezan");
        }
        return repository.obrisi(brojPolise);
    }
}
