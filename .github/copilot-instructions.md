# SIN Base: repository instructions for Copilot

SIN Base is an **offline JavaFX desktop application** for an insurance brokerage ("SIN", Travnik, Bosnia and Herzegovina).
Modules: registration-price calculator, form (urnik) PDF generator, customer records with expiry alerts, settings.
It installs on a single Windows 10 office PC, uses an **embedded SQLite database** and **never talks to the network at runtime**.
The UI language is Bosnian. Domain terms in code are Bosnian ASCII (no diacritics); technical suffixes are English.

## Sources of truth (read before coding, do not contradict)
- `docs/srs/SIN_Base_SRS_v1.1.1.md`: requirements (KAL-*, OBR-*, EVD-*, POS-*, NFR-*), calculator rules, open questions (chapter 13).
- `docs/arhitektura/schema.sql` and `seed.sql`: database schema and legal seed data. The Flyway migrations are copies of them.
- `docs/podaci/Tabele_kalkulator_registracije.txt`: the 21 legal tables as transcribed from client documents.
- `docs/arhitektura/implementacija-plan.md`: architecture, phases and task list.
- `docs/podaci/FiksneNaknade.txt`: current fixed fees (AMK 8/15 KM, technical inspection 91/87/55 KM by drive).

**Precedence for numbers:** `seed.sql`, `Tabele_kalkulator_registracije.txt` and `FiksneNaknade.txt` beat the SRS text. The SRS (v1.1.1) predates the last data changes
(new tables 17-21, three technical-inspection prices, AMK 8 KM, all five insurers in use). If they disagree, follow the data files and mention it in the PR.

## Never invent business rules
Requirements marked **Otvoreno / OTVORENO / Pretpostavka** in the SRS are undecided. For those: implement behind an interface or a
named constant, add `// TODO(SRS-Q<n>)` with the question number, and list the assumption in the PR description. Do not pick a rule silently.
Legal tariff numbers (putarina, zastita okoline, AO premium, fixed fees, tax) live **only in the database seed**, never as literals in Java.

## Architecture (dependencies point inwards)
```
sinbase-app (JavaFX)  ─┐
sinbase-cli (picocli) ─┼─> sinbase-core  (domain, services, ports; pure Java)
sinbase-persistence  ──┘        ^
        (SQLite, Flyway) implements the ports of core
```
- `sinbase-core` must not import JavaFX, JDBC, Flyway or any framework. It defines repository interfaces (ports) in `ba.sinbase.core.port`.
- `sinbase-persistence` implements the ports with plain JDBC (`xerial sqlite-jdbc`) and runs Flyway migrations.
- `sinbase-cli` is a terminal harness over the same services, used for manual testing before the UI exists.
- `sinbase-app` is the JavaFX UI. Controllers are thin; all logic is in core services.
- Base package: `ba.sinbase.<module>`.

## Conventions
- Java 21, Maven multi-module, UTF-8 everywhere.
- **Money is an integer number of fening** (1 KM = 100 fening), wrapped in the `Novac` record. Never `double`/`float`/`BigDecimal` for stored amounts. Format to "12,15 KM" only at the edges.
- **Dates** are `java.time.LocalDate`; in SQLite they are ISO-8601 text `YYYY-MM-DD`. Inject `java.time.Clock`, never call `LocalDate.now()` in services.
- **Enums** are Java enums with a stable integer `kod()` that matches the database CHECK values; map them in one place per module.
- Ranges in legal tables are inclusive on both ends, except AO premium sub-groups where the lower bound is exclusive ("preko X"). See comments in `schema.sql`.
- User-visible strings go to `messages_bs.properties` (UTF-8). Slova č, ć, š, đ, ž must render correctly.
- No new third-party dependency without saying why in the PR description. No network calls at runtime.
- Prefer small immutable records and pure functions in core. No static mutable state.

## Build and test
- Full build: `mvn -B -ntp verify` (must pass before you open a PR).
- One module: `mvn -B -ntp -pl sinbase-core -am test`.
- Core and persistence tests run headless. UI tests are added later and must not be required for core changes.

## Git workflow
- Base branch is `dev`. Branch names: `feature/SIN-<ticket>-short-description` (Copilot's own `copilot/...` branch is fine). Never push to `main` or `dev` directly.
- Commit messages: `SIN-<ticket> feat|fix|test|docs|refactor: summary`.
- One issue = one pull request. Keep PRs small and fill in the PR template.
- Do not edit `docs/podaci/`, `docs/arhitektura/schema.sql` or `docs/arhitektura/seed.sql` unless the issue explicitly says so.

## Definition of done
Acceptance criteria in the issue are met, `mvn -B -ntp verify` passes, new behaviour has tests (golden tests for calculator rules), open questions are marked with `TODO(SRS-Q<n>)`, and any new decision is written in the PR description.
