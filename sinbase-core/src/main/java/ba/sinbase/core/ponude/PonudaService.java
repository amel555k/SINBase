package ba.sinbase.core.ponude;

import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.Pogon;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.RezultatKalkulacije;
import ba.sinbase.core.domain.Stavka;
import ba.sinbase.core.domain.UlazKalkulatora;
import ba.sinbase.core.domain.UlazPromjeneVlasnistva;
import ba.sinbase.core.domain.VrstaVozila;
import ba.sinbase.core.port.GeneratorPdfPonude;

import java.text.MessageFormat;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.ResourceBundle;

public final class PonudaService {
    private static final ResourceBundle PORUKE = ResourceBundle.getBundle(
            "ba.sinbase.core.ponude.messages_bs", Locale.ROOT, PonudaService.class.getModule());

    private final GeneratorPdfPonude generator;
    private final Clock clock;

    public PonudaService(GeneratorPdfPonude generator, Clock clock) {
        this.generator = Objects.requireNonNull(generator);
        this.clock = Objects.requireNonNull(clock);
    }

    public byte[] generisi(ZahtjevPonude zahtjev) {
        if (zahtjev == null || zahtjev.rezultat() == null) {
            throw new PoslovnaGreska("ponuda.unos.obavezan");
        }

        RezultatKalkulacije rezultat = zahtjev.rezultat();
        validirajRezultat(rezultat);

        PodaciPdfPonude podaci;
        if (zahtjev instanceof ZahtjevPonudeRegistracija registracija) {
            podaci = podaciRegistracije(registracija, rezultat);
        } else if (zahtjev instanceof ZahtjevPonudePromjenaVlasnistva promjena) {
            podaci = podaciPromjeneVlasnistva(promjena, rezultat);
        } else {
            throw new PoslovnaGreska("ponuda.unos.obavezan");
        }

        byte[] pdf = generator.generisi(podaci);
        if (pdf == null || pdf.length == 0) {
            throw new IllegalStateException("PDF generator nije vratio sadržaj.");
        }
        return pdf.clone();
    }

    private PodaciPdfPonude podaciRegistracije(
            ZahtjevPonudeRegistracija zahtjev, RezultatKalkulacije rezultat) {
        UlazKalkulatora ulaz = zahtjev.ulaz();
        if (ulaz == null || ulaz.vrsta() == null || ulaz.pogon() == null) {
            throw new PoslovnaGreska("ponuda.unos.obavezan");
        }

        List<String> vozilo = new ArrayList<>();
        vozilo.add(poruka("ponuda.vozilo.vrsta", naziv(ulaz.vrsta())));
        vozilo.add(poruka("ponuda.vozilo.pogon", naziv(ulaz.pogon())));
        vozilo.add(poruka("ponuda.vozilo.godina", Integer.toString(ulaz.godinaProizvodnje())));
        vozilo.add(poruka("ponuda.vozilo.zapremina", Integer.toString(ulaz.zapreminaCm3())));
        dodajAkoPostoji(vozilo, "ponuda.vozilo.snaga", ulaz.snagaKw());
        dodajAkoPostoji(vozilo, "ponuda.vozilo.masa", ulaz.najvecaDozvoljenaMasaKg());
        dodajAkoPostoji(vozilo, "ponuda.vozilo.nosivost", ulaz.nosivostKg());
        dodajAkoPostoji(vozilo, "ponuda.vozilo.osovine", ulaz.brojOsovina());
        dodajAkoPostoji(vozilo, "ponuda.vozilo.mjesta", ulaz.brojRegistrovanihMjesta());

        return new PodaciPdfPonude(
                LocalDate.now(clock),
                PORUKE.getString("ponuda.naslov.registracija"),
                vozilo,
                rezultat.stavke(),
                rezultat.ukupno(),
                List.of(),
                Optional.empty());
    }

    private PodaciPdfPonude podaciPromjeneVlasnistva(
            ZahtjevPonudePromjenaVlasnistva zahtjev, RezultatKalkulacije rezultat) {
        UlazPromjeneVlasnistva ulaz = zahtjev.ulaz();
        if (ulaz == null || zahtjev.opisVozila() == null || zahtjev.opisVozila().isBlank()
                || ulaz.iznosPolise() == null || ulaz.iznosPolise().fening() < 0) {
            throw new PoslovnaGreska("ponuda.unos.obavezan");
        }

        List<String> opcije = new ArrayList<>();
        if (ulaz.potvrdaOVlasnistvu()) {
            opcije.add(PORUKE.getString("ponuda.opcija.potvrda"));
        }
        if (ulaz.registarskeTablice()) {
            opcije.add(PORUKE.getString("ponuda.opcija.tablice"));
        }

        return new PodaciPdfPonude(
                LocalDate.now(clock),
                PORUKE.getString("ponuda.naslov.promjena"),
                List.of(poruka("ponuda.vozilo.opis", zahtjev.opisVozila().trim())),
                rezultat.stavke(),
                rezultat.ukupno(),
                opcije,
                Optional.of(ulaz.iznosPolise()));
    }

    private void validirajRezultat(RezultatKalkulacije rezultat) {
        long zbir = 0;
        try {
            for (Stavka stavka : rezultat.stavke()) {
                if (stavka == null || stavka.iznos().fening() < 0) {
                    throw new PoslovnaGreska("ponuda.rezultat.neispravan");
                }
                zbir = Math.addExact(zbir, stavka.iznos().fening());
            }
        } catch (ArithmeticException exception) {
            throw new PoslovnaGreska("ponuda.rezultat.neispravan", exception);
        }
        if (rezultat.ukupno().fening() < 0 || zbir != rezultat.ukupno().fening()) {
            throw new PoslovnaGreska("ponuda.rezultat.neispravan");
        }
    }

    private void dodajAkoPostoji(List<String> podaci, String kljuc, Integer vrijednost) {
        if (vrijednost != null) {
            podaci.add(poruka(kljuc, Integer.toString(vrijednost)));
        }
    }

    private String naziv(VrstaVozila vrsta) {
        return PORUKE.getString("ponuda.vrsta." + vrsta.name());
    }

    private String naziv(Pogon pogon) {
        return PORUKE.getString("ponuda.pogon." + pogon.name());
    }

    private String poruka(String kljuc, Object... argumenti) {
        return MessageFormat.format(PORUKE.getString(kljuc), argumenti);
    }
}
