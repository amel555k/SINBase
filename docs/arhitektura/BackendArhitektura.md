# SIN Base — SDD: backend

**Status:** nacrt za objedinjeni SDD / Faza 4
**Obuhvat:** stvarno stanje backend koda u repozitoriju; ovo nije opis budućeg plana
**Srodni dokumenti:** [FrontendArhitektura.md](FrontendArhitektura.md), [schema.sql](schema.sql), [seed.sql](seed.sql), [ADR-001-baza.md](ADR-001-baza.md)

> Dijagrami u ovom prilogu prikazuju provjereno stanje i mogu se prenijeti u
> `docs/diagrams/SIM-Base.vpp`. Ovaj zadatak mijenja samo Markdown; `.vpp` nije
> ažuriran. JavaFX aplikacija je još uvijek početni primjer, pa sekvence koje
> uključuju ekran opisuju ugovor koji backend podržava, a ne gotov UI.

## 1. Izvori i verzije

Provjera je zasnovana na implementaciji u `sinbase-core`, `sinbase-persistence`,
`sinbase-context`, `sinbase-forms`, `sinbase-cli` i `SINBase`, te na SRS-u koji
se trenutno nalazi u repozitoriju:
[`docs/SRS/SIN_Base_SRS_v1.1.docx`](../SRS/SIN_Base_SRS_v1.1.docx). Taj dokument
se označava kao nacrt verzije 1.1. U repozitoriju nije pronađen SRS
`v1.1.1.md`, niti `docs/arhitektura/implementacija-plan.md`; zato konačnu
provjeru usklađenosti treba ponoviti prema odobrenoj verziji SRS-a ako se ona
nalazi izvan repozitorija.

## 2. Slojevi, moduli i dozvoljeni smjer zavisnosti

| Modul / sloj | Stvarna odgovornost |
|---|---|
| `sinbase-core` | Domenski zapisi i enumi, validacija i poslovne greške, kalkulator, evidencija, obavještenja, postavke i backup servisi. Servisi koriste portove iz `ba.sinbase.core.port`; core ne sadrži JDBC, Flyway ni JavaFX. Novac je `Novac(long fening)`, a servisi koji zavise od datuma primaju `Clock`. |
| `sinbase-persistence` | JDBC/SQLite implementacije portova, mapiranje zapisa/enuma, Flyway migracije, provjera integriteta i fizičke operacije backupa. |
| `sinbase-forms` | Adapter `PdfBoxGeneratorPdfObrasca` za core port generisanja PDF-a, koristeći PDFBox. |
| `sinbase-context` | Composition root: otvara bazu, pokreće migracije i provjere, pravi SQLite/PDF adaptere i povezuje ih sa core servisima. Javnim API-jem `SinBaseContext` izlaže servise. |
| `SINBase` (`artifactId: sinbase-app`) | JavaFX aplikacijski modul. Trenutni `HelloApplication` otvara/zatvara kontekst, ali prikazuje samo početni Hello ekran; funkcionalni ekrani, kontroleri i integracija servisa u UI nisu još implementirani. |
| `sinbase-cli` | Lokalni harness za kalkulator, obrasce i demo podatke; u Maven grafu zavisi od core, persistence, forms i context. |

**Zavisnosti:** UI/CLI smiju pozivati servise core-a (UI ih dobija preko
`SinBaseContext`). Core smije pozivati samo svoje portove. Persistence i forms
implementiraju te portove i zavise prema unutra od core-a. Samo `sinbase-context`
smije sastaviti konkretne adaptere i servise. Core ne poziva UI, persistence ni
context; UI ne treba direktno otvarati JDBC konekcije.

