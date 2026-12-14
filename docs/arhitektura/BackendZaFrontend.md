# Backend za frontend

## Kontekst i baze za razvoj

Frontend jednom otvara `SinBaseContext`; on priprema bazu, migrira je, provjerava
integritet i daje core servise. Na gašenju `close()` pravi automatsku kopiju.
Persistence otvara/zatvara JDBC konekcije po operaciji. U razvoju uvijek zadati
posebnu putanju, nikad koristiti stvarnu produkcijsku bazu.

Prvi put izgraditi projekt i instalirati interne module:

```bash
mvn -B -ntp -pl SINBase,sinbase-cli -am install
```

Kreirati demo bazu. Komanda odbija rad ako evidencija već sadrži podatke i ništa ne briše:

```bash
mvn -pl sinbase-cli exec:java@demo-podaci \
  -Dexec.args="--baza=$PWD/target/demo/sinbase-demo.db"
```

Pokrenuti UI sa demo podacima:

```bash
JAVA_TOOL_OPTIONS="-Dsinbase.db.path=$PWD/target/demo/sinbase-demo.db" \
  mvn -pl SINBase javafx:run
```

Za praznu evidenciju koristiti drugu, novu putanju. Kontekst će kreirati šemu i
zakonske/početne podatke, ali neće dodati stranke:

```bash
JAVA_TOOL_OPTIONS="-Dsinbase.db.path=$PWD/target/demo/sinbase-empty.db" \
  mvn -pl SINBase javafx:run
```

`sinbase.db.path` je sistemski parametar podržan i kroz `SinBaseContext.otvori()`.
Demo zapisi su deterministički po obliku, ali datumi se računaju prema danu
pokretanja: istekli, danas, za 5, 20, 21 i 365 dana. Ima 30 stranaka, svih pet
osiguravajućih kuća, svih šest vrsta vozila, praznih i `DEMO-` telefona, dijakritike
te jedan zapis sa maksimalnom dužinom svakog tekstualnog polja. Brojevi polisa i
telefoni sadrže oznaku `DEMO`; nisu stvarni podaci. Demo baza se ne commituje.

## Servisi

| Servis | Javne metode |
|---|---|
| `kalkulator()` | `izracunaj(UlazKalkulatora)` i `izracunaj(UlazPromjeneVlasnistva)` vraćaju `RezultatKalkulacije`. |
| `obrasci()` | `generisi(PodaciObrasca)` vraća PDF kao `byte[]`. |
| `evidencija()` | `dodaj`, `azuriraj`, `pronadji`, `pronadjiSve`, `pretrazi`, `obrisi`. |
| `postavke()` | `ucitajPostavke`, `sacuvajPostavke`, `ucitajFiksneNaknade`, `azurirajIznosNaknade`, `vratiIznosNaknadeNaZadano`, `vratiSveNaknadeNaZadano`. |
| `obavjestenja()` | `pronadjiStrankeZaUpozorenje()` vraća stranke u pragu upozorenja iz postavki. |
| `rezervneKopije()` | `napraviAutomatskuKopiju`, `izvezi`, `uvezi`, `provjeriIntegritet`. |

Primjer korištenja:

```java
try (SinBaseContext context = SinBaseContext.otvori()) {
    List<Stranka> redovi = context.evidencija()
            .pretrazi("Čengić", SortiranjeStranaka.podrazumijevano());
    Postavke postavke = context.postavke().ucitajPostavke();
    List<Stranka> upozorenja = context.obavjestenja().pronadjiStrankeZaUpozorenje();
    RezultatKalkulacije rezultat = context.kalkulator().izracunaj(ulaz);
    byte[] pdf = context.obrasci().generisi(podaciObrasca);
    context.rezervneKopije().izvezi(putanjaIzvoza);
}
```

Za evidenciju su dostupni i `dodaj(stranka)`, `azuriraj(stariBrojPolise, stranka)`,
`pronadji(brojPolise)`, `pronadjiSve(sortiranje)` i `obrisi(brojPolise)`.
`postavke()` čuva postavke i izmjene fiksnih naknada. `close()` automatski pravi
backup, pa u primjeru nema potrebe pozivati `napraviAutomatskuKopiju()` dodatno.

## Greške i poruke

Poslovne validacijske greške su `PoslovnaGreska`. UI prikazuje
`porukaKorisniku()`; `kljucPoruke()` je stabilni ključ, a `getMessage()` se ne
prikazuje. Tekstovi su u core `messages_bs.properties`. Sljedeći ključevi su
ugovor servisa:

| Oblast | Ključevi i značenje |
|---|---|
| Kalkulator | `kalkulator.unos.obavezan`, `kalkulator.unos.neispravan`; `kalkulator.tarifa.putarina_nedostupna`, `kalkulator.tarifa.zastita_nedostupna`, `kalkulator.tarifa.fiksna_naknada_nedostupna`, `kalkulator.tarifa.polisa_nedostupna`, `kalkulator.tarifa.porez_nedostupan` — nedostajući/neispravan unos ili odgovarajuća tarifa. |
| Obrasci | `obrasci.unos.obavezan`, `obrasci.unos.neispravan_period_polise`, `obrasci.tip.nije_podrzan`, `obrasci.pdf.polje_predugacko`. IO/PDFBox greške su tehnički izuzeci, ne poslovne greške. |
| Evidencija | `evidencija.stranka.broj_polise_zauzet`, `evidencija.stranka.nije_pronadjena`, `evidencija.stranka.podaci_obavezni`, `evidencija.stranka.pretraga_obavezna`; validacija zapisa: `evidencija.stranka.broj_polise_obavezan`, `ime_obavezno`, `prezime_obavezno`, `telefon_neispravan`, `osiguravajuca_kuca_obavezna`, `vrsta_vozila_obavezna`, `ime_vozila_obavezno`, `datum_obavezan`, `neispravan_period_registracije`, `cijena_obavezna`, `cijena_neispravna`, `napomena_predugacka` (prefiks `evidencija.stranka.` važi i za navedene sufikse). |
| Ponude | `ponuda.unos.obavezan`, `ponuda.rezultat.neispravan`. |
| Postavke | `postavke.podaci_obavezni`, `postavke.prag_neispravan`, `postavke.rezim_obavezan`, `postavke.naknada.kod_obavezan`, `postavke.naknada.iznos_neispravan`, `postavke.naknada.nije_pronadjena`. |
| Rezervne kopije | `backup.putanja.obavezna`. |

Neispravna/nečitljiva baza pri pokretanju i neuspješan automatski backup bacaju
`SinBaseContextException`; kontekst ih logira prije nego što ih propagira.
Ostale SQL i IO greške ostaju tehnički izuzeci: UI ih logira preko
`context.dnevnik().evidentirajGresku()` i prikazuje opštu poruku iz
`PorukeZaKorisnika.za(greska)`. Ne prikazivati tehnički `getMessage()`, uzrok,
SQL detalje ili stack trace. Ne logirati poslovne validacijske greške.
Neuhvaćene izuzetke zapisuje default uncaught-exception handler. Dnevnik je u
`%LOCALAPPDATA%/SinBase/logs`, rotira se po veličini na najviše pet fajlova i
izostavlja exception poruke kako ne bi zabilježio lične podatke.

## Razgovor s Amelom

15-minutni pregled i zapis pitanja/komentara treba dodati nakon stvarnog razgovora.
Razgovor još nije održan; nema zabilježenih pitanja.
