package ba.sinbase.app.viewmodel;

import ba.sinbase.app.viewmodel.ObavjestenjaViewModel.StavkaObavjestenja;
import ba.sinbase.app.viewmodel.ObavjestenjaViewModel.Status;
import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.OsiguravajucaKuca;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.core.domain.VrstaVozilaStranke;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class EvidencijaViewModelTest {
    private static final LocalDate DANAS = LocalDate.of(2026, 12, 16);

    @Test
    @DisplayName("pretraga ne zavisi od dijakritika u broju polise, imenu ili prezimenu")
    void pretrazujeSaBosanskimDijakriticima() {
        Stranka stranka = stranka("POLISA-ČĆŠĐŽ", "Đžemila", "Čengić");

        assertThat(EvidencijaViewModel.filtriraj(List.of(stranka), "polisa-ccsdz"))
                .containsExactly(stranka);
        assertThat(EvidencijaViewModel.filtriraj(List.of(stranka), "d zemila"))
                .isEmpty();
        assertThat(EvidencijaViewModel.filtriraj(List.of(stranka), "dzemila"))
                .containsExactly(stranka);
        assertThat(EvidencijaViewModel.filtriraj(List.of(stranka), "cengic"))
                .containsExactly(stranka);
    }

    @Test
    @DisplayName("statusi redova prate rezultate servisa obavještenja")
    void mapiraStatusUpozorenjaPoBrojuPolise() {
        Stranka istekla = stranka("POLISA-ISTEKLA", "Ime", "Prezime", DANAS.minusDays(1));
        Stranka danas = stranka("POLISA-DANAS", "Ime", "Prezime", DANAS);
        Stranka uskoro = stranka("POLISA-USKORO", "Ime", "Prezime", DANAS.plusDays(5));
        List<StavkaObavjestenja> upozorenja = ObavjestenjaViewModel.sastaviStavke(
                List.of(danas, uskoro),
                List.of(istekla, danas, uskoro),
                DANAS);

        Map<String, Status> statusi = EvidencijaViewModel.statusiPoPolisi(upozorenja);

        assertThat(statusi)
                .containsEntry(istekla.brojPolise(), Status.ISTEKLA)
                .containsEntry(danas.brojPolise(), Status.DANAS)
                .containsEntry(uskoro.brojPolise(), Status.USKORO);
    }

    private static Stranka stranka(String brojPolise, String ime, String prezime) {
        return stranka(brojPolise, ime, prezime, DANAS.plusDays(30));
    }

    private static Stranka stranka(
            String brojPolise, String ime, String prezime, LocalDate krajRegistracije) {
        return new Stranka(
                brojPolise,
                ime,
                prezime,
                null,
                OsiguravajucaKuca.EUROS,
                VrstaVozilaStranke.PUTNICKO,
                "Vozilo",
                krajRegistracije.minusYears(1),
                krajRegistracije,
                new Novac(12345),
                null);
    }
}
