package ba.sinbase.app.viewmodel;

import ba.sinbase.core.calc.KalkulatorRegistracije;
import ba.sinbase.core.domain.RezultatKalkulacije;
import ba.sinbase.core.domain.UlazKalkulatora;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.concurrent.Task;

import java.util.Objects;
import java.util.function.Consumer;

public final class KalkulatorViewModel {
    private final KalkulatorRegistracije servis;
    private final ReadOnlyBooleanWrapper racuna = new ReadOnlyBooleanWrapper(false);

    public KalkulatorViewModel(KalkulatorRegistracije servis) {
        this.servis = Objects.requireNonNull(servis, "servis");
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
        if (racuna.get()) {
            return;
        }

        Task<RezultatKalkulacije> zadatak = new Task<>() {
            @Override
            protected RezultatKalkulacije call() {
                return servis.izracunaj(ulaz);
            }
        };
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
