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

import static org.assertj.core.api.Assertions.assertThat;

class ObavjestenjaViewModelTest {
    private static final LocalDate DANAS = LocalDate.of(2026, 12, 16);

    @Test
    @DisplayName("prikazuje istekle, današnje i buduće registracije s brojem dana")
    void sastavljaStavkePoStatusuIUdaljenosti() {
        Stranka istekla = stranka("POLISA-ISTEKLA", DANAS.minusDays(2));
        Stranka isticeDanas = stranka("POLISA-DANAS", DANAS);
        Stranka isticeZaPetDana = stranka("POLISA-PET", DANAS.plusDays(5));
        Stranka isticeNaPragu = stranka("POLISA-PRAG", DANAS.plusDays(20));
        Stranka izvanPraga = stranka("POLISA-IZVAN", DANAS.plusDays(21));

        List<StavkaObavjestenja> stavke = ObavjestenjaViewModel.sastaviStavke(
                List.of(isticeDanas, isticeZaPetDana, isticeNaPragu),
                List.of(istekla, isticeDanas, isticeZaPetDana, isticeNaPragu, izvanPraga),
                DANAS);

        assertThat(stavke)
                .extracting(StavkaObavjestenja::status)
                .containsExactly(Status.ISTEKLA, Status.DANAS, Status.USKORO, Status.USKORO);
        assertThat(stavke)
                .extracting(StavkaObavjestenja::danaDoIsteka)
                .containsExactly(-2L, 0L, 5L, 20L);
    }

    @Test
    @DisplayName("ne duplira zapise koji su vraćeni servisom obavještenja")
    void neDupliraUpozorenjaIzSveukupneEvidencije() {
        Stranka danas = stranka("POLISA-DANAS", DANAS);

        List<StavkaObavjestenja> stavke = ObavjestenjaViewModel.sastaviStavke(
                List.of(danas),
                List.of(danas),
                DANAS);

        assertThat(stavke).hasSize(1);
        assertThat(stavke.getFirst().status()).isEqualTo(Status.DANAS);
    }

    private static Stranka stranka(String brojPolise, LocalDate krajRegistracije) {
        return new Stranka(
                brojPolise,
                "Test",
                "Demo",
                null,
                OsiguravajucaKuca.EUROS,
                VrstaVozilaStranke.PUTNICKO,
                "Vozilo",
                krajRegistracije.minusYears(1),
                krajRegistracije,
                new Novac(100),
                null);
    }
}
