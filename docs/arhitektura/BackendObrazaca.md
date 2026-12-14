# Backend modula obrazaca

`sinbase-core` izlaže tri tipizirana DTO-a i `ObrasciService`; servis provjerava obavezna polja i period polise prije poziva `GeneratorPdfObrasca` porta. `sinbase-forms` implementira taj port sa Apache PDFBox-om, učitava originalne PDF šablone i dodaje Unicode tekstualni sloj. `sinbase-cli` izlaže iste podatke za lokalno testiranje bez JavaFX-a.

PDF šabloni su kopije iz `docs/templates/`; fiksni pravni tekst se ne rekonstruiše niti mijenja. PDFBox 3 koristi se jer generisanje teksta preko postojećih PDF stranica zahtijeva pouzdan PDF parser/writer. DejaVu Sans je ugrađen uz licencu zbog Unicode slova č, ć, š, đ i ž i da rezultat ne zavisi od sistemskih fontova.

Potpis podnosioca i radnika/zastupnika ostaje prazan za ručni potpis nakon štampe, u skladu sa papirnim obrascima. Predpopunjavanje iz evidencije nije implementirano jer SRS-Q9 ostavlja otvorenim da li se podaci povlače iz evidencije ili unose ručno. Dostupni su samo EUROS šabloni; drugi osiguravači nemaju dostavljene PDF originale.

CLI primjer (samo testni/dummy podaci, ne stvarni JMBG ili podaci osiguranika):

```bash
./mvnw -f ../pom.xml -pl sinbase-cli exec:java@obrasci \
  -Dexec.mainClass=ba.sinbase.cli.ObrasciCli \
  -Dexec.args="--obrazac=GUBITAK --izlaz=/tmp/demo-izjava.pdf --ime=\"Demo Osoba\" --jmbg=DEMO-ID --adresa=\"Demo adresa\" --broj-polise=DEMO-POLISA --polisa-od=2025-01-01 --polisa-do=2026-01-01 --osiguravatelj=EUROS --vozilo=\"Putnicko demo vozilo\" --sasija=DEMO-SASIJA --reg-broj=DEMO-001 --lk=DEMO-LK"
```

Datumi u CLI-ju se unose ISO formatom `GGGG-MM-DD`. Potpis se dodaje na odštampani obrazac.
