package ba.sinbase.core.port;

import ba.sinbase.core.domain.FiksnaNaknada;
import ba.sinbase.core.domain.Novac;

import java.util.List;

public interface FiksneNaknadeRepository {
    List<FiksnaNaknada> pronadjiSve();

    void azurirajIznos(String kod, Novac iznos);

    void vratiIznosNaZadano(String kod);

    void vratiSveNaZadano();
}