```mermaid
flowchart LR
    UI["SINBase / sinbase-app<br/>JavaFX (trenutno starter)"]
    CLI["sinbase-cli<br/>lokalni harness"]
    CTX["sinbase-context<br/>composition root"]
    CORE["sinbase-core<br/>domen, servisi, portovi"]
    DB["sinbase-persistence<br/>SQLite/JDBC + Flyway"]
    PDF["sinbase-forms<br/>PDFBox adapter"]
    SQLITE[("SQLite fajl")]

    UI -->|"servisi preko context API-ja"| CTX
    UI --> CORE
    CLI --> CTX
    CLI --> CORE
    CTX --> CORE
    CTX --> DB
    CTX --> PDF
    DB -->|"implementira core portove"| CORE
    PDF -->|"implementira GeneratorPdfObrasca"| CORE
    DB --> SQLITE
```

### 2.1 Komponente backend-a

`SinBaseContext.otvori(...)` je jedina postojeća tačka sastavljanja runtime
zavisnosti. Ona pravi `SqliteTarifeRepository`, `SqliteStrankaRepository`,
`SqlitePostavkeRepository`, `SqliteFiksneNaknadeRepository`,
`SqliteRezervneKopijeRepository` i `PdfBoxGeneratorPdfObrasca`, a zatim ih
ubrizgava u `KalkulatorRegistracije`, `EvidencijaStranakaService`,
`PostavkeService`, `ObavjestenjaService`, `RezervneKopijeService` i
`ObrasciService`.

## 3. Kalkulator: model klasa i režimi

Jedan `KalkulatorRegistracije` podržava dva preopterećena poziva. Registracija
čita tarife preko `TarifeRepository`, primjenjuje `PutarinaStrategija`, sabira
stavke u `RezultatKalkulacije`; promjena vlasništva koristi ručno unesenu
premiju polise i zajedničke fiksne naknade. Nijedan od iznosa zakonskih tarifa
nije kodiran kao Java konstanta.

```mermaid
classDiagram
    class KalkulatorRegistracije {
      -TarifeRepository tarife
      -Clock clock
      -PutarinaStrategija putarinaStrategija
      +izracunaj(UlazKalkulatora) RezultatKalkulacije
      +izracunaj(UlazPromjeneVlasnistva) RezultatKalkulacije
    }
    class UlazKalkulatora {
      +VrstaVozila vrsta
      +Pogon pogon
      +int godinaProizvodnje
      +int zapreminaCm3
      +Integer snagaKw
      +Integer najvecaDozvoljenaMasaKg
      +Integer nosivostKg
      +Integer brojOsovina
      +Integer brojRegistrovanihMjesta
      +int bonusMalusRazred
      +boolean oldtajmer
      +PutarinaObracun putarinaObracun
      +boolean potvrdaOVlasnistvu
      +boolean saobracajnaIskaznica
      +boolean registarskeTablice
    }
    class UlazPromjeneVlasnistva {
      +boolean potvrdaOVlasnistvu
      +boolean registarskeTablice
      +Novac iznosPolise
    }
    class TarifeRepository {
      <<interface>>
      +pronadjiPutarinu(...)
      +pronadjiZastituOkoline(...)
      +pronadjiPremijuAo(...)
      +pronadjiPremijuAutobusa(...)
      +pronadjiPorez(...)
      +pronadjiFiksneNaknade(...)
    }
    class PutarinaStrategija {
      -PutarinaObracun obracun
      +primijeni(PutarinaTarifa) List~Stavka~
    }
    class RezultatKalkulacije {
      +List~Stavka~ stavke
      +Novac ukupno
    }
    class Stavka {
      +String kod
      +String naziv
      +Novac iznos
      +String izvor
    }
    class Novac {
      +long fening
      +plus(Novac) Novac
      +puta(long) Novac
    }
    class SqliteTarifeRepository

    KalkulatorRegistracije --> TarifeRepository : tarife
    KalkulatorRegistracije --> PutarinaStrategija : strategija
    KalkulatorRegistracije ..> UlazKalkulatora : režim registracije
    KalkulatorRegistracije ..> UlazPromjeneVlasnistva : režim promjene vlasništva
    KalkulatorRegistracije ..> RezultatKalkulacije : vraća
    RezultatKalkulacije o-- Stavka
    Stavka --> Novac
    SqliteTarifeRepository ..|> TarifeRepository
```

