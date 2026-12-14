# Frontend arhitektura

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
`ponuda.rezultat.neispravan`. Greška PDFBox/fonta postaje
`ponuda.pdf.generisanje_neuspjesno`; uzrok ostaje u izuzetku. UI treba mapirati
ključ na korisničku poruku i ne otvarati pregled/štampu kada generisanje ne
uspije. Servis ne obrađuje grešku tiho i ne ostavlja privremeni PDF fajl.

## Gašenje

U `Application.stop()` poziva se `context.close()`. Poziv pravi automatsku sigurnosnu
kopiju baze, zatim završava kontekst; ponovljeni poziv ne pravi duplikat kopije.
Greška pri pravljenju kopije nije prešućena. Automatske kopije se čuvaju u
`backups/automatic` uz aktivnu bazu.
