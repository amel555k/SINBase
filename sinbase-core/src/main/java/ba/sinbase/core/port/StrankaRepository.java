package ba.sinbase.core.port;

import ba.sinbase.core.domain.SortiranjeStranaka;
import ba.sinbase.core.domain.Stranka;

import java.util.List;
import java.util.Optional;

public interface StrankaRepository {
    void dodaj(Stranka stranka);

    void azuriraj(String stariBrojPolise, Stranka stranka);

    Optional<Stranka> pronadji(String brojPolise);

    List<Stranka> pronadjiSve(SortiranjeStranaka sortiranje);

    List<Stranka> pretrazi(String izraz, SortiranjeStranaka sortiranje);

    boolean obrisi(String brojPolise);
}