**Napomena o putarini:** kontekst trenutno konstruiše strategiju sa
`PutarinaObracun.UKUPNO`. `PutarinaStrategija` podržava i `DIJELOVI_60_40`;
klijentova potvrda je još otvorena (SRS-Q1). Iako `UlazKalkulatora` sadrži
`putarinaObracun`, kalkulator za izbor stvarno koristi injektovanu strategiju.

## 4. Sekvencijski dijagrami

### 4.1 Izračun cijene registracije

```mermaid
sequenceDiagram
    actor Pozivalac as UI/CLI pozivalac
    participant K as KalkulatorRegistracije
    participant P as PutarinaStrategija
    participant T as TarifeRepository
    participant DB as SqliteTarifeRepository / SQLite
    Pozivalac->>K: izracunaj(UlazKalkulatora)
    K->>K: validacija unosa; starost preko Clock
    K->>T: pronadjiPutarinu(kategorija, pogon, mjera)
    T->>DB: SELECT tarifa u odgovarajućem rasponu
    DB-->>T: PutarinaTarifa
    T-->>K: PutarinaTarifa
    K->>P: primijeni(tarifa)
    P-->>K: stavke putarine (UKUPNO ili 60/40)
    K->>T: pronadjiZastituOkoline(...)
    T->>DB: SELECT zaštitu po grupi, zapremini, starosti, oldtajmeru i gorivu
    DB-->>K: iznos ili nema tarife
    K->>T: pronadjiFiksneNaknade(...) i premiju AO
    T->>DB: SELECT fiksne naknade i AO premiju
    DB-->>K: fiksne naknade i premija
    opt Putničko vozilo
        K->>T: pronadjiPorez(zapremina, starost)
        T->>DB: SELECT porez_mv
        DB-->>K: iznos poreza
    end
    K->>K: saberi Novac stavki
    K-->>Pozivalac: RezultatKalkulacije (stavke + ukupno)
```

Ako odgovarajuća tarifa nedostaje, kalkulator baca `PoslovnaGreska` s ključem
poruke; ne pretvara nedostajući red u nulu.

### 4.2 „Sačuvaj” u evidenciji

U repozitoriju nema još ekrana evidencije niti zasebne komande `sacuvaj`.
Slijedi stvarni backend tok nakon što bi UI predao validiran `Stranka` servisu.
Oznaka transakcije je namjerno precizna: `INSERT` ili `UPDATE` jedne stranke je
jedna SQLite naredba i radi u podrazumijevanom auto-commit režimu; više koraka
(uključujući provjeru duplikata prije upisa) nisu objedinjeni u eksplicitnu
transakciju/`UnitOfWork`.

```mermaid
sequenceDiagram
    actor UI as Ekran evidencije (nije implementiran)
    participant S as EvidencijaStranakaService
    participant R as StrankaRepository
    participant DB as SqliteStrankaRepository / SQLite
    UI->>S: dodaj(Stranka) ili azuriraj(stariBroj, Stranka)
    S->>S: provjere postojanja / duplikata
    S->>R: pronadji(broj polise) [provjera]
    R->>DB: SELECT stranka WHERE broj_polise=?
    DB-->>R: postoji / ne postoji
    R-->>S: Optional<Stranka>
    S->>R: dodaj(Stranka) ili azuriraj(...)
    R->>DB: otvori JDBC konekciju (foreign_keys=on)
    alt Novi zapis
        R->>DB: INSERT INTO stranka (...)
    else Izmjena
        R->>DB: UPDATE stranka SET ... WHERE broj_polise=?
    end
    Note over R,DB: Jedna DML naredba; bez eksplicitnog UnitOfWork-a.
    DB-->>R: broj redova / constraint greška
    R-->>S: uspjeh ili PoslovnaGreska / DatabaseGreska
    S-->>UI: sačuvana stranka ili greška
```

