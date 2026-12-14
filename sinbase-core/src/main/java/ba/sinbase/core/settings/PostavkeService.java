package ba.sinbase.core.settings;

import ba.sinbase.core.domain.FiksnaNaknada;
import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.port.FiksneNaknadeRepository;
import ba.sinbase.core.port.PostavkeRepository;

import java.util.List;
import java.util.Objects;

public final class PostavkeService {
    private final PostavkeRepository postavkeRepository;
    private final FiksneNaknadeRepository naknadeRepository;

    public PostavkeService(
            PostavkeRepository postavkeRepository,
            FiksneNaknadeRepository naknadeRepository) {
        this.postavkeRepository = Objects.requireNonNull(postavkeRepository);
        this.naknadeRepository = Objects.requireNonNull(naknadeRepository);
    }

    public Postavke ucitajPostavke() {
        return postavkeRepository.ucitaj();
    }

    public void sacuvajPostavke(Postavke postavke) {
        if (postavke == null) {
            throw new PoslovnaGreska("postavke.podaci_obavezni");
        }
        postavkeRepository.sacuvaj(postavke);
    }

    public List<FiksnaNaknada> ucitajFiksneNaknade() {
        return naknadeRepository.pronadjiSve();
    }

    public void azurirajIznosNaknade(String kod, Novac iznos) {
        if (kod == null || kod.isBlank()) {
            throw new PoslovnaGreska("postavke.naknada.kod_obavezan");
        }
        if (iznos == null || iznos.fening() < 0 || iznos.fening() > 9_999_999_999L) {
            throw new PoslovnaGreska("postavke.naknada.iznos_neispravan");
        }
        naknadeRepository.azurirajIznos(kod, iznos);
    }

    public void vratiIznosNaknadeNaZadano(String kod) {
        if (kod == null || kod.isBlank()) {
            throw new PoslovnaGreska("postavke.naknada.kod_obavezan");
        }
        naknadeRepository.vratiIznosNaZadano(kod);
    }

    public void vratiSveNaknadeNaZadano() {
        naknadeRepository.vratiSveNaZadano();
    }
}
