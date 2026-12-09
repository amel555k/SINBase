---
applyTo: "**/db/migration/**/*.sql,docs/arhitektura/*.sql"
---
# SQL and migration rules
- Flyway naming: `V<n>__<opis>.sql`. Until the first installer is delivered to the client, V1 and V2 may be edited; **after delivery never edit an applied migration**, add `V<n+1>`.
- Follow `schema.sql` conventions: STRICT tables, enums as INTEGER + CHECK, dates as ISO text with CHECK, amounts as INTEGER fening, snake_case without diacritics.
- Legal data is seed data in migrations, not Java code. A change in a legal table is a new migration with a comment naming the source document and date.
- Keep `docs/arhitektura/schema.sql` / `seed.sql` identical to the current V1/V2 (or document the difference). Use the `add-flyway-migration` and `add-legal-table` skills.