SQLite primarni ključ i `UNIQUE`/`CHECK` ograničenja štite bazu i u slučaju
konkurentnog duplikata; servisna prethodna provjera sama po sebi nije atomska
sa upisom. Ako SDD zahtijeva transakciju koja obuhvata više izmjena forme ili
više tabela, to još nije implementirano i ne treba ga predstavljati kao
postojeće ponašanje.

### 4.3 Provjera obavještenja

`ObavjestenjaService.pronadjiStrankeZaUpozorenje()` koristi današnji datum iz
injektovanog `Clock`, čita prag iz postavki i iz evidencije vraća zapise sa
datumom isteka od danas do uključivo `danas + prag`. Trenutni JavaFX starter ne
poziva ovaj servis; trenutak i prikaz provjere još nisu spojeni u UI.

```mermaid
sequenceDiagram
    actor Pozivalac as UI/CLI pozivalac
    participant O as ObavjestenjaService
    participant P as PostavkeRepository
    participant S as StrankaRepository
    participant DB as SQLite adapteri
    Pozivalac->>O: pronadjiStrankeZaUpozorenje()
    O->>O: danas = LocalDate.now(Clock)
    O->>P: ucitaj()
    P->>DB: SELECT prag_upozorenja_dana
    DB-->>O: prag N
    O->>S: pronadjiSve(sortirano po kraju registracije)
    S->>DB: SELECT stranke ORDER BY kraj_registracije
    DB-->>O: lista stranaka
    O->>O: zadrži danas <= kraj <= danas + N; sortiraj
    O-->>Pozivalac: lista za upozorenje
```

### 4.4 Start aplikacije, migracije i integrity check

```mermaid
sequenceDiagram
    actor Korisnik
    participant A as HelloApplication
    participant C as SinBaseContext
    participant D as SinBaseDatabase
    participant I as SqliteIntegrityChecker
    participant F as Flyway
    Korisnik->>A: pokretanje JavaFX aplikacije
    A->>A: init()
    A->>C: otvori() / otvori(path, Clock)
    C->>D: migriraj()
    D->>D: napravi direktorij baze
    opt Postojeća baza nije prazna
        D->>I: provjeriIntegritet()
        I->>I: PRAGMA integrity_check + foreign_key_check
        I-->>D: rezultat prije migracije
        D-->>C: prekini uz DatabaseGreska ako nije ispravna
    end
    D->>F: migrate() iz classpath:db/migration
    F-->>D: V1/V2 i eventualne nove migracije primijenjene
    D->>I: provjeriIntegritet()
    I->>I: PRAGMA integrity_check + foreign_key_check
    I-->>D: rezultat poslije migracije
    D-->>C: prekini uz DatabaseGreska ako nije ispravna
    C->>C: sastavi servise i adaptere
    C-->>A: spreman SinBaseContext
    A->>A: start(Stage) — trenutno prikazuje Hello ekran
    Note over A,C: stop() poziva context.close(); close pravi automatski backup.
```

## 5. Baza i migracije

- [`schema.sql`](schema.sql) je izvor šeme; [ADR-001](ADR-001-baza.md)
  obrazlaže izbor SQLite-a, a [`seed.sql`](seed.sql) sadrži početne i zakonske
  podatke. U trenutnom checkoutu `V1__sema.sql` je identičan `schema.sql`, a
  `V2__seed_zakonski_podaci.sql` identičan `seed.sql`.
- Migracije se pokreću Flyway-em pri otvaranju konteksta iz
  `classpath:db/migration`. Baza se provjerava prije migracije (ako postoji i
  nije prazna) i nakon migracije. Integrity check obuhvata `PRAGMA
  integrity_check` i `PRAGMA foreign_key_check`.
- Tabele su SQLite `STRICT`; novčani iznosi su cijeli feningi u `INTEGER`
  kolonama sa sufiksom `_fening`; datumi su ISO-8601 tekst `YYYY-MM-DD`;
  enum kodovi su `INTEGER` sa `CHECK` ograničenjima.
- Svaka JDBC konekcija dobija `foreign_keys=on` kroz JDBC URL.
- Zakonske tarife i fiksne naknade se čitaju iz baze, ne definišu se kao
  poslovne konstante u Javi. Iznimka su izbori/pravila koja su privremeno
  otvorena i jasno označena (npr. strategija putarine).
