package ba.sinbase.app.viewmodel;

import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.forms.ObrasciService;
import ba.sinbase.core.forms.PodaciObrasca;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.concurrent.Task;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.function.Consumer;

public final class ObrasciViewModel {
    private static final DateTimeFormatter FORMAT_DATUMA =
            DateTimeFormatter.ofPattern("d.M.uuuu.").withResolverStyle(ResolverStyle.STRICT);
    private final ObrasciService servis;
    private final Consumer<Throwable> obradaGreske;
    private final ReadOnlyBooleanWrapper provjerava = new ReadOnlyBooleanWrapper(false);

    public ObrasciViewModel(ObrasciService servis, Consumer<Throwable> obradaGreske) {
        this.servis = servis;
        this.obradaGreske = obradaGreske;
    }

    public ReadOnlyBooleanProperty provjeravaProperty() {
        return provjerava.getReadOnlyProperty();
    }

    public void provjeri(PodaciObrasca podaci, Runnable priUspjehu, Consumer<String> priNeispravnomUnosu) {
        if (provjerava.get()) {
            return;
        }
        provjerava.set(true);
        Task<Void> zadatak = new Task<>() {
            @Override
            protected Void call() {
                servis.validiraj(podaci);
                return null;
            }
        };
        zadatak.setOnSucceeded(dogadaj -> {
            provjerava.set(false);
            priUspjehu.run();
        });
        zadatak.setOnFailed(dogadaj -> {
            provjerava.set(false);
            if (zadatak.getException() instanceof PoslovnaGreska greska) {
                priNeispravnomUnosu.accept(greska.porukaKorisniku());
            } else {
                obradaGreske.accept(zadatak.getException());
            }
        });
        Thread radnik = new Thread(zadatak, "sinbase-provjera-obrasca");
        radnik.setDaemon(true);
        radnik.start();
    }

    public static LocalDate parsirajDatum(String unos) {
        String datum = unos.strip().replaceAll("\\s*\\.\\s*", ".");
        return datum.isEmpty() ? null : LocalDate.parse(datum, FORMAT_DATUMA);
    }

    public static boolean jmbgImaIspravanFormat(String jmbg) {
        // Prazan unos obrađuje servis zajedno s ostalim obaveznim poljima.
        return jmbg.matches("[0-9]*");
    }
}
