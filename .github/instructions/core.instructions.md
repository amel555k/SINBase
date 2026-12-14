---
applyTo: "sinbase-core/**/*.java"
---
# sinbase-core rules
- Pure Java 21. Forbidden imports: `javafx.*`, `java.sql.*`, `org.flywaydb.*`, `org.sqlite.*`, any logging backend (use `System.Logger` if logging is needed).
- Layout: `domain` (records, enums, value objects), `port` (repository and clock-free interfaces), `calc` (price calculator), `fees` and `settings`,
  `evidencija` (customer records), `alerts` (expiry notifications), `forms` (urnik templates and PDF port).
- The calculator is a stateless, side-effect-free function: `RezultatKalkulacije izracunaj(UlazKalkulatora ulaz)`. It reads tariffs only through `TarifeRepository`.
  The result lists every component (`Stavka`: naziv, iznos, izvor/tabela) plus the total, so the UI can show a breakdown (KAL-06).
- Validate input at the service boundary and throw `PoslovnaGreska` with a message key (not a hard-coded Bosnian sentence).
- Undecided rules (SRS chapter 13) are separate strategies or constants, e.g. `PutarinaKolona { UKUPNO, DIO60, DIO40 }`, with `TODO(SRS-Q<n>)`.
- Services take their collaborators and a `Clock` through the constructor. No singletons.
- Every public service method has a unit test using in-memory fake repositories.
