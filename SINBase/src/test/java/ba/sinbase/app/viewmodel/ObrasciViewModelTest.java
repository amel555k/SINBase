package ba.sinbase.app.viewmodel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ObrasciViewModelTest {
    @TempDir
    Path direktorij;

    @Test
    void predlazeNazivObrascaSDatumomIZadrzavaPdfEkstenziju() {
        assertThat(ObrasciViewModel.predlozeniNazivPdfa("potvrda-bonusa-i-malusa", LocalDate.of(2026, 12, 17)))
                .isEqualTo("potvrda-bonusa-i-malusa-2026-12-17.pdf");
        assertThat(ObrasciViewModel.putanjaPdfa(Path.of("kopija"))).isEqualTo(Path.of("kopija.pdf"));
        assertThat(ObrasciViewModel.putanjaPdfa(Path.of("kopija.PDF"))).isEqualTo(Path.of("kopija.PDF"));
    }

    @Test
    void postojeceOdredisteMijenjaSamoUzPotvrdu() throws Exception {
        Path odrediste = direktorij.resolve("obrazac.pdf");
        byte[] prethodni = {1, 2, 3};
        byte[] novi = {4, 5, 6};
        ObrasciViewModel.upisiPdf(odrediste, prethodni, false);

        assertThatThrownBy(() -> ObrasciViewModel.upisiPdf(odrediste, novi, false))
                .isInstanceOf(FileAlreadyExistsException.class);
        assertThat(Files.readAllBytes(odrediste)).isEqualTo(prethodni);

        ObrasciViewModel.upisiPdf(odrediste, novi, true);
        assertThat(Files.readAllBytes(odrediste)).isEqualTo(novi);
    }

    @Test
    void parsiraDatumUFormatuObrasca() {
        assertThat(ObrasciViewModel.parsirajDatum(" 29. 02. 2028. ")).isEqualTo(LocalDate.of(2028, 2, 29));
        assertThat(ObrasciViewModel.parsirajDatum("")).isNull();
    }

    @Test
    void odbijaNepostojeciDatumIPogresanFormat() {
        assertThatThrownBy(() -> ObrasciViewModel.parsirajDatum("29.02.2027."))
                .isInstanceOf(DateTimeParseException.class);
        assertThatThrownBy(() -> ObrasciViewModel.parsirajDatum("2028-02-29"))
                .isInstanceOf(DateTimeParseException.class);
    }

    @Test
    void provjeraFormataJmbgDozvoljavaSamoCifreIPrazanUnosPrepustaServisu() {
        assertThat(ObrasciViewModel.jmbgImaIspravanFormat("0000000000000")).isTrue();
        assertThat(ObrasciViewModel.jmbgImaIspravanFormat("")).isTrue();
        assertThat(ObrasciViewModel.jmbgImaIspravanFormat("DEMO-JMBG")).isFalse();
    }
}
