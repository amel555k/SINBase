package ba.sinbase.cli;

import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.forms.ObrasciService;
import ba.sinbase.core.forms.PodaciIzjaveGubitakPolice;
import ba.sinbase.core.forms.PodaciObrasca;
import ba.sinbase.core.forms.PodaciZahtjevaBonusMalus;
import ba.sinbase.core.forms.PodaciZahtjevaPovratPremije;
import ba.sinbase.core.forms.RazlogOdjave;
import ba.sinbase.forms.PdfBoxGeneratorPdfObrasca;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class ObrasciCli {
    private ObrasciCli() {
    }

    public static void main(String[] args) {
        try {
            izvrsi(args);
        } catch (IllegalArgumentException | PoslovnaGreska exception) {
            System.err.println("Greška: " + exception.getMessage());
            System.err.println(uputstvo());
            System.exit(2);
        } catch (IOException exception) {
            System.err.println("PDF nije moguće sačuvati: " + exception.getMessage());
            System.exit(2);
        }
    }

    static void izvrsi(String[] args) throws IOException {
        Map<String, String> opcije = procitajOpcije(args);
        PodaciObrasca podaci = podaci(obavezno(opcije, "obrazac").toUpperCase(), opcije);
        byte[] pdf = new ObrasciService(new PdfBoxGeneratorPdfObrasca()).generisi(podaci);
        Path izlaz = Path.of(obavezno(opcije, "izlaz"));
        Files.write(izlaz, pdf);
        System.out.println("PDF generisan: " + izlaz.toAbsolutePath());
        System.out.println("Potpis se dodaje ručno nakon štampe.");
    }

    private static PodaciObrasca podaci(String obrazac, Map<String, String> opcije) {
        return switch (obrazac) {
            case "GUBITAK" -> {
                dozvoljeneOpcije(opcije, Set.of("obrazac", "izlaz", "ime", "jmbg", "adresa",
                        "broj-polise", "polisa-od", "polisa-do", "osiguravatelj", "vozilo",
                        "sasija", "reg-broj", "lk"));
                yield new PodaciIzjaveGubitakPolice(
                        obavezno(opcije, "ime"), obavezno(opcije, "jmbg"), obavezno(opcije, "adresa"),
                        obavezno(opcije, "broj-polise"), datum(opcije, "polisa-od"),
                        datum(opcije, "polisa-do"), obavezno(opcije, "osiguravatelj"),
                        obavezno(opcije, "vozilo"), obavezno(opcije, "sasija"),
                        obavezno(opcije, "reg-broj"), obavezno(opcije, "lk"));
            }
            case "BONUS_MALUS" -> {
                dozvoljeneOpcije(opcije, Set.of("obrazac", "izlaz", "ime", "adresa", "id-jmb",
                        "telefon", "broj-polise", "vrsta", "marka", "tip", "sasija",
                        "reg-broj", "osiguravatelj", "mjesto", "datum"));
                yield new PodaciZahtjevaBonusMalus(
                        obavezno(opcije, "ime"), obavezno(opcije, "adresa"), obavezno(opcije, "id-jmb"),
                        obavezno(opcije, "telefon"), obavezno(opcije, "broj-polise"),
                        obavezno(opcije, "vrsta"), obavezno(opcije, "marka"), obavezno(opcije, "tip"),
                        obavezno(opcije, "sasija"), obavezno(opcije, "reg-broj"),
                        obavezno(opcije, "osiguravatelj"), obavezno(opcije, "mjesto"),
                        datum(opcije, "datum"));
            }
            case "POVRAT_PREMIJE" -> {
                dozvoljeneOpcije(opcije, Set.of("obrazac", "izlaz", "ime", "prezime", "rodjen",
                        "adresa", "telefon", "mjesto", "datum", "broj-polise", "polisa-od",
                        "polisa-do", "odjava", "marka", "reg-broj", "razlog", "broj-racuna",
                        "banka", "lk", "radnik"));
                yield new PodaciZahtjevaPovratPremije(
                        obavezno(opcije, "ime"), obavezno(opcije, "prezime"), datum(opcije, "rodjen"),
                        obavezno(opcije, "adresa"), obavezno(opcije, "telefon"),
                        obavezno(opcije, "mjesto"), datum(opcije, "datum"),
                        obavezno(opcije, "broj-polise"), datum(opcije, "polisa-od"),
                        datum(opcije, "polisa-do"), datum(opcije, "odjava"),
                        obavezno(opcije, "marka"), obavezno(opcije, "reg-broj"),
                        RazlogOdjave.valueOf(obavezno(opcije, "razlog").toUpperCase()),
                        obavezno(opcije, "broj-racuna"), obavezno(opcije, "banka"),
                        obavezno(opcije, "lk"), obavezno(opcije, "radnik"));
            }
            default -> throw new IllegalArgumentException("Nepoznat obrazac: " + obrazac);
        };
    }

    private static Map<String, String> procitajOpcije(String[] args) {
        Map<String, String> opcije = new HashMap<>();
        for (String arg : args) {
            if (!arg.startsWith("--")) {
                throw new IllegalArgumentException("Opcije moraju počinjati sa --.");
            }
            int separator = arg.indexOf('=');
            if (separator < 0) {
                throw new IllegalArgumentException("Koristi oblik --polje=vrijednost za sve opcije.");
            }
            String kljuc = arg.substring(2, separator);
            String vrijednost = arg.substring(separator + 1);
            if (kljuc.isBlank() || vrijednost.isBlank() || opcije.putIfAbsent(kljuc, vrijednost) != null) {
                throw new IllegalArgumentException("Prazna ili ponovljena opcija: " + kljuc);
            }
        }
        return opcije;
    }

    private static void dozvoljeneOpcije(Map<String, String> opcije, Set<String> dozvoljene) {
        for (String kljuc : opcije.keySet()) {
            if (!dozvoljene.contains(kljuc)) {
                throw new IllegalArgumentException("Nepoznata opcija: --" + kljuc);
            }
        }
    }

    private static String obavezno(Map<String, String> opcije, String kljuc) {
        String vrijednost = opcije.get(kljuc);
        if (vrijednost == null || vrijednost.isBlank()) {
            throw new IllegalArgumentException("Nedostaje --" + kljuc + ".");
        }
        return vrijednost;
    }

    private static LocalDate datum(Map<String, String> opcije, String kljuc) {
        return LocalDate.parse(obavezno(opcije, kljuc));
    }

    private static String uputstvo() {
        return """
                Upotreba:
                  --obrazac=GUBITAK|BONUS_MALUS|POVRAT_PREMIJE --izlaz=putanja.pdf
                  Datumi se unose kao GGGG-MM-DD.
                  Potpuni primjeri nalaze se u docs/arhitektura/ManualnoTestiranjeKalkulatora.md.
                """;
    }
}
