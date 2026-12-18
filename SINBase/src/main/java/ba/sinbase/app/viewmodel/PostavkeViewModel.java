package ba.sinbase.app.viewmodel;

import ba.sinbase.core.domain.FiksnaNaknada;
import ba.sinbase.core.domain.Novac;
import ba.sinbase.core.settings.Postavke;
import ba.sinbase.core.settings.PostavkeService;
import ba.sinbase.core.settings.RezimPrikaza;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyListProperty;
import javafx.beans.property.ReadOnlyListWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;

public final class PostavkeViewModel {
    private final PostavkeService servis;
    private final Consumer<Throwable> prijaviGresku;
    private final Runnable osvjeziObavjestenja;
    private final StringProperty prag = new SimpleStringProperty("");
    private final ReadOnlyObjectWrapper<RezimPrikaza> rezim = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyListWrapper<RedNaknade> naknade =
            new ReadOnlyListWrapper<>(FXCollections.observableArrayList());
    private final ReadOnlyBooleanWrapper zauzeto = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyBooleanWrapper ucitano = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyBooleanWrapper izmijenjeno = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyBooleanWrapper sacuvano = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyBooleanWrapper djelimicno = new ReadOnlyBooleanWrapper(false);
    private final BooleanProperty neispravanPrag = new SimpleBooleanProperty(false);
    private Postavke snimljenePostavke;
    private boolean ucitavanjeZatrazeno;

    public PostavkeViewModel(PostavkeService servis, Postavke pocetne,
                            Consumer<Throwable> prijaviGresku, Runnable osvjeziObavjestenja) {
        this.servis = servis;
        this.prijaviGresku = prijaviGresku;
        this.osvjeziObavjestenja = osvjeziObavjestenja;
        snimljenePostavke = pocetne;
        prag.set(Integer.toString(pocetne.pragUpozorenjaDana()));
        rezim.set(pocetne.rezimPrikaza());
        prag.addListener((prop, prije, poslije) -> {
            neispravanPrag.set(false);
            promijenjenUnos();
        });
        zauzeto.addListener((prop, prije, radi) -> {
            if (!radi && ucitavanjeZatrazeno) {
                ucitavanjeZatrazeno = false;
                ucitaj();
            }
        });
    }

    public StringProperty pragProperty() {
        return prag;
    }

    public ReadOnlyObjectProperty<RezimPrikaza> rezimProperty() {
        return rezim.getReadOnlyProperty();
    }

