package ba.sinbase.core.evidencija;

import ba.sinbase.core.domain.PoslovnaGreska;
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

    public Stranka dodaj(Stranka stranka) {
        Objects.requireNonNull(stranka);
        if (repository.pronadji(stranka.brojPolise()).isPresent()) {
            throw new PoslovnaGreska("evidencija.stranka.broj_polise_zauzet");
        }
        repository.dodaj(stranka);
        return stranka;
    }

    public Stranka azuriraj(String stariBrojPolise, Stranka stranka) {
        Objects.requireNonNull(stariBrojPolise);
        Objects.requireNonNull(stranka);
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
        return repository.pronadji(Objects.requireNonNull(brojPolise));
    }

    public List<Stranka> pronadjiSve(SortiranjeStranaka sortiranje) {
        return repository.pronadjiSve(Objects.requireNonNull(sortiranje));
    }

    public List<Stranka> pretrazi(String izraz, SortiranjeStranaka sortiranje) {
        return repository.pretrazi(Objects.requireNonNull(izraz), Objects.requireNonNull(sortiranje));
    }

    public boolean obrisi(String brojPolise) {
        return repository.obrisi(Objects.requireNonNull(brojPolise));
    }
}
