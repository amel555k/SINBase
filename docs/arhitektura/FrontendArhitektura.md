# Frontend arhitektura

## UI paketi i MVVM

- `ba.sinbase.app.view` sadrži FXML prikaze i tanke kontrolere za vezivanje događaja i svojstava; prikaz ne pristupa bazi ni persistence sloju.
- `ba.sinbase.app.viewmodel` sadrži stanje i komande ekrana; ViewModel dobija potrebne servise kroz konstruktor i koristi samo njihove javne servisne API-je.
- `ba.sinbase.app.pomocne` sadrži zajedničko formatiranje novca/datuma i centralno prikazivanje grešaka.
- `ba.sinbase.app` je ulazna tačka i kompozicijski sloj: otvara `SinBaseContext`, povezuje prikaz s ViewModelom i zatvara kontekst pri gašenju.

Backend trenutno izlaže servise kao konkretne klase preko `SinBaseContext`, ne kao zasebne Java interfejse. UI zato koristi samo njihove javne servisne metode; ViewModeli ne zavise od repozitorija, JDBC-a ni Flywaya. Novi ViewModel dobija samo servis koji mu treba, ne cijeli kontekst.

## Pokretanje konteksta

JavaFX frontend dobija zavisnosti aplikacije iz `ba.sinbase.context.SinBaseContext`.
Pri pokretanju poziva `SinBaseContext.otvori()` jednom, čuva instancu dok je aplikacija
otvorena i koristi servise iz nje. U testovima ili lokalnom razvoju može se pozvati
`SinBaseContext.otvori(Path)` ili `SinBaseContext.otvori(Path, Clock)` radi odvojenih
datoteka i determinističkog vremena.

Putanju je moguće zadati sa sistemskim parametrom
`-Dsinbase.db.path=/putanja/do/sinbase.db`. Bez parametra, baza je
`%LOCALAPPDATA%/SinBase/sinbase.db` na Windowsu, odnosno
`~/.sinbase/sinbase.db` na razvojnim sistemima bez `LOCALAPPDATA`.

Kontekst priprema direktorij, izvršava Flyway migracije i provjerava SQLite integritet
prije i poslije migracija. Neispravna baza prekida pokretanje izuzetkom
`SinBaseContextException` sa jasnom porukom. Persistence koristi konekcije otvorene sa
`foreign_keys=on`; konekcije se otvaraju po operaciji i zatvaraju u persistence sloju,
pa kontekst nema dugotrajne konekcije koje frontend treba zatvarati.

## Dostupni servisi

Frontend pristupa servisima kroz sljedeće metode konteksta:

| Metoda | Servis |
|---|---|
| `kalkulator()` | `KalkulatorRegistracije` |
| `ponude()` | `PonudaService` |
| `obrasci()` | `ObrasciService` |
| `evidencija()` | `EvidencijaStranakaService` |
| `postavke()` | `PostavkeService`, uključujući fiksne naknade |
| `obavjestenja()` | `ObavjestenjaService` |
| `rezervneKopije()` | `RezervneKopijeService` |

JavaFX modul zavisi od modula `sinbase-context` i `sinbase-core`; implementacije
repozitorija, migracije i JDBC ostaju iza modula `sinbase-context`.
Kalkulator trenutno koristi `UKUPNO` kao vrijednost konstante u kontekstu;
`TODO(SRS-Q1)` bilježi da klijent još treba potvrditi obračun putarine.

## Ispis ponuđene cijene

UI prvo poziva kalkulator, pa rezultat i unos šalje istom `PonudaService` API-ju
za oba režima. Servis vraća PDF kao `byte[]`; ne pravi fajl, ne čuva ponudu u
bazi i ne arhivira je. UI može prikazati taj sadržaj za pregled i poslati ga na
štampač. Za registraciju vozilo se preuzima iz `UlazKalkulatora`; za promjenu
vlasništva UI uz kalkulacijski ulaz šalje opis vozila, jer
`UlazPromjeneVlasnistva` sadrži samo odabrane opcije i iznos polise.

