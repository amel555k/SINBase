package ba.sinbase.core.port;

import ba.sinbase.core.domain.FiksnaNaknada;
import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.PutarinaTarifa;

import java.util.List;
import java.util.Optional;

public interface TarifeRepository {
    Optional<PutarinaTarifa> pronadjiPutarinu(
            int kategorija, int pogonGrupa, Integer brojOsovina, int mjera);

    Optional<Novac> pronadjiZastituOkoline(
            int grupaVozila, int zapreminaCm3, int starostGodina, boolean oldtajmer, int gorivo);

    Optional<Novac> pronadjiPremijuAo(int grupa, int vrijednost, int razred);

    Optional<Novac> pronadjiPremijuAutobusa(int podskupina, int razred);

    Optional<Novac> pronadjiPorez(int zapreminaCm3, int starostGodina);

    List<FiksnaNaknada> pronadjiFiksneNaknade(Integer vrstaVozila, int pogon);

    List<FiksnaNaknada> pronadjiZajednickeFiksneNaknade();
}
