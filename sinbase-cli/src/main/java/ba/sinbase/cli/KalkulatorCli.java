package ba.sinbase.cli;

import ba.sinbase.core.calc.KalkulatorRegistracije;
import ba.sinbase.core.calc.PutarinaStrategija;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.RezultatKalkulacije;
import ba.sinbase.core.domain.Stavka;
import ba.sinbase.core.domain.UlazKalkulatora;
import ba.sinbase.core.domain.VrstaVozila;
import ba.sinbase.core.domain.Pogon;
import ba.sinbase.persistence.DatabaseGreska;
import ba.sinbase.persistence.SinBaseDatabase;
import ba.sinbase.persistence.SqliteTarifeRepository;

import java.nio.file.Path;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;

public final class KalkulatorCli {
    private KalkulatorCli() {
    }

    public static void main(String[] args) {
        try {
            izvrsi(args);
        } catch (PoslovnaGreska | DatabaseGreska exception) {
            System.err.println("Greška: " + exception.getMessage());
            System.exit(2);
        } catch (IllegalArgumentException exception) {
            System.err.println("Neispravan unos: " + exception.getMessage());
            System.err.println(uputstvo());
            System.exit(2);
        }
    }

    static void izvrsi(String[] args) {
        Map<String, String> opcije = procitajOpcije(args);
        Path putanjaBaze = Path.of(opcije.getOrDefault(
                "baza", SinBaseDatabase.podrazumijevana().putanja().toString()));
        SinBaseDatabase baza = new SinBaseDatabase(putanjaBaze);
        baza.migriraj();

        boolean prvaRegistracija = opcije.containsKey("prva-registracija");
        UlazKalkulatora ulaz = new UlazKalkulatora(
                VrstaVozila.valueOf(obavezno(opcije, "vrsta").toUpperCase()),
                Pogon.valueOf(obavezno(opcije, "pogon").toUpperCase()),
                cijeliBroj(opcije, "godina"),
                cijeliBroj(opcije, "zapremina"),
                opcionalniBroj(opcije, "kw"),
                opcionalniBroj(opcije, "masa"),
                opcionalniBroj(opcije, "nosivost"),
                opcionalniBroj(opcije, "osovine"),
                opcionalniBroj(opcije, "mjesta"),
                cijeliBroj(opcije, "razred"),
                opcije.containsKey("oldtajmer"),
                ba.sinbase.core.domain.PutarinaObracun.valueOf(
                        obavezno(opcije, "putarina").toUpperCase()),
                prvaRegistracija || opcije.containsKey("potvrda-vlasnistva"),
                prvaRegistracija || opcije.containsKey("saobracajna"),
                prvaRegistracija || opcije.containsKey("tablice"));
        KalkulatorRegistracije kalkulator = new KalkulatorRegistracije(
                new SqliteTarifeRepository(baza),
                Clock.systemDefaultZone(),
                new PutarinaStrategija(ulaz.putarinaObracun()));
        RezultatKalkulacije rezultat = kalkulator.izracunaj(ulaz);
        for (Stavka stavka : rezultat.stavke()) {
            System.out.printf("%-32s %s  [%s]%n", stavka.naziv(), stavka.iznos().formatiraj(), stavka.izvor());
        }
        System.out.println("-----------------------------------------------");
        System.out.println("UKUPNO                           " + rezultat.ukupno().formatiraj());
    }

    private static Map<String, String> procitajOpcije(String[] args) {
        Map<String, String> opcije = new HashMap<>();
        for (String arg : args) {
            if (!arg.startsWith("--")) {
                throw new IllegalArgumentException("Opcije moraju počinjati sa --.");
            }
            int separator = arg.indexOf('=');
            String kljuc = separator < 0 ? arg.substring(2) : arg.substring(2, separator);
            String vrijednost = separator < 0 ? "true" : arg.substring(separator + 1);
            if (kljuc.isBlank() || vrijednost.isBlank() || opcije.putIfAbsent(kljuc, vrijednost) != null) {
                throw new IllegalArgumentException("Prazna ili ponovljena opcija: " + kljuc);
            }
        }
        for (String kljuc : opcije.keySet()) {
            if (!java.util.Set.of("vrsta", "pogon", "godina", "zapremina", "kw", "masa", "nosivost",
                    "osovine", "mjesta", "razred", "putarina", "baza", "oldtajmer", "prva-registracija",
                    "potvrda-vlasnistva", "saobracajna", "tablice").contains(kljuc)) {
                throw new IllegalArgumentException("Nepoznata opcija: --" + kljuc);
            }
        }
        return opcije;
    }

    private static String obavezno(Map<String, String> opcije, String kljuc) {
        String vrijednost = opcije.get(kljuc);
        if (vrijednost == null || vrijednost.equals("true")) {
            throw new IllegalArgumentException("Nedostaje --" + kljuc + ".");
        }
        return vrijednost;
    }

    private static int cijeliBroj(Map<String, String> opcije, String kljuc) {
        return Integer.parseInt(obavezno(opcije, kljuc));
    }

    private static Integer opcionalniBroj(Map<String, String> opcije, String kljuc) {
        return opcije.containsKey(kljuc) ? cijeliBroj(opcije, kljuc) : null;
    }

    private static String uputstvo() {
        return """
                Upotreba:
                  --vrsta=PUTNICKO|TERETNO|AUTOBUS --pogon=DIZEL|BENZIN|ALTERNATIVNI|ELEKTROMOTOR
                  --godina=YYYY --zapremina=cm3 --razred=1..14
                  --putarina=UKUPNO|DIJELOVI_60_40 [--baza=putanja]
                  Za teretno: --masa=kg --nosivost=kg [--osovine=2|3|4]
                  Za autobus: --masa=kg --osovine=2|3|4 --mjesta=broj
                  Za putnicko: --kw=broj
                  Opciono: --prva-registracija, --potvrda-vlasnistva, --saobracajna,
                           --tablice, --oldtajmer
                """;
    }
}
