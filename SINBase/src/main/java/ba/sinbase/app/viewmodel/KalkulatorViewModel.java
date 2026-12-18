package ba.sinbase.app.viewmodel;

import ba.sinbase.app.pomocne.PdfOdrediste;
import ba.sinbase.core.calc.KalkulatorRegistracije;
import ba.sinbase.core.domain.RezultatKalkulacije;
import ba.sinbase.core.domain.UlazKalkulatora;
import ba.sinbase.core.ponude.PonudaService;
import ba.sinbase.core.ponude.ZahtjevPonude;
import ba.sinbase.core.domain.UlazPromjeneVlasnistva;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.concurrent.Task;

import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Consumer;

public final class KalkulatorViewModel {
    private final KalkulatorRegistracije servis;
    private final PonudaService ponude;
    private final ReadOnlyBooleanWrapper racuna = new ReadOnlyBooleanWrapper(false);

    public KalkulatorViewModel(KalkulatorRegistracije servis, PonudaService ponude) {
        this.servis = Objects.requireNonNull(servis, "servis");
        this.ponude = Objects.requireNonNull(ponude, "ponude");
    }

    public ReadOnlyBooleanProperty racunaProperty() {
        return racuna.getReadOnlyProperty();
    }

    public void izracunaj(
            UlazKalkulatora ulaz,
            Consumer<RezultatKalkulacije> priUspjehu,
            Consumer<Throwable> priGresci) {
        Objects.requireNonNull(ulaz, "ulaz");
        Objects.requireNonNull(priUspjehu, "priUspjehu");
        Objects.requireNonNull(priGresci, "priGresci");
        pokreni(new Task<RezultatKalkulacije>() {
            @Override
            protected RezultatKalkulacije call() {
                return servis.izracunaj(ulaz);
            }
        }, priUspjehu, priGresci);
    }

    public void izracunaj(UlazPromjeneVlasnistva ulaz, Consumer<RezultatKalkulacije> priUspjehu,
                          Consumer<Throwable> priGresci) {
        pokreni(new Task<RezultatKalkulacije>() {
            @Override
            protected RezultatKalkulacije call() {
                return servis.izracunaj(ulaz);
            }
        }, priUspjehu, priGresci);
    }

    public void sacuvajPonudu(ZahtjevPonude zahtjev, Path putanja,
                             boolean zamijeni, Runnable priUspjehu, Consumer<Throwable> priGresci) {
        pokreni(new Task<Void>() {
            @Override
            protected Void call() throws java.io.IOException {
                ObrasciViewModel.upisiPdf(putanja, ponude.generisi(zahtjev), zamijeni);
                PdfOdrediste.zapamti(putanja);
                return null;
            }
        }, ignorisano -> priUspjehu.run(), priGresci);
    }

    private <T> void pokreni(Task<T> zadatak, Consumer<T> priUspjehu, Consumer<Throwable> priGresci) {
        if (racuna.get()) {
            return;
        }
        racuna.set(true);
        zadatak.setOnSucceeded(dogadaj -> {
            racuna.set(false);
            priUspjehu.accept(zadatak.getValue());
        });
        zadatak.setOnFailed(dogadaj -> {
            racuna.set(false);
            priGresci.accept(zadatak.getException());
        });
        Thread radnik = new Thread(zadatak, "sinbase-kalkulator");
        radnik.setDaemon(true);
        radnik.start();
    }
}
