# Backend kalkulatora registracije

## Moduli

- `sinbase-core`: Java domen, validacija i kalkulacija; ne zavisi od JDBC-a ni JavaFX-a.
- `sinbase-persistence`: Flyway migracije i JDBC adapter za `TarifeRepository`. Migracije su kopije `schema.sql` i `seed.sql`.
- `sinbase-cli`: lokalni harness za pokretanje iste usluge kalkulatora bez UI-a.
- `SINBase` (`sinbase-app`): postojeći JavaFX modul, povezan na core; UI nije dio SIN-29 backend rada.

## Ručno testiranje

Iz korijena repozitorija:

```bash
cd SINBase
./mvnw -f ../pom.xml -pl sinbase-cli -am install
./mvnw -f ../pom.xml -pl sinbase-cli exec:java \
  -Dexec.args="--vrsta=PUTNICKO --pogon=BENZIN --godina=2002 --zapremina=1397 --kw=44 --razred=6 --putarina=DIJELOVI_60_40 --prva-registracija --baza=/tmp/sinbase-test.db"
```

CLI prvi put pokreće Flyway nad lokalnom bazom. Bez `--baza`, Windows putanja je `%LOCALAPPDATA%\SinBase\sinbase.db`, a razvojno okruženje koristi `~/.sinbase/sinbase.db`. Ulazi za teretna vozila uključuju `--masa` i `--nosivost`; autobusi koriste `--masa`, `--osovine` i `--mjesta`.

## Otvorene odluke i provjera primjera

- `PutarinaStrategija` zahtijeva eksplicitni `UKUPNO` ili `DIJELOVI_60_40`; izbor je namjerno CLI argument dok klijent ne potvrdi pravilo (SRS-Q1).
- Starost se računa iz godine proizvodnje i injektovanog `Clock`. `--oldtajmer` eksplicitno bira oldtajmer tarifu; tretman vozila starijih od 30 godina treba potvrditi (SRS-Q3).
- Zaštita okoline za pogone bez odgovarajućeg reda u seed-u vraća poslovnu grešku, ne iznos nula. Npr. putnički LPG/CNG/hibrid nema seedani red za zaštitu okoline.
- Teretno vozilo koristi najveću dopuštenu masu za putarinu, nosivost za AO premiju i zapreminu/starost za zaštitu okoline; ulazi ostaju odvojeni.
- P5 primjer u `PravilaKalkulatora.md` isključuje potvrdu o vlasništvu, saobraćajnu iskaznicu i registarske tablice; sa tim checkboxima ugašenim ukupno je 643,95 KM.
