package ba.sinbase.core.forms;

import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.port.GeneratorPdfObrasca;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ObrasciServiceTest {
    @Test
    void validiraUnosBezPozivaGeneratoraPdfa() {
        ObrasciService service = new ObrasciService(podaci -> {
            throw new AssertionError("Provjera unosa ne smije generisati PDF.");
        });

        service.validiraj(izjava());
        assertThatThrownBy(() -> service.validiraj(null))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("obrasci.unos.obavezan");
    }

    @Test
    void proslijediValidnuIzjavuGeneratoru() {
        byte[] ocekivaniPdf = {1, 2, 3};
        ObrasciService service = new ObrasciService(podaci -> {
            assertThat(podaci.tip()).isEqualTo(TipObrasca.IZJAVA_GUBITAK_POLICE);
            return ocekivaniPdf;
        });

        byte[] rezultat = service.generisi(izjava());

        assertThat(rezultat).isEqualTo(ocekivaniPdf);
    }

    @Test
    void odbijaNepotpunZahtjevPrijeGenerisanjaPdfa() {
        GeneratorPdfObrasca generator = podaci -> {
            throw new AssertionError("PDF se ne smije generisati za neispravan unos.");
        };
        ObrasciService service = new ObrasciService(generator);
        PodaciZahtjevaBonusMalus nepotpun = new PodaciZahtjevaBonusMalus(
                "", "Adresa", "ID", "Telefon", "Polisa", "Putnicko", "Marka", "Tip",
                "Sasija", "Tablice", "EUROS", "Travnik", LocalDate.of(2026, 12, 9));

        assertThatThrownBy(() -> service.generisi(nepotpun))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("obrasci.unos.obavezan");
    }

    @Test
    void odbijaPeriodPoliseKojiZavrsavaPrijePocetka() {
        ObrasciService service = new ObrasciService(podaci -> new byte[0]);
        PodaciIzjaveGubitakPolice neispravanPeriod = new PodaciIzjaveGubitakPolice(
                "Demo Osoba", "DEMO-ID", "Demo adresa", "DEMO-POLISA",
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 9),
                "EUROS", "Putnicko demo vozilo", "DEMO-SASIJA", "DEMO-TABLA", "DEMO-LK");

        assertThatThrownBy(() -> service.generisi(neispravanPeriod))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("obrasci.unos.neispravan_period_polise");
    }

    @Test
    void nedostajuciZahtjevDajePoslovnuGresku() {
        ObrasciService service = new ObrasciService(podaci -> {
            throw new AssertionError("PDF se ne smije generisati bez podataka.");
        });

        assertThatThrownBy(() -> service.generisi(null))
                .isInstanceOf(PoslovnaGreska.class)
                .hasMessage("obrasci.unos.obavezan");
    }

    private PodaciIzjaveGubitakPolice izjava() {
        return new PodaciIzjaveGubitakPolice(
                "Demo Osoba", "DEMO-ID", "Demo adresa", "DEMO-POLISA",
                LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 1),
                "EUROS", "Putnicko demo vozilo", "DEMO-SASIJA", "DEMO-TABLA", "DEMO-LK");
    }
}