- `schema.sql` sadrži i tabele 17–21, ali ADR-001 još opisuje V2 seed kao
  tabele 1–16. Taj opis ADR-a je zastario u odnosu na aktuelne SQL fajlove;
  SQL fajlovi i migracije su usklađeni međusobno.

## 6. Backup i oporavak

- **Automatski backup:** `HelloApplication.stop()` poziva
  `SinBaseContext.close()`. Kontekst pravi kopiju prije zatvaranja; poziv
  `close()` je idempotentan u kontekstu. Kopije su u
  `<direktorij baze>/backups/automatic/`, sa UTC vremenskom oznakom.
- **Snapshot i rotacija:** SQLite backup API pravi privremeni snapshot.
  Snapshot se provjeri, zatim se atomarno premjesti na konačno odredište.
  Rotacija čuva 10 najnovijih automatskih `.db` kopija, a starije uklanja.
- **Ručni izvoz:** `RezervneKopijeService.izvezi(path)` pravi snapshot i
  validira ga prije atomarnog postavljanja na odredište.
- **Restore:** `uvezi(path)` provjerava da izvor postoji i nije aktivna baza,
  radi nad privremenom kopijom, provjerava SQLite integritet, obavezne tabele i
  kolone, validira Flyway historiju i zahtijeva aktuelnu šemu bez pending
  migracija. Tek nakon uspješne validacije aktivna baza se zamjenjuje atomarnim
  premještanjem. Testovi potvrđuju da neispravan fajl ne mijenja aktivnu bazu.
- **Ograničenje:** automatska kopija se pravi pri normalnom gašenju; nema
  zakazanog/periodičnog backupa. Ako backup pri gašenju ne uspije, greška se
  propagira kao `SinBaseContextException`, ne prikazuje se uspjeh.

## 7. Obrada grešaka i logovanje

| Vrsta | Stvarno ponašanje |
|---|---|
| Poslovna greška | `PoslovnaGreska` nosi ključ poruke (npr. `kalkulator.unos.neispravan`, `evidencija.stranka.broj_polise_zauzet`); UI treba mapirati ključ na bosansku poruku. |
| Tehnička greška baze | `DatabaseGreska` obavještava pozivaoca o SQL/migracija/backup grešci i zadržava uzrok. |
| Neuspješan start ili backup pri zatvaranju | `SinBaseContextException` obustavlja rad konteksta/aplikacije uz poruku o uzroku. |
| Logovanje | U pronađenom kodu nema konfigurisanog loggera, log fajla ni integracije sa `%LOCALAPPDATA%\\SinBase\\logs`. SRS poglavlje 12 predviđa dnevnik grešaka, ali implementacija nije prisutna. |

**Veza na tiket logovanja:** referenca na tiket nije pronađena u repozitoriju
niti kroz pretragu GitHub issue-a za logovanje. Link/ID treba dodati kada ga
vlasnik SRS-a dostavi; ne navoditi izmišljeni broj tiketa.

## 8. Strategija testiranja u implementaciji

- **Core unit testovi:** JUnit 5 + AssertJ. Servisi testiraju validaciju i
  poslovno ponašanje sa in-memory/fake repository implementacijama i
  determinističkim `Clock`-om. Primjeri: evidencija (CRUD, validacija,
  duplikati), obavještenja (istek danas, tačno N dana, istekli zapisi i
  promijenjeni prag), postavke i backup servis.
- **Golden kalkulator testovi:** `GoldenCalculatorTest` učitava JSON primjere
  iz `sinbase-core/src/test/resources/golden/` i provjerava komponente,
  opcionalne stavke i ukupno. Trenutno postoji 13 golden JSON primjera,
  uključujući promjenu vlasništva. To potvrđuje implementirane primjere, ali
  samo po sebi ne dokazuje da su obuhvaćeni svi SRS rasponi/granice niti
  dogovoreni klijentovi primjeri.
