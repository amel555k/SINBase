package ba.sinbase.context;

import ba.sinbase.core.alerts.ObavjestenjaService;
import ba.sinbase.core.backup.RezervneKopijeService;
import ba.sinbase.core.calc.KalkulatorRegistracije;
import ba.sinbase.core.calc.PutarinaStrategija;
import ba.sinbase.core.domain.PutarinaObracun;
import ba.sinbase.core.evidencija.EvidencijaStranakaService;
import ba.sinbase.core.forms.ObrasciService;
import ba.sinbase.core.ponude.PonudaService;
import ba.sinbase.core.settings.PostavkeService;
import ba.sinbase.forms.PdfBoxGeneratorPdfObrasca;
import ba.sinbase.forms.PdfBoxGeneratorPdfPonude;
import ba.sinbase.persistence.DatabaseGreska;
import ba.sinbase.persistence.SinBaseDatabase;
import ba.sinbase.persistence.SqliteFiksneNaknadeRepository;
import ba.sinbase.persistence.SqlitePostavkeRepository;
import ba.sinbase.persistence.SqliteRezervneKopijeRepository;
import ba.sinbase.persistence.SqliteStrankaRepository;
import ba.sinbase.persistence.SqliteTarifeRepository;

import java.nio.file.Path;
import java.time.Clock;
import java.util.Objects;

public final class SinBaseContext implements AutoCloseable {
    public static final String PUTANJA_BAZE_PROPERTY = "sinbase.db.path";
    private static final PutarinaObracun ZADANI_OBRACUN_PUTARINE = PutarinaObracun.UKUPNO;
    // TODO(SRS-Q1): Potvrditi s klijentom da li se koristi Ukupno ili dijelovi 60% i 40%.

    private final Path putanjaBaze;
    private final KalkulatorRegistracije kalkulator;
    private final ObrasciService obrasci;
    private final PonudaService ponude;
    private final EvidencijaStranakaService evidencija;
    private final PostavkeService postavke;
    private final ObavjestenjaService obavjestenja;
    private final RezervneKopijeService rezervneKopije;
    private boolean zatvoren;

    private SinBaseContext(Path putanjaBaze, Clock clock) {
        this.putanjaBaze = putanjaBaze.toAbsolutePath().normalize();
        Objects.requireNonNull(clock);

        SinBaseDatabase database = new SinBaseDatabase(this.putanjaBaze);
        try {
            database.migriraj();
        } catch (DatabaseGreska exception) {
            throw new SinBaseContextException(
                    "SIN Base nije mogao pripremiti bazu: " + exception.getMessage(), exception);
        }

        SqliteTarifeRepository tarife = new SqliteTarifeRepository(database);
        SqliteStrankaRepository stranke = new SqliteStrankaRepository(database);
        SqlitePostavkeRepository postavkeRepository = new SqlitePostavkeRepository(database);
        SqliteFiksneNaknadeRepository naknade = new SqliteFiksneNaknadeRepository(database);

        kalkulator = new KalkulatorRegistracije(
                tarife, clock, new PutarinaStrategija(ZADANI_OBRACUN_PUTARINE));
        obrasci = new ObrasciService(new PdfBoxGeneratorPdfObrasca());
        ponude = new PonudaService(new PdfBoxGeneratorPdfPonude(), clock);
        evidencija = new EvidencijaStranakaService(stranke);
        postavke = new PostavkeService(postavkeRepository, naknade);
        obavjestenja = new ObavjestenjaService(stranke, postavkeRepository, clock);
        rezervneKopije = new RezervneKopijeService(new SqliteRezervneKopijeRepository(database));
    }

    public static SinBaseContext otvori() {
        String konfiguriranaPutanja = System.getProperty(PUTANJA_BAZE_PROPERTY);
        Path putanja = konfiguriranaPutanja == null || konfiguriranaPutanja.isBlank()
                ? SinBaseDatabase.podrazumijevana().putanja()
                : Path.of(konfiguriranaPutanja);
        return otvori(putanja, Clock.systemDefaultZone());
    }

    public static SinBaseContext otvori(Path putanjaBaze) {
        return otvori(putanjaBaze, Clock.systemDefaultZone());
    }

    public static SinBaseContext otvori(Path putanjaBaze, Clock clock) {
        return new SinBaseContext(
                Objects.requireNonNull(putanjaBaze, "putanjaBaze"),
                Objects.requireNonNull(clock, "clock"));
    }

    public Path putanjaBaze() {
        return putanjaBaze;
    }

    public KalkulatorRegistracije kalkulator() {
        return kalkulator;
    }

    public ObrasciService obrasci() {
        return obrasci;
    }

    public PonudaService ponude() {
        return ponude;
    }

    public EvidencijaStranakaService evidencija() {
        return evidencija;
    }

    public PostavkeService postavke() {
        return postavke;
    }

    public ObavjestenjaService obavjestenja() {
        return obavjestenja;
    }

    public RezervneKopijeService rezervneKopije() {
        return rezervneKopije;
    }

    @Override
    public synchronized void close() {
        if (zatvoren) {
            return;
        }
        try {
            rezervneKopije.napraviAutomatskuKopiju();
        } catch (DatabaseGreska exception) {
            throw new SinBaseContextException(
                    "Automatska sigurnosna kopija baze nije uspjela: " + exception.getMessage(),
                    exception);
        }
        zatvoren = true;
    }
}
