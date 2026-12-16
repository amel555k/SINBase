package ba.sinbase.app.viewmodel;

import ba.sinbase.app.viewmodel.EvidencijaDijalogViewModel.Rezim;
import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.OsiguravajucaKuca;
import ba.sinbase.core.domain.SortiranjeStranaka;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.core.domain.VrstaVozilaStranke;
import ba.sinbase.core.evidencija.EvidencijaStranakaService;
import ba.sinbase.core.port.StrankaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class EvidencijaDijalogViewModelTest {
    @Test
    @DisplayName("pretvara KM u fening bez zaokruživanja s pomičnim zarezom")
    void parsiraCijenuUKonacniBrojFeninga() {
        assertThat(EvidencijaDijalogViewModel.parsirajCijenu("12,15"))
                .contains(new Novac(1215));
        assertThat(EvidencijaDijalogViewModel.parsirajCijenu("0,00"))
                .contains(new Novac(0));
        assertThat(EvidencijaDijalogViewModel.parsirajCijenu("99999999,99"))
                .contains(new Novac(9_999_999_999L));
    }

    @Test
    @DisplayName("odbija cijenu izvan podržanog formata ili maksimalnog iznosa")
    void odbijaNeispravnuCijenu() {
        assertThat(EvidencijaDijalogViewModel.parsirajCijenu("12.15")).isEmpty();
        assertThat(EvidencijaDijalogViewModel.parsirajCijenu("12,1")).isEmpty();
        assertThat(EvidencijaDijalogViewModel.parsirajCijenu("100000000,00")).isEmpty();
        assertThat(EvidencijaDijalogViewModel.parsirajCijenu("-1,00")).isEmpty();
    }

    @Test
    @DisplayName("prije potvrde označava obavezna i neispravna polja")
    void validiraObaveznaPoljaIPeriodDatuma() {
        EvidencijaDijalogViewModel viewModel = new EvidencijaDijalogViewModel(
                new EvidencijaStranakaService(new PrazanRepository()),
                null,
                Rezim.DODAVANJE,
                java.util.Set.of(),
                greska -> {
                    throw new AssertionError(greska);
                });
        viewModel.brojPoliseProperty().set("POLISA-1");
        viewModel.imeProperty().set("Test");
        viewModel.prezimeProperty().set("Demo");
        viewModel.osiguravajucaKucaProperty().set(OsiguravajucaKuca.EUROS);
        viewModel.vrstaVozilaProperty().set(VrstaVozilaStranke.PUTNICKO);
        viewModel.imeVozilaProperty().set("Vozilo");
        viewModel.pocetakRegistracijeProperty().set(LocalDate.of(2026, 12, 16));
        viewModel.krajRegistracijeProperty().set(LocalDate.of(2026, 12, 15));
        viewModel.cijenaProperty().set("12,15");

        viewModel.potvrdi();

        assertThat(viewModel.greske())
                .containsEntry("krajRegistracije", "evidencija.dialog.greska.period");
        viewModel.close();
    }

    private static final class PrazanRepository implements StrankaRepository {
        @Override
        public void dodaj(Stranka stranka) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void azuriraj(String stariBrojPolise, Stranka stranka) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Stranka> pronadji(String brojPolise) {
            return Optional.empty();
        }

        @Override
        public List<Stranka> pronadjiSve(SortiranjeStranaka sortiranje) {
            return new ArrayList<>();
        }

        @Override
        public List<Stranka> pretrazi(String izraz, SortiranjeStranaka sortiranje) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean obrisi(String brojPolise) {
            throw new UnsupportedOperationException();
        }
    }
}
