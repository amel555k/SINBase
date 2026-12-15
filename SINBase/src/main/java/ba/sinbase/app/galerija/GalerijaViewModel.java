package ba.sinbase.app.galerija;

import ba.sinbase.app.tema.ThemeManager;
import ba.sinbase.core.settings.Postavke;
import ba.sinbase.core.settings.PostavkeService;
import ba.sinbase.core.settings.RezimPrikaza;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.concurrent.Task;

import java.util.Objects;
import java.util.function.Consumer;

public final class GalerijaViewModel {
    private final PostavkeService postavkeService;
    private final ThemeManager themeManager;
    private final Consumer<Throwable> obradaGreske;
    private final ReadOnlyObjectWrapper<RezimPrikaza> rezimPrikaza;
    private final ReadOnlyBooleanWrapper cuvanje = new ReadOnlyBooleanWrapper(false);
    private Postavke postavke;

    public GalerijaViewModel(
            PostavkeService postavkeService,
            ThemeManager themeManager,
            Postavke postavke,
            Consumer<Throwable> obradaGreske) {
        this.postavkeService = Objects.requireNonNull(postavkeService, "postavkeService");
        this.themeManager = Objects.requireNonNull(themeManager, "themeManager");
        this.postavke = Objects.requireNonNull(postavke, "postavke");
        this.obradaGreske = Objects.requireNonNull(obradaGreske, "obradaGreske");
        rezimPrikaza = new ReadOnlyObjectWrapper<>(postavke.rezimPrikaza());
    }

    public ReadOnlyObjectProperty<RezimPrikaza> rezimPrikazaProperty() {
        return rezimPrikaza.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty cuvanjeProperty() {
        return cuvanje.getReadOnlyProperty();
    }

    public void promijeniRezim(RezimPrikaza noviRezim) {
        if (noviRezim == null || cuvanje.get() || noviRezim == postavke.rezimPrikaza()) {
            return;
        }

        Postavke prethodnePostavke = postavke;
        Postavke novePostavke = saRezimom(prethodnePostavke, noviRezim);
        rezimPrikaza.set(noviRezim);
        cuvanje.set(true);

        Task<Void> zadatak = new Task<>() {
            @Override
            protected Void call() {
                postavkeService.sacuvajPostavke(novePostavke);
                return null;
            }
        };
        zadatak.setOnSucceeded(dogadaj -> {
            postavke = novePostavke;
            themeManager.primijeni(noviRezim);
            cuvanje.set(false);
        });
        zadatak.setOnFailed(dogadaj -> {
            rezimPrikaza.set(prethodnePostavke.rezimPrikaza());
            cuvanje.set(false);
            obradaGreske.accept(zadatak.getException());
        });

        Thread radnik = new Thread(zadatak, "sinbase-postavke-teme");
        radnik.setDaemon(true);
        radnik.start();
    }

    static Postavke saRezimom(Postavke postojece, RezimPrikaza rezim) {
        Objects.requireNonNull(postojece, "postojece");
        return new Postavke(postojece.pragUpozorenjaDana(), Objects.requireNonNull(rezim, "rezim"));
    }
}