    public ReadOnlyListProperty<RedNaknade> naknadeProperty() {
        return naknade.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty zauzetoProperty() {
        return zauzeto.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty ucitanoProperty() {
        return ucitano.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty izmijenjenoProperty() {
        return izmijenjeno.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty sacuvanoProperty() {
        return sacuvano.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty djelimicnoProperty() {
        return djelimicno.getReadOnlyProperty();
    }

    public BooleanProperty neispravanPragProperty() {
        return neispravanPrag;
    }

    public void ponovoUcitaj() {
        ucitano.set(false);
        ucitaj();
    }

    public void ucitaj() {
        if (ucitano.get()) {
            return;
        }
        if (zauzeto.get()) {
            ucitavanjeZatrazeno = true;
            return;
        }
        Task<UcitanePostavke> zadatak = new Task<>() {
            @Override
            protected UcitanePostavke call() {
                return new UcitanePostavke(servis.ucitajPostavke(), servis.ucitajFiksneNaknade());
            }
        };
        zadatak.setOnSucceeded(dogadaj -> {
            UcitanePostavke podaci = zadatak.getValue();
            snimljenePostavke = podaci.postavke();
            naknade.setAll(podaci.naknade().stream().map(this::napraviRed).toList());
            odustani();
            ucitano.set(true);
            zauzeto.set(false);
        });
        pokreni(zadatak, prijaviGresku);
    }

    public void promijeniRezim() {
        promijeniRezim(rezim.get() == RezimPrikaza.DNEVNI ? RezimPrikaza.NOCNI : RezimPrikaza.DNEVNI);
    }

    public void promijeniRezim(RezimPrikaza noviRezim) {
        RezimPrikaza prethodniRezim = rezim.get();
        if (zauzeto.get() || noviRezim == prethodniRezim) {
            return;
        }
        rezim.set(noviRezim);
        Task<Postavke> zadatak = new Task<>() {
            @Override
            protected Postavke call() {
                Postavke sacuvane = servis.ucitajPostavke();
                Postavke nove = new Postavke(sacuvane.pragUpozorenjaDana(), noviRezim);
                servis.sacuvajPostavke(nove);
                return nove;
            }
        };
        zadatak.setOnSucceeded(dogadaj -> {
            int prethodniPrag = snimljenePostavke.pragUpozorenjaDana();
            snimljenePostavke = zadatak.getValue();
            if (prethodniPrag != snimljenePostavke.pragUpozorenjaDana()) {
                if (prag.get().equals(Integer.toString(prethodniPrag))) {
                    prag.set(Integer.toString(snimljenePostavke.pragUpozorenjaDana()));
                }
                promijenjenUnos();
                osvjeziObavjestenja.run();
            }
            zauzeto.set(false);
        });
        pokreni(zadatak, greska -> {
            rezim.set(prethodniRezim);
            prijaviGresku.accept(greska);
        });
    }

    public void sacuvaj() {
        if (!ucitano.get() || zauzeto.get() || !izmijenjeno.get()) {
            return;
        }
        OptionalInt noviPrag = parsirajPrag(prag.get());
        neispravanPrag.set(noviPrag.isEmpty());
        boolean validno = noviPrag.isPresent();
        Map<String, Novac> izmjeneNaknada = new LinkedHashMap<>();
        for (RedNaknade red : naknade) {
            Optional<Novac> iznos = parsirajIznos(red.unosProperty().get());
            red.neispravnoProperty().set(iznos.isEmpty());
            validno &= iznos.isPresent();
            iznos.filter(novi -> !novi.equals(red.snimljeniIznos))
                    .ifPresent(novi -> izmjeneNaknada.put(red.kod, novi));
        }
        if (!validno) {
            return;
        }

        Postavke prethodne = snimljenePostavke;
        Postavke nove = new Postavke(noviPrag.getAsInt(), prethodne.rezimPrikaza());
        Task<RezultatCuvanja> zadatak = new Task<>() {
            @Override
            protected RezultatCuvanja call() {
                return upisiIzmjene(prethodne, nove, izmjeneNaknada);
            }
        };
        zadatak.setOnSucceeded(dogadaj -> obradiCuvanje(zadatak.getValue()));
        pokreni(zadatak, prijaviGresku);
    }

    public void odustani() {
        prag.set(Integer.toString(snimljenePostavke.pragUpozorenjaDana()));
        rezim.set(snimljenePostavke.rezimPrikaza());
        neispravanPrag.set(false);
        naknade.forEach(RedNaknade::odustani);
        promijenjenUnos();
    }

    public void vratiNaZadano(RedNaknade red) {
        red.unosProperty().set(formatirajIznos(red.zadaniIznos()));
        red.neispravnoProperty().set(false);
    }

    public void vratiSveNaZadano() {
        naknade.forEach(this::vratiNaZadano);
    }

    static OptionalInt parsirajPrag(String unos) {
        String tekst = unos.strip();
        if (tekst.matches("[0-9]{1,3}")) {
            int dana = Integer.parseInt(tekst);
            if (dana >= 1 && dana <= 365) {
                return OptionalInt.of(dana);
            }
        }
        return OptionalInt.empty();
    }

    static Optional<Novac> parsirajIznos(String unos) {
        String tekst = unos.strip();
        if (!tekst.matches("[0-9]{1,8}([,.][0-9]{1,2})?")) {
            return Optional.empty();
        }
        String[] dijelovi = tekst.split("[,.]");
        long fening = Long.parseLong(dijelovi[0]) * 100;
        if (dijelovi.length == 2) {
            String decimale = dijelovi[1];
            fening += Integer.parseInt(decimale) * (decimale.length() == 1 ? 10 : 1);
        }
        return Optional.of(new Novac(fening));
    }

    private RedNaknade napraviRed(FiksnaNaknada naknada) {
        RedNaknade red = new RedNaknade(naknada);
        red.unosProperty().addListener((prop, prije, poslije) -> {
            red.neispravnoProperty().set(false);
            promijenjenUnos();
        });
        return red;
    }

    private void promijenjenUnos() {
        sacuvano.set(false);
        djelimicno.set(false);
        izmijenjeno.set(!prag.get().equals(Integer.toString(snimljenePostavke.pragUpozorenjaDana()))
                || naknade.stream().anyMatch(RedNaknade::izmijenjen));
    }

    private RezultatCuvanja upisiIzmjene(Postavke prethodne, Postavke nove, Map<String, Novac> izmjene) {
        Postavke upisane = prethodne;
        Map<String, Novac> upisaneNaknade = new LinkedHashMap<>();
        try {
            if (!nove.equals(prethodne)) {
                servis.sacuvajPostavke(nove);
                upisane = nove;
            }
            for (Map.Entry<String, Novac> izmjena : izmjene.entrySet()) {
                servis.azurirajIznosNaknade(izmjena.getKey(), izmjena.getValue());
                upisaneNaknade.put(izmjena.getKey(), izmjena.getValue());
            }
            return new RezultatCuvanja(upisane, upisaneNaknade, null);
        } catch (RuntimeException greska) {
            return new RezultatCuvanja(upisane, upisaneNaknade, greska);
        }
    }

    private void obradiCuvanje(RezultatCuvanja rezultat) {
        Postavke prethodne = snimljenePostavke;
        snimljenePostavke = rezultat.postavke();
        naknade.forEach(red -> {
            Novac iznos = rezultat.naknade().get(red.kod);
            if (iznos != null) {
                red.snimljeniIznos = iznos;
                red.odustani();
            }
        });
        boolean upisanePostavke = !prethodne.equals(snimljenePostavke);
        if (upisanePostavke) {
            prag.set(Integer.toString(snimljenePostavke.pragUpozorenjaDana()));
        }
        if (prethodne.pragUpozorenjaDana() != snimljenePostavke.pragUpozorenjaDana()) {
            osvjeziObavjestenja.run();
        }

        if (rezultat.greska() == null) {
            odustani();
            sacuvano.set(true);
        } else {
            promijenjenUnos();
            djelimicno.set(upisanePostavke || !rezultat.naknade().isEmpty());
        }
        zauzeto.set(false);
        if (rezultat.greska() != null) {
            prijaviGresku.accept(rezultat.greska());
        }
    }

    private void pokreni(Task<?> zadatak, Consumer<Throwable> obradiGresku) {
        zauzeto.set(true);
        zadatak.setOnFailed(dogadaj -> {
            zauzeto.set(false);
            obradiGresku.accept(zadatak.getException());
        });
        Thread radnik = new Thread(zadatak, "sinbase-postavke");
        radnik.setDaemon(true);
        radnik.start();
    }

    public static String formatirajIznos(Novac iznos) {
        String formatirano = iznos.formatiraj();
        return formatirano.substring(0, formatirano.length() - " KM".length());
    }

    private record UcitanePostavke(Postavke postavke, List<FiksnaNaknada> naknade) {
    }

    private record RezultatCuvanja(Postavke postavke, Map<String, Novac> naknade, RuntimeException greska) {
    }

    public static final class RedNaknade {
        private final String kod;
        private final String naziv;
        private final Novac zadaniIznos;
        private final StringProperty unos;
        private final BooleanProperty neispravno = new SimpleBooleanProperty(false);
        private Novac snimljeniIznos;

        private RedNaknade(FiksnaNaknada naknada) {
            kod = naknada.kod();
            naziv = naknada.naziv();
            zadaniIznos = naknada.zadaniIznos();
            snimljeniIznos = naknada.iznos();
            unos = new SimpleStringProperty(formatirajIznos(snimljeniIznos));
        }

        public String naziv() {
            return naziv;
        }

        public Novac zadaniIznos() {
            return zadaniIznos;
        }

        public StringProperty unosProperty() {
            return unos;
        }

        public BooleanProperty neispravnoProperty() {
            return neispravno;
        }

        private boolean izmijenjen() {
            return !unos.get().equals(formatirajIznos(snimljeniIznos));
        }

        private void odustani() {
            unos.set(formatirajIznos(snimljeniIznos));
            neispravno.set(false);
        }
    }
}
