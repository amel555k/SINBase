package ba.sinbase.core.port;

import ba.sinbase.core.domain.PromjenaEvidencije;
import ba.sinbase.core.domain.SortiranjeStranaka;
import ba.sinbase.core.domain.Stranka;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StrankaRepository {
    void sacuvajPromjene(List<PromjenaEvidencije> promjene);

    void dodaj(Stranka stranka);

    void azuriraj(String stariBrojPolise, Stranka stranka);

    Optional<Stranka> pronadji(String brojPolise);

    List<Stranka> pronadjiSve(SortiranjeStranaka sortiranje);

    List<Stranka> pronadjiSaIstekomRegistracije(LocalDate od, LocalDate doDatuma);

    List<Stranka> pretrazi(String izraz, SortiranjeStranaka sortiranje);

    boolean obrisi(String brojPolise);
}