- **Persistence integracioni testovi:** koriste privremene SQLite fajlove i
  stvarne Flyway migracije; provjeravaju čitanje/upis, enum kodove, datume,
  jedinstvenost broja polise, migracije, backup/rotaciju, restore i odbijanje
  neispravne baze.
- **Context integracioni testovi:** provjeravaju prvi start, inicijalne
  podatke, ponovni start, integrity check i automatski backup pri zatvaranju.
- SRS poglavlje 9 dodatno traži poređenje 10–20 primjera klijenta, PDF pregled i
  štampu, Windows instalaciju/offline rad, performanse i UI provjere. To su
  planirane/ručne provjere, ne potvrđene samo postojećim backend testovima.

## 9. Deployment (cilj iz SRS-a, ne stanje isporuke)

```mermaid
flowchart TB
    subgraph PC["Ciljni uredski računar — Windows 10 64-bit (SRS §8)"]
        subgraph INSTALL["Program Files — predložena instalacija (nije potvrđena kao isporučena)"]
            APP["SIN Base JavaFX aplikacija"]
            JRE["jlink Java runtime + JavaFX"]
            CORE["sinbase-core + sinbase-context"]
            ADAPTERS["SQLite/JDBC + Flyway + PDFBox"]
            APP --> JRE
            APP --> CORE
            CORE --> ADAPTERS
        end
        subgraph DATA["%LOCALAPPDATA%\\SinBase"]
            DB[("sinbase.db")]
            BACKUPS["backups/automatic + ručni izvozi"]
            LOGS["logs/ (SRS predviđa; implementacija nedostaje)"]
        end
        PRINTER["Štampač preko Windows drajvera"]
        ADAPTERS --> DB
        CORE --> BACKUPS
        APP -. "PDF/štampa: UI tok još nije implementiran" .-> PRINTER
    end
    NET["Mreža / server"] -. "nema runtime veze" .- PC
```

SRS opisuje samostalnu offline instalaciju, ugrađeni SQLite, Windows paket
`jpackage` sa `jlink` runtime-om i podatke u `%LOCALAPPDATA%`. Trenutni POM ima
JavaFX Maven plugin konfiguraciju za `jlink`, ali u repozitoriju nije potvrđen
gotov Windows installer niti deployment dijagram usklađen sa tim ciljem.
Mrežna veza nije potrebna za runtime funkcije.

## 10. Klijentske odluke i mjesto izmjene

Brojevi ispod slijede poglavlje 13 SRS-a u repozitoriju.

| SRS pitanje | Otvorena odluka | Trenutno stanje / gdje se mijenja |
|---|---|---|
| Q1 | Putarina: kolona `Ukupno` ili podjela 60%/40%? | Trenutno `UKUPNO`. Promjena izbora: `SinBaseContext.ZADANI_OBRACUN_PUTARINE`; implementacija prikaza stavki: `PutarinaStrategija.primijeni`. Oba mjesta imaju `TODO(SRS-Q1)`. SQL već sadrži sve tri vrijednosti. |
| Q3 | Za vozila preko 30 godina: red „oldtajmer” ili red „iznad 30”, i kako tumačiti oldtajmer iznose? | Ulaz `UlazKalkulatora.oldtajmer`; `KalkulatorRegistracije` šalje vrijednost u `TarifeRepository.pronadjiZastituOkoline`. Postoji `TODO(SRS-Q3)`. Nakon odgovora mijenjati mapiranje/validaciju u kalkulatoru i po potrebi seed/migraciju. |
| Q4 | Kako se bira AO razred P14–P1; unosi li ga korisnik i u kojoj jedinici se zadaje polisa? | Registracijski ulaz prima cijeli broj `bonusMalusRazred` (1–14) i preko njega lookup-a premiju u seed tarifama; premija se vraća kao `Novac` u feningima, nije ručno unesena u ovom režimu. Samo režim promjene vlasništva prima ručno uneseni `iznosPolise` kao `Novac`. Ako klijent odluči drugačije, mijenjati model unosa, validaciju i mapiranje u kalkulatoru; provjeriti AO seed. Trenutni kod već pretpostavlja numerički unos i nema `TODO(SRS-Q4)`. |
| Q5 | Da li autobusi i N3 ulaze u kalkulator? | Podrška je već kodirana: kategorije putarine u `kategorijaPutarine`, obračun AO-a za autobus u `dodajPremiju`, tarifni adapter/seed i golden primjer autobusa. Odluka klijenta ipak nije zabilježena u kodu kao TODO; ako potvrda isključi podršku, mijenjati validaciju, proračun i povezane tarife/testove. |
| Q6 | Uloga kW, kubikaže i godišta kod teretnih vozila kad je putarina po najvećoj dozvoljenoj masi? | Trenutno putarina koristi `najvecaDozvoljenaMasaKg`, AO koristi `nosivostKg`, a zaštita okoline koristi zapreminu i starost/godište. `snagaKw` nije obavezna niti se koristi za teretno vozilo. Mijenjati ulaz i `KalkulatorRegistracije` te, prema odgovoru, tarifno mapiranje/seed i golden testove. U kodu nema `TODO(SRS-Q6)`. |

