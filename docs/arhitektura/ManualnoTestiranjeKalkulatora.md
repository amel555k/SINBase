# Ručno testiranje kalkulatora i priprema primjera s klijentom

Ovaj postupak je namijenjen backend provjeri kroz isti SQLite seed i isti `KalkulatorRegistracije` servis koji će pozivati budući UI. Za primjere koristiti izmišljene podatke o vozilima; ne tražiti niti unositi stvarne podatke osiguranika, JMBG ili brojeve polisa.

## 1. Pripremi CLI

U terminalu, iz korijena repozitorija:

```bash
cd SINBase
./mvnw -f ../pom.xml -pl sinbase-cli -am install
```

Komanda kompajlira core, SQLite persistence, PDF obrasce i CLI, a module instalira lokalno za izvršavanje. `-am` gradi i zavisne module.

## 2. Zatraži od klijenta testna vozila i očekivani obračun

Zatraži barem po jedan izmišljeni primjer za:

| Grupa | Varijante koje treba obuhvatiti | Ulazi za primjer |
|---|---|---|
| Putničko | Dizel, benzin i LPG/CNG/hibrid/EV; jedna kubikaža na granici tabele; jedan primjer stariji od 30 godina | Pogon, godina proizvodnje, zapremina cm3, snaga kW, P-razred, da li je oldtajmer, checkbox stavke |
| Teretno | N1 dizel i LPG/CNG/hibrid; N2; N3 s 2, 3 i 4+ osovine; gdje postoji, dizel i elektromotor | Pogon, najveća dopuštena masa kg, nosivost kg, zapremina cm3, godina proizvodnje, P-razred, kategorija/osovine, checkbox stavke |
| Autobus | 2, 3 i 4 osovine; dizel i elektromotor | Pogon, najveća dopuštena masa kg, broj osovina, zapremina cm3, godina proizvodnje, broj registrovanih mjesta, P-razred, checkbox stavke |

Za svaki primjer klijent treba dati **očekivane iznose po stavkama**, ne samo ukupno: putarina (i da li koristi Ukupno ili 60% + 40%), zaštita okoline, svaka fiksna naknada, AO polisa/P-razred, porez (samo putničko) i konačan zbir. Zatraži da potvrdi da li su potvrda o vlasništvu, saobraćajna iskaznica i tablice uključene. Za starija vozila neka kaže koristi li se red „iznad 30“ ili zaseban oldtajmer red.

Predloženi format koji klijent može popuniti:

```text
ID slučaja (bez ličnih podataka):
Vrsta/kategorija vozila:
Pogon:
Godina proizvodnje:
Zapremina (cm3):
Snaga (kW), ako je relevantna:
Najveća dopuštena masa (kg), ako je relevantna:
Nosivost (kg), ako je relevantna:
Broj osovina, ako je relevantan:
Broj registrovanih mjesta, ako je relevantan:
P-premijski razred:
Oldtajmer (da/ne):
Uključene checkbox naknade:
Putarina kolona/pravilo koje klijent koristi:
Očekivano: putarina / zaštita okoline / fiksne naknade / AO / porez / ukupno (KM):
Napomena ili izvor obračuna:
```

Otvorena pravila se ne smiju potvrditi zaključivanjem iz jednog primjera; tražiti izričitu odluku klijenta.

## 3. Pokreni kalkulator za primjer

Za putnički automobil iz `PravilaKalkulatora.md` (1397 cm3, benzin, 44 kW, 2002, P6; prva registracija):

```bash
./mvnw -f ../pom.xml -pl sinbase-cli exec:java \
  -Dexec.args="--vrsta=PUTNICKO --pogon=BENZIN --godina=2002 --zapremina=1397 --kw=44 --razred=6 --putarina=DIJELOVI_60_40 --prva-registracija --baza=/tmp/sinbase-manual-test.db"
```

Očekivani iznos iz dokumentovanog primjera je **715,95 KM**. Za produženje s P5 i isključenim potvrdama o vlasništvu, saobraćajnom iskaznicom i tablicama promijeni razred na `5`, ukloni `--prva-registracija` i ne dodaj te checkbox opcije. Primjer iz dokumentacije tada daje **643,95 KM**.

Zamijeni ulaze za klijentov primjer. Pogon je `DIZEL`, `BENZIN`, `ALTERNATIVNI` ili `ELEKTROMOTOR`; putarina trenutno zahtijeva eksplicitan izbor `UKUPNO` ili `DIJELOVI_60_40`. Za teretna vozila dodaj `--masa=kg --nosivost=kg`; N3 koristi i `--osovine=2|3|4`. Za autobus dodaj `--masa=kg --osovine=2|3|4 --mjesta=broj`. Putničko vozilo koristi `--kw=broj`.

Za novu bazu koristi novu putanju. CLI pokreće Flyway nad bazom, pa postojeća baza ostaje sa svojom verzijom migracija; za testiranje ne dirati poslovnu bazu u `%LOCALAPPDATA%\SinBase\sinbase.db` ili `~/.sinbase/sinbase.db`.

## 4. Uporedi rezultat i zabilježi nalaz

Poredi svaku komponentu i tek onda ukupno. Iznosi CLI-ja su KM sa feningima; uneseni ručni slučaj mora koristiti istu putarina strategiju kao klijentov očekivani obračun. Ako komponenta nedostaje, tarifni red ne postoji ili se iznos razlikuje, sačuvaj samo ID slučaja i ne mijenjaj očekivane golden vrijednosti da bi „prošle“. Prvo potvrdi pravilo/tarifu s klijentom, zatim dodaj odobreni primjer kao golden test.

Trenutno seed nema zaštitu okoline za putnički alternativni pogon LPG/CNG/hibrid. Takav primjer trenutno treba završiti poslovnom greškom; ne tumačiti to kao nulti iznos. Pravilo putarine je SRS-Q1, a tretman oldtajmera SRS-Q3.

## 5. Primjer za ostale testne slučajeve

Teretno N1 dizel:

```bash
./mvnw -f ../pom.xml -pl sinbase-cli exec:java \
  -Dexec.args="--vrsta=TERETNO --pogon=DIZEL --godina=2020 --zapremina=1800 --masa=3500 --nosivost=2500 --kw=75 --razred=6 --putarina=DIJELOVI_60_40 --baza=/tmp/sinbase-manual-test.db"
```

Autobus koristi isti CLI uz `--vrsta=AUTOBUS --masa=... --osovine=... --mjesta=...`; izostavi `--nosivost` i `--kw`. Koristi `--oldtajmer` samo za ručno potvrđen slučaj oldtajmera.

## 6. Čišćenje testne baze

Nakon što zatvoriš CLI, obriši samo namensku privremenu testnu bazu. Na Linuxu:

```bash
rm -f /tmp/sinbase-manual-test.db /tmp/sinbase-manual-test.db-shm /tmp/sinbase-manual-test.db-wal
```

Na Windowsu možeš izabrati posebnu `--baza=C:\Temp\sinbase-manual-test.db` putanju i obrisati samo tu datoteku nakon testiranja.
