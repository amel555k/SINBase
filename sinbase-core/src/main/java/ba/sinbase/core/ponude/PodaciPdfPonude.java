package ba.sinbase.core.ponude;

import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.Stavka;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record PodaciPdfPonude(
        LocalDate datum,
        String naslov,
        List<String> podaciVozila,
        List<Stavka> stavke,
        Novac ukupno,
        List<String> ukljuceneOpcije,
        Optional<Novac> iznosPolise) {
    public PodaciPdfPonude {
        Objects.requireNonNull(datum);
        Objects.requireNonNull(naslov);
        podaciVozila = List.copyOf(podaciVozila);
        stavke = List.copyOf(stavke);
        Objects.requireNonNull(ukupno);
        ukljuceneOpcije = List.copyOf(ukljuceneOpcije);
        Objects.requireNonNull(iznosPolise);
    }
}
