# SIN Base

JavaFX aplikacija za evidenciju stranaka, obračun registracije i izvoz PDF dokumenata.

## Priprema

Potreban je JDK 21 i Maven. Pokrenite komande iz korijena repozitorija.

```sh
mvn -B -ntp -DskipTests install
mkdir -p target/demo target/prazna
```

## Pokretanje s demo bazom

Demo podatke kreirajte jednom za novu bazu. Generator radi samo nad praznom evidencijom.

```sh
mvn -B -ntp -pl sinbase-cli exec:java@demo-podaci "-Dexec.args=--baza=target/demo/sinbase-demo.db"
JAVA_TOOL_OPTIONS="-Dsinbase.db.path=$PWD/target/demo/sinbase-demo.db" mvn -B -ntp -pl SINBase javafx:run
```

## Pokretanje s praznom bazom

Koristite novu putanju. Aplikacija pri prvom pokretanju kreira bazu i učitava početne tarife i postavke. Evidencija ostaje prazna.

```sh
JAVA_TOOL_OPTIONS="-Dsinbase.db.path=$PWD/target/prazna/sinbase.db" mvn -B -ntp -pl SINBase javafx:run
```

U PowerShellu postavite varijablu prije pokretanja. Koristite direktorij demo ili prazne baze po izboru.

```powershell
$env:JAVA_TOOL_OPTIONS = '-Dsinbase.db.path="' + (Join-Path $PWD 'target/demo/sinbase-demo.db') + '"'
mvn -B -ntp -pl SINBase javafx:run
Remove-Item Env:JAVA_TOOL_OPTIONS
```