```java
RezultatKalkulacije rezultat = context.kalkulator().izracunaj(ulazRegistracije);
byte[] pdf = context.ponude().generisi(
        new ZahtjevPonudeRegistracija(ulazRegistracije, rezultat));

RezultatKalkulacije rezultatPromjene = context.kalkulator().izracunaj(ulazPromjene);
byte[] pdfPromjene = context.ponude().generisi(
        new ZahtjevPonudePromjenaVlasnistva(
                ulazPromjene, "Škoda Fabia", rezultatPromjene));
```

Ako unos nedostaje ili stavke ne odgovaraju ukupnom iznosu, servis baca
`PoslovnaGreska` s ključem `ponuda.unos.obavezan` ili
`ponuda.rezultat.neispravan`. UI prikazuje `PoslovnaGreska.porukaKorisniku()`;
greška PDFBox/fonta ostaje tehnički izuzetak, pa je UI logira i prikazuje opštu
poruku opisanu u odjeljku o greškama. Pregled/štampa se ne otvara kada generisanje
ne uspije. Servis ne obrađuje grešku tiho i ne ostavlja privremeni PDF fajl.

## Greške i dijagnostičko logovanje

`PoslovnaGreska` sadrži stabilan `kljucPoruke()` i bosansku
`porukaKorisniku()`. UI hvata tu grešku odvojeno i prikazuje samo korisničku
poruku, bez ključa ili uzroka. Tehničke greške (uključujući SQL i IO) UI hvata
kao neočekivane izuzetke, upisuje preko `context.dnevnik().evidentirajGresku()`
i prikazuje `PorukeZaKorisnika.za(greska)`, odnosno opštu poruku. Kontekst
sam logira greške migracije pri pokretanju i automatskog backupa pri gašenju,
prije nego što izuzetak izađe prema UI-ju. Greške validacije ne upisivati u
dnevnik. Ne prikazivati `getMessage()`, stack trace, uzrok ili SQL detalje korisniku.

Dnevnik se nalazi na `%LOCALAPPDATA%/SinBase/logs` na ciljnom Windows računaru,
a u razvoju bez `LOCALAPPDATA` na `~/.sinbase/logs`. Kod eksplicitno otvorenog
konteksta s prilagođenom bazom (npr. u testu) koristi se `logs` pored te baze.
Fajlovi `sinbase-0.log` do `sinbase-4.log` rotiraju se na 1 MiB, uz najviše pet
fajlova. U dnevnik se zapisuju tipovi izuzetaka i stack
frameovi, nikada exception poruke, SQL tekst ili parametri. Tako lični podaci
koji bi mogli biti ugrađeni u tehničku poruku ne ulaze u log. Neuhvaćene
izuzetke bilježi default uncaught-exception handler. Nema audit traga.

## Gašenje

U `Application.stop()` poziva se `context.close()`. Poziv pravi automatsku sigurnosnu
kopiju baze, zatim završava kontekst; ponovljeni poziv ne pravi duplikat kopije.
Greška pri pravljenju kopije nije prešućena. Automatske kopije se čuvaju u
`backups/automatic` uz aktivnu bazu.

## Teme i stilovi

Zajednički stilovi komponenti nalaze se u `css/base.css`, a palete u `css/light.css`
i `css/dark.css`. Boje su looked-up vrijednosti definisane na `.root`, tako da
komponente koriste iste stilove u oba režima. `ThemeManager` primjenjuje odabranu
paletu na sve registrovane scene i dijaloge; režim se učitava iz `PostavkeService`
pri pokretanju, a promjene se snimaju kroz isti servis. Inter font je ugrađen uz
SIL Open Font License. Razvojna galerija je dostupna samo uz
`-Dsinbase.dev=true -Dsinbase.ui.gallery=true`.
