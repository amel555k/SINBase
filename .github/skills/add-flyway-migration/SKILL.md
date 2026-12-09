---
name: add-flyway-migration
description: Add or change a database migration for SIN Base (SQLite + Flyway). Use when a task needs a schema change, a new table, or a change to seeded legal data.
---

# Add a Flyway migration

1. Open `docs/arhitektura/schema.sql` and read the CONVENTIONS header (STRICT tables, enums as INTEGER + CHECK, ISO dates, amounts in fening).
2. Decide the file: before the first client delivery edit `V1__sema.sql` / `V2__seed_zakonski_podaci.sql`; afterwards create `V<next>__<opis>.sql`
   in `sinbase-persistence/src/main/resources/db/migration/` (never edit an applied migration).
3. Write SQL that matches the conventions. Name constraints by meaning, add comments saying what the column holds and which SRS requirement or table it serves.
4. Keep `docs/arhitektura/schema.sql` and `seed.sql` in sync with the migrations (identical content, or a documented diff).
5. Add or update a persistence test that runs the real migrations on a temp file and checks: `PRAGMA integrity_check` is `ok`, `PRAGMA foreign_key_check` is empty,
   and a bad row (wrong enum code, bad date, duplicate key) is rejected.
6. If the change affects the Java mapping, update the enum/mapper in one place and its test.
7. In the PR description list: what changed, why, which SRS item, and whether existing data needs migrating.
