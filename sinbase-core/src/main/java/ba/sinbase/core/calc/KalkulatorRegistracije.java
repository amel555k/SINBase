package ba.sinbase.core.calc;

import ba.sinbase.core.domain.FiksnaNaknada;
import ba.sinbase.core.domain.GrupaVozila;
import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.Pogon;
import ba.sinbase.core.domain.PutarinaTarifa;
import ba.sinbase.core.domain.RezultatKalkulacije;
import ba.sinbase.core.domain.Stavka;
import ba.sinbase.core.domain.UlazKalkulatora;
import ba.sinbase.core.domain.UlazPromjeneVlasnistva;
import ba.sinbase.core.domain.VrstaVozila;
import ba.sinbase.core.port.TarifeRepository;

import java.time.Clock;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class KalkulatorRegistracije {
    private final TarifeRepository tarife;
    private final Clock clock;
    private final PutarinaStrategija putarinaStrategija;

    public KalkulatorRegistracije(
            TarifeRepository tarife, Clock clock, PutarinaStrategija putarinaStrategija) {
        this.tarife = Objects.requireNonNull(tarife);
        this.clock = Objects.requireNonNull(clock);
        this.putarinaStrategija = Objects.requireNonNull(putarinaStrategija);
    }

    public RezultatKalkulacije izracunaj(UlazKalkulatora ulaz) {
        if (ulaz == null) {
            throw new PoslovnaGreska("kalkulator.unos.obavezan");
        }
        validiraj(ulaz);

        int starost = Year.now(clock).getValue() - ulaz.godinaProizvodnje();
        int kategorija = kategorijaPutarine(ulaz);
        Integer osovine = ulaz.vrsta() == VrstaVozila.TERETNO && kategorija == 3
                || ulaz.vrsta() == VrstaVozila.AUTOBUS ? ulaz.brojOsovina() : null;
        int mjeraPutarine = ulaz.vrsta() == VrstaVozila.PUTNICKO
                ? ulaz.zapreminaCm3() : ulaz.najvecaDozvoljenaMasaKg();

        PutarinaTarifa putarina = tarife.pronadjiPutarinu(
                        kategorija, ulaz.pogon().putarinaGrupa(), osovine, mjeraPutarine)
                .orElseThrow(() -> new PoslovnaGreska("kalkulator.tarifa.putarina_nedostupna"));
        List<Stavka> stavke = new ArrayList<>(putarinaStrategija.primijeni(putarina));

        int gorivo = ulaz.pogon().zastitaGorivo() == null
                ? -1 : ulaz.pogon().zastitaGorivo();
        if (gorivo < 0) {
            throw new PoslovnaGreska("kalkulator.tarifa.zastita_nedostupna");
        }
        int starostZaTarifu = Math.max(0, starost);
        // TODO(SRS-Q3): Potvrditi da li se za vozilo starije od 30 godina bira oldtajmer red ili red "iznad 30".
        Novac zastita = tarife.pronadjiZastituOkoline(
                        GrupaVozila.iz(ulaz.vrsta()).zastitaKod(),
                        ulaz.zapreminaCm3(),
                        starostZaTarifu,
                        ulaz.oldtajmer(),
                        gorivo)
                .orElseThrow(() -> new PoslovnaGreska("kalkulator.tarifa.zastita_nedostupna"));
        stavke.add(new Stavka("zastita_okoline", "Zaštita okoline", zastita, "Tabela zaštite okoline"));

        dodajFiksneNaknade(stavke, ulaz);
        dodajPremiju(stavke, ulaz);
        if (ulaz.vrsta() == VrstaVozila.PUTNICKO) {
            Novac porez = tarife.pronadjiPorez(ulaz.zapreminaCm3(), starost)
                    .orElseThrow(() -> new PoslovnaGreska("kalkulator.tarifa.porez_nedostupan"));
            stavke.add(new Stavka("porez", "Porez na motorna vozila", porez, "Tabela 21"));
        }

        Novac ukupno = stavke.stream().map(Stavka::iznos).reduce(new Novac(0), Novac::plus);
        return new RezultatKalkulacije(stavke, ukupno);
    }

    public RezultatKalkulacije izracunaj(UlazPromjeneVlasnistva ulaz) {
        if (ulaz == null) {
            throw new PoslovnaGreska("kalkulator.unos.obavezan");
        }
        if (ulaz.iznosPolise() == null || ulaz.iznosPolise().fening() < 0) {
            throw new PoslovnaGreska("kalkulator.unos.neispravan");
        }

        List<FiksnaNaknada> zajednickeNaknade = tarife.pronadjiZajednickeFiksneNaknade();
        List<Stavka> stavke = new ArrayList<>();
        dodajFiksnuNaknadu(stavke, zajednickeNaknade, "taksa");
        dodajFiksnuNaknadu(stavke, zajednickeNaknade, "saobracajna_iskaznica");
        if (ulaz.potvrdaOVlasnistvu()) {
            dodajFiksnuNaknadu(stavke, zajednickeNaknade, "potvrda_o_vlasnistvu");
        }
        if (ulaz.registarskeTablice()) {
            dodajFiksnuNaknadu(stavke, zajednickeNaknade, "registarske_tablice");
        }
        dodajFiksnuNaknadu(stavke, zajednickeNaknade, "bankovna_provizija");
        stavke.add(new Stavka("polisa", "Polisa", ulaz.iznosPolise(), "Ručni unos"));

        Novac ukupno = stavke.stream().map(Stavka::iznos).reduce(new Novac(0), Novac::plus);
        return new RezultatKalkulacije(stavke, ukupno);
    }

    private void dodajFiksnuNaknadu(
            List<Stavka> stavke, List<FiksnaNaknada> naknade, String kod) {
        FiksnaNaknada naknada = naknade.stream()
                .filter(item -> item.kod().equals(kod))
                .findFirst()
                .orElseThrow(() -> new PoslovnaGreska("kalkulator.tarifa.fiksna_naknada_nedostupna"));
        stavke.add(new Stavka(naknada.kod(), naknada.naziv(), naknada.iznos(), "Fiksne naknade"));
    }

    private void dodajFiksneNaknade(List<Stavka> stavke, UlazKalkulatora ulaz) {
        Integer vrstaKod = switch (ulaz.vrsta()) {
            case PUTNICKO -> 0;
            case TERETNO -> 1;
            case AUTOBUS -> null;
        };
        for (FiksnaNaknada naknada : tarife.pronadjiFiksneNaknade(vrstaKod, ulaz.pogon().fiksniKod())) {
            if (naknada.kod().equals("potvrda_o_vlasnistvu") && !ulaz.potvrdaOVlasnistvu()
                    || naknada.kod().equals("saobracajna_iskaznica") && !ulaz.saobracajnaIskaznica()
                    || naknada.kod().equals("registarske_tablice") && !ulaz.registarskeTablice()) {
                continue;
            }
            stavke.add(new Stavka(naknada.kod(), naknada.naziv(), naknada.iznos(), "Fiksne naknade"));
        }
    }

    private void dodajPremiju(List<Stavka> stavke, UlazKalkulatora ulaz) {
        int grupa = GrupaVozila.iz(ulaz.vrsta()).aoKod();
        int razred = ulaz.bonusMalusRazred();
        if (ulaz.vrsta() == VrstaVozila.AUTOBUS) {
            Novac fiksna = tarife.pronadjiPremijuAutobusa(1, razred)
                    .orElseThrow(() -> new PoslovnaGreska("kalkulator.tarifa.polisa_nedostupna"));
            Novac poMjestu = tarife.pronadjiPremijuAutobusa(2, razred)
                    .orElseThrow(() -> new PoslovnaGreska("kalkulator.tarifa.polisa_nedostupna"));
            stavke.add(new Stavka("polisa_fiksna", "Polisa AO, fiksni dio", fiksna, "Tabela 20"));
            stavke.add(new Stavka("polisa_po_mjestu", "Polisa AO po registrovanom mjestu",
                    poMjestu.puta(ulaz.brojRegistrovanihMjesta()), "Tabela 20"));
            return;
        }
        int vrijednost = ulaz.vrsta() == VrstaVozila.PUTNICKO
                ? ulaz.snagaKw() : ulaz.nosivostKg();
        Novac premija = tarife.pronadjiPremijuAo(grupa, vrijednost, razred)
                .orElseThrow(() -> new PoslovnaGreska("kalkulator.tarifa.polisa_nedostupna"));
        stavke.add(new Stavka("polisa", "Polisa AO", premija,
                ulaz.vrsta() == VrstaVozila.PUTNICKO ? "Tabela 16" : "Tabela 19"));
    }

    private int kategorijaPutarine(UlazKalkulatora ulaz) {
        return switch (ulaz.vrsta()) {
            case PUTNICKO -> 0;
            case AUTOBUS -> 4;
            case TERETNO -> {
                if (ulaz.najvecaDozvoljenaMasaKg() <= 3500) {
                    yield 1;
                }
                if (ulaz.najvecaDozvoljenaMasaKg() <= 12000) {
                    yield 2;
                }
                yield 3;
            }
        };
    }

    private void validiraj(UlazKalkulatora ulaz) {
        if (ulaz.vrsta() == null || ulaz.pogon() == null || ulaz.putarinaObracun() == null) {
            throw new PoslovnaGreska("kalkulator.unos.obavezan");
        }
        int godina = Year.now(clock).getValue();
        if (ulaz.godinaProizvodnje() < 1930 || ulaz.godinaProizvodnje() > godina
                || ulaz.zapreminaCm3() <= 0
                || ulaz.bonusMalusRazred() < 1 || ulaz.bonusMalusRazred() > 14
                || ulaz.oldtajmer() && godina - ulaz.godinaProizvodnje() <= 30) {
            throw new PoslovnaGreska("kalkulator.unos.neispravan");
        }
        if (ulaz.vrsta() == VrstaVozila.PUTNICKO && (ulaz.snagaKw() == null || ulaz.snagaKw() <= 0)
                || ulaz.vrsta() == VrstaVozila.TERETNO
                && (ulaz.najvecaDozvoljenaMasaKg() == null || ulaz.najvecaDozvoljenaMasaKg() <= 0
                || ulaz.nosivostKg() == null || ulaz.nosivostKg() <= 0)
                || ulaz.vrsta() == VrstaVozila.AUTOBUS
                && (ulaz.najvecaDozvoljenaMasaKg() == null || ulaz.najvecaDozvoljenaMasaKg() <= 0
                || ulaz.brojRegistrovanihMjesta() == null || ulaz.brojRegistrovanihMjesta() <= 0)) {
            throw new PoslovnaGreska("kalkulator.unos.neispravan");
        }
        if ((ulaz.vrsta() == VrstaVozila.TERETNO
                && ulaz.najvecaDozvoljenaMasaKg() > 12000
                || ulaz.vrsta() == VrstaVozila.AUTOBUS)
                && (ulaz.brojOsovina() == null || ulaz.brojOsovina() < 2 || ulaz.brojOsovina() > 4)) {
            throw new PoslovnaGreska("kalkulator.unos.neispravan");
        }
    }
}
