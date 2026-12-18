package ba.sinbase.app.viewmodel;

import ba.sinbase.core.backup.RezervneKopijeService;
import ba.sinbase.core.domain.RezultatIntegriteta;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableValue;
import javafx.concurrent.Task;

import java.nio.file.Path;
import java.util.function.Consumer;

public final class RezervneKopijeViewModel {
    private final RezervneKopijeService servis;
    private final Consumer<Throwable> evidentirajGresku;
    private final ReadOnlyBooleanWrapper zauzeto = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyObjectWrapper<Ishod> ishod = new ReadOnlyObjectWrapper<>();

    public RezervneKopijeViewModel(RezervneKopijeService servis, Consumer<Throwable> evidentirajGresku) {
        this.servis = servis;
        this.evidentirajGresku = evidentirajGresku;
    }

    public ReadOnlyBooleanProperty zauzetoProperty() {
        return zauzeto.getReadOnlyProperty();
    }

    public ReadOnlyObjectProperty<Ishod> ishodProperty() {
        return ishod.getReadOnlyProperty();
    }

    public void izvezi(Path odrediste) {
        pokreni(new Task<Ishod>() {
            @Override
            protected Ishod call() {
                servis.izvezi(odrediste);
                return Ishod.IZVEZENO;
            }
        }, Ishod.IZVOZ_NEUSPJESAN, null);
    }

    public void uvezi(Path izvor, ObservableBooleanValue aktivniUpiti) {
        pokreni(new Task<Ishod>() {
            @Override
            protected Ishod call() {
                servis.uvezi(izvor);
                try {
                    RezultatIntegriteta rezultat = servis.provjeriIntegritet();
                    return rezultat.ispravno() ? Ishod.UVEZENO : Ishod.INTEGRITET_NEPOTVRDJEN;
                } catch (RuntimeException greska) {
                    evidentirajGresku.accept(greska);
                    return Ishod.INTEGRITET_NEPOTVRDJEN;
                }
            }
        }, Ishod.UVOZ_NEUSPJESAN, aktivniUpiti);
    }

    private void pokreni(Task<Ishod> zadatak, Ishod neuspjeh, ObservableBooleanValue aktivniUpiti) {
        if (zauzeto.get()) {
            return;
        }
        zauzeto.set(true);
        ishod.set(null);
        zadatak.setOnSucceeded(dogadaj -> zavrsi(zadatak.getValue()));
        zadatak.setOnFailed(dogadaj -> {
            evidentirajGresku.accept(zadatak.getException());
            zavrsi(neuspjeh);
        });
        Thread radnik = new Thread(zadatak, "sinbase-rezervne-kopije");
        radnik.setDaemon(true);
        if (aktivniUpiti != null && aktivniUpiti.get()) {
            aktivniUpiti.addListener(new ChangeListener<>() {
                @Override
                public void changed(ObservableValue<? extends Boolean> prop,
                                    Boolean prije, Boolean aktivno) {
                    if (!aktivno) {
                        aktivniUpiti.removeListener(this);
                        radnik.start();
                    }
                }
            });
        } else {
            radnik.start();
        }
    }

    private void zavrsi(Ishod rezultat) {
        zauzeto.set(false);
        ishod.set(rezultat);
    }

    public enum Ishod {
        IZVEZENO,
        IZVOZ_NEUSPJESAN,
        UVEZENO,
        UVOZ_NEUSPJESAN,
        INTEGRITET_NEPOTVRDJEN;

        public boolean bazaZamijenjena() {
            return this == UVEZENO || this == INTEGRITET_NEPOTVRDJEN;
        }
    }
}
