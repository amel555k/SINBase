package ba.sinbase.persistence;

import ba.sinbase.core.domain.PoljeSortiranjaStranaka;
import ba.sinbase.core.domain.PoslovnaGreska;
import ba.sinbase.core.domain.PromjenaEvidencije;
import ba.sinbase.core.domain.SmjerSortiranja;
import ba.sinbase.core.domain.SortiranjeStranaka;
import ba.sinbase.core.domain.Stranka;
import ba.sinbase.core.port.StrankaRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class SqliteStrankaRepository implements StrankaRepository {
    private static final String KOLONE = """
            broj_polise, ime, prezime, broj_telefona, osiguravajuca_kuca, vrsta_vozila,
            ime_vozila, pocetak_registracije, kraj_registracije, cijena_registracije_fening, napomena
            """;

    private final SinBaseDatabase database;

    public SqliteStrankaRepository(SinBaseDatabase database) {
        this.database = Objects.requireNonNull(database);
    }

    @Override
    public void sacuvajPromjene(List<PromjenaEvidencije> promjene) {
        izvrsi(connection -> {
            connection.setAutoCommit(false);
            try {
                for (PromjenaEvidencije promjena : promjene) {
                    if (promjena.prije() == null) {
                        dodaj(connection, promjena.poslije());
                    } else if (promjena.poslije() != null) {
                        azuriraj(connection, promjena.prije().brojPolise(), promjena.poslije());
                    } else if (!obrisi(connection, promjena.prije().brojPolise())) {
                        throw new PoslovnaGreska("evidencija.stranka.nije_pronadjena");
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException greska) {
                try {
                    connection.rollback();
                } catch (SQLException greskaRollbacka) {
                    greska.addSuppressed(greskaRollbacka);
                }
                throw greska;
            }
            return null;
        });
    }

    @Override
    public void dodaj(Stranka stranka) {
        Objects.requireNonNull(stranka);
        izvrsi(connection -> {
            dodaj(connection, stranka);
            return null;
        });
    }

    private void dodaj(Connection connection, Stranka stranka) throws SQLException {
        String sql = """
                INSERT INTO stranka (
                    broj_polise, ime, prezime, broj_telefona, osiguravajuca_kuca, vrsta_vozila,
                    ime_vozila, pocetak_registracije, kraj_registracije,
                    cijena_registracije_fening, napomena
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, stranka, 1);
            statement.executeUpdate();
        }
    }

    @Override
    public void azuriraj(String stariBrojPolise, Stranka stranka) {
        Objects.requireNonNull(stariBrojPolise);
        Objects.requireNonNull(stranka);
        izvrsi(connection -> {
            azuriraj(connection, stariBrojPolise, stranka);
            return null;
        });
    }

    private void azuriraj(Connection connection, String stariBrojPolise, Stranka stranka)
            throws SQLException {
        String sql = """
                UPDATE stranka
                SET broj_polise = ?, ime = ?, prezime = ?, broj_telefona = ?,
                    osiguravajuca_kuca = ?, vrsta_vozila = ?, ime_vozila = ?,
                    pocetak_registracije = ?, kraj_registracije = ?,
                    cijena_registracije_fening = ?, napomena = ?
                WHERE broj_polise = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, stranka, 1);
            statement.setString(12, stariBrojPolise);
            if (statement.executeUpdate() == 0) {
                throw new PoslovnaGreska("evidencija.stranka.nije_pronadjena");
            }
        }
    }

    @Override
    public Optional<Stranka> pronadji(String brojPolise) {
        Objects.requireNonNull(brojPolise);
        return izvrsi(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT " + KOLONE + " FROM stranka WHERE broj_polise = ?")) {
                statement.setString(1, brojPolise);
                try (ResultSet red = statement.executeQuery()) {
                    return red.next() ? Optional.of(StrankaMapper.izReda(red)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public List<Stranka> pronadjiSve(SortiranjeStranaka sortiranje) {
        Objects.requireNonNull(sortiranje);
        return pronadjiPoUpitu(null, sortiranje);
    }

    @Override
    public List<Stranka> pronadjiSaIstekomRegistracije(LocalDate od, LocalDate doDatuma) {
        Objects.requireNonNull(od);
        Objects.requireNonNull(doDatuma);
        return izvrsi(connection -> {
            String sql = "SELECT " + KOLONE + """
                    FROM stranka
                    WHERE kraj_registracije >= ? AND kraj_registracije <= ?
                    ORDER BY kraj_registracije ASC, broj_polise COLLATE NOCASE ASC
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, od.toString());
                statement.setString(2, doDatuma.toString());
                try (ResultSet redovi = statement.executeQuery()) {
                    List<Stranka> stranke = new ArrayList<>();
                    while (redovi.next()) {
                        stranke.add(StrankaMapper.izReda(redovi));
                    }
                    return List.copyOf(stranke);
                }
            }
        });
    }

    @Override
    public List<Stranka> pretrazi(String izraz, SortiranjeStranaka sortiranje) {
        Objects.requireNonNull(izraz);
        Objects.requireNonNull(sortiranje);
        return pronadjiPoUpitu(izraz, sortiranje);
    }

    @Override
    public boolean obrisi(String brojPolise) {
        Objects.requireNonNull(brojPolise);
        return izvrsi(connection -> obrisi(connection, brojPolise));
    }

    private boolean obrisi(Connection connection, String brojPolise) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "DELETE FROM stranka WHERE broj_polise = ?")) {
            statement.setString(1, brojPolise);
            return statement.executeUpdate() > 0;
        }
    }

    private List<Stranka> pronadjiPoUpitu(String izraz, SortiranjeStranaka sortiranje) {
        return izvrsi(connection -> {
            String trazeniTekst = izraz == null ? null : normalizujZaPretragu(izraz);
            String sql = "SELECT " + KOLONE + " FROM stranka"
                    + " ORDER BY " + kolona(sortiranje.polje())
                    + smjer(sortiranje.smjer())
                    + ", broj_polise COLLATE NOCASE ASC";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                try (ResultSet redovi = statement.executeQuery()) {
                    List<Stranka> stranke = new ArrayList<>();
                    while (redovi.next()) {
                        Stranka stranka = StrankaMapper.izReda(redovi);
                        if (trazeniTekst == null || odgovaraPretrazi(stranka, trazeniTekst)) {
                            stranke.add(stranka);
                        }
                    }
                    return List.copyOf(stranke);
                }
            }
        });
    }

    private boolean odgovaraPretrazi(Stranka stranka, String trazeniTekst) {
        return sadrziBezRazlikeVelikihIMalihSlova(stranka.brojPolise(), trazeniTekst)
                || sadrziBezRazlikeVelikihIMalihSlova(stranka.ime(), trazeniTekst)
                || sadrziBezRazlikeVelikihIMalihSlova(stranka.prezime(), trazeniTekst);
    }

    private boolean sadrziBezRazlikeVelikihIMalihSlova(String tekst, String trazeniTekst) {
        return normalizujZaPretragu(tekst).contains(trazeniTekst);
    }

    private String normalizujZaPretragu(String tekst) {
        return Normalizer.normalize(tekst, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
    }

    private void bind(PreparedStatement statement, Stranka stranka, int pocetniParametar)
            throws SQLException {
        statement.setString(pocetniParametar, stranka.brojPolise());
        statement.setString(pocetniParametar + 1, stranka.ime());
        statement.setString(pocetniParametar + 2, stranka.prezime());
        nullableString(statement, pocetniParametar + 3, stranka.brojTelefona());
        statement.setInt(pocetniParametar + 4, stranka.osiguravajucaKuca().kod());
        statement.setInt(pocetniParametar + 5, stranka.vrstaVozila().kod());
        statement.setString(pocetniParametar + 6, stranka.imeVozila());
        statement.setString(pocetniParametar + 7, stranka.pocetakRegistracije().toString());
        statement.setString(pocetniParametar + 8, stranka.krajRegistracije().toString());
        statement.setLong(pocetniParametar + 9, stranka.cijenaRegistracije().fening());
        nullableString(statement, pocetniParametar + 10, stranka.napomena());
    }

    private void nullableString(PreparedStatement statement, int indeks, String vrijednost)
            throws SQLException {
        if (vrijednost == null) {
            statement.setNull(indeks, Types.VARCHAR);
        } else {
            statement.setString(indeks, vrijednost);
        }
    }

    private String kolona(PoljeSortiranjaStranaka polje) {
        return switch (polje) {
            case BROJ_POLISE -> "broj_polise COLLATE NOCASE";
            case IME -> "ime COLLATE NOCASE";
            case PREZIME -> "prezime COLLATE NOCASE";
            case BROJ_TELEFONA -> "broj_telefona";
            case OSIGURAVAJUCA_KUCA -> "osiguravajuca_kuca";
            case VRSTA_VOZILA -> "vrsta_vozila";
            case IME_VOZILA -> "ime_vozila COLLATE NOCASE";
            case POCETAK_REGISTRACIJE -> "pocetak_registracije";
            case KRAJ_REGISTRACIJE -> "kraj_registracije";
            case CIJENA_REGISTRACIJE -> "cijena_registracije_fening";
            case NAPOMENA -> "napomena COLLATE NOCASE";
        };
    }

    private String smjer(SmjerSortiranja smjer) {
        return smjer == SmjerSortiranja.RASTUCE ? " ASC" : " DESC";
    }

    private <T> T izvrsi(SqlFunction<Connection, T> upit) {
        try (Connection connection = database.otvoriVezu()) {
            return upit.apply(connection);
        } catch (SQLException exception) {
            if (jeDuplikatBrojaPolise(exception)) {
                throw new PoslovnaGreska("evidencija.stranka.broj_polise_zauzet", exception);
            }
            throw new DatabaseGreska("Greška pri radu s evidencijom stranaka.", exception);
        }
    }

    private boolean jeDuplikatBrojaPolise(SQLException exception) {
        return exception.getErrorCode() == 19
                && exception.getMessage() != null
                && exception.getMessage().contains("stranka.broj_polise");
    }

    @FunctionalInterface
    private interface SqlFunction<T, R> {
        R apply(T value) throws SQLException;
    }
}