## 11. Usklađenost sa SRS-om i odstupanja za odobrenje

| Tema | Nalaz |
|---|---|
| Offline desktop i SQLite | Arhitekturno usklađeno: lokalni SQLite, putanja u `%LOCALAPPDATA%` uz razvojni fallback, bez runtime mrežnih adaptera. |
| Novac i integritet podataka | Usklađeno: integer feningi, `STRICT`, `CHECK`, ISO datumi, `foreign_keys=on`, Flyway i integrity/foreign-key provjere. |
| Obavještenja | Backend metoda i granična testiranja postoje; vrijeme poziva i UI prikaz nisu određeni/implementirani. SRS izričito ostavlja trenutak provjere otvorenim. |
| Backup i restore | Implementirani su backup pri zatvaranju, rotacija, ručni izvoz/uvoz i validacija restore-a. Nema periodičnog backupa. |
| Evidencija „Sačuvaj” | Core i SQLite podržavaju pojedinačni insert/update, ali nema implementiranog UI toka. Upis nije obuhvaćen eksplicitnim `UnitOfWork`-om; ne tvrditi da se više izmjena čuva u jednoj transakciji. |
| Obrada/logovanje grešaka | Poslovni i tehnički izuzeci postoje; SRS-om očekivani log fajl i logger nedostaju, kao i potvrđena referenca tiketa. |
| Promjena vlasništva | `UlazPromjeneVlasnistva` i drugi overload kalkulatora postoje, ali ovaj režim nije zahtjev opisan u dostupnom SRS-u. Dokumentovati kao dodatnu funkcionalnost implementacije, ne kao SRS usklađenost. |
| UI i deployment | JavaFX modul je trenutno Hello starter. Funkcionalni ekrani, povezivanje UI-a na servise, Windows installer i deployment dijagram nisu potvrđeni u kodu. |
| Otvorena pitanja | Q1 i Q3 označeni su `TODO(SRS-Q<n>)`; Q4–Q6 već imaju implementirane pretpostavke bez odgovarajućih TODO oznaka. To treba razriješiti s klijentom ili jasno označiti kao privremeno prije odobrenja SDD-a. |
| Izvori dokumentacije | U repozitoriju je SRS v1.1 nacrt, a ne v1.1.1; ADR-001 opis seed-a kao tabela 1–16 iako aktuelni schema/seed i V1/V2 obuhvataju tabele 17–21. |

**Zaključak za gate:** dokument bilježi backend koji postoji, uključujući
ograničenja i odstupanja; sam po sebi ne potvrđuje da je Faza 4 odobrena.
Prije odobrenja treba usaglasiti otvorena pitanja, dogovoriti transakcijski
opseg za ekran „Sačuvaj”, dodati logging-ticket referencu i prenijeti Mermaid
dijagrame u `SIM-Base.vpp` ako je VPP artefakt obavezan za gate.
