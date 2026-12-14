package ba.sinbase.core.forms;

import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.port.GeneratorPdfObrasca;

import java.util.Objects;

public final class ObrasciService {
    private final GeneratorPdfObrasca generator;

    public ObrasciService(GeneratorPdfObrasca generator) {
        this.generator = Objects.requireNonNull(generator);
    }

    public byte[] generisi(PodaciObrasca podaci) {
        if (podaci == null) {
            throw new PoslovnaGreska("obrasci.unos.obavezan");
        }
        validiraj(podaci);
        return generator.generisi(podaci);
    }

    private void validiraj(PodaciObrasca podaci) {
        if (podaci instanceof PodaciIzjaveGubitakPolice izjava) {
            obavezno(izjava.imePrezime(), izjava.jmbg(), izjava.adresa(), izjava.brojPolice(),
                    izjava.osiguravajuceDrustvo(), izjava.vrstaITipVozila(), izjava.brojSasije(),
                    izjava.registarskiBroj(), izjava.brojLicneKarte());
            datumiPolise(izjava.polisaOd(), izjava.polisaDo());
        } else if (podaci instanceof PodaciZahtjevaBonusMalus zahtjev) {
            obavezno(zahtjev.imePrezime(), zahtjev.adresa(), zahtjev.idJmb(), zahtjev.telefon(),
                    zahtjev.brojPolice(), zahtjev.vrstaVozila(), zahtjev.marka(), zahtjev.tipVozila(),
                    zahtjev.brojSasije(), zahtjev.registarskeOznake(),
                    zahtjev.osiguravajuceDrustvo(), zahtjev.mjesto());
            datumObavezan(zahtjev.datumPodnosenja());
        } else if (podaci instanceof PodaciZahtjevaPovratPremije zahtjev) {
            obavezno(zahtjev.ime(), zahtjev.prezime(), zahtjev.adresa(), zahtjev.telefon(),
                    zahtjev.mjesto(), zahtjev.brojPolice(), zahtjev.markaVozila(),
                    zahtjev.registarskeOznake(), zahtjev.brojRacuna(), zahtjev.banka(),
                    zahtjev.brojLicneKarte(), zahtjev.imeRadnika());
            datumObavezan(zahtjev.datumRodjenja());
            datumObavezan(zahtjev.datumPodnosenja());
            datumObavezan(zahtjev.datumOdjave());
            datumiPolise(zahtjev.polisaOd(), zahtjev.polisaDo());
            if (zahtjev.razlogOdjave() == null) {
                throw new PoslovnaGreska("obrasci.unos.obavezan");
            }
        } else {
            throw new PoslovnaGreska("obrasci.tip.nije_podrzan");
        }
    }

    private void datumiPolise(java.time.LocalDate od, java.time.LocalDate doDatuma) {
        datumObavezan(od);
        datumObavezan(doDatuma);
        if (doDatuma.isBefore(od)) {
            throw new PoslovnaGreska("obrasci.unos.neispravan_period_polise");
        }
    }

    private void datumObavezan(java.time.LocalDate datum) {
        if (datum == null) {
            throw new PoslovnaGreska("obrasci.unos.obavezan");
        }
    }

    private void obavezno(String... vrijednosti) {
        for (String vrijednost : vrijednosti) {
            if (vrijednost == null || vrijednost.isBlank()) {
                throw new PoslovnaGreska("obrasci.unos.obavezan");
            }
        }
    }
}
