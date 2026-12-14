---
applyTo: "sinbase-persistence/**"
---
# sinbase-persistence rules
- Plain JDBC only: `PreparedStatement`, try-with-resources, no string-concatenated SQL. No ORM.
- Open every connection with foreign keys on (`jdbc:sqlite:<path>?foreign_keys=on`). Use `STRICT` tables as in `schema.sql`.
- Flyway runs on startup from `classpath:db/migration`. `V1__sema.sql` and `V2__seed_zakonski_podaci.sql` are copies of `docs/arhitektura/schema.sql` and `seed.sql`; keep them identical.
- Money columns end in `_fening` (INTEGER). Dates are ISO text. Enum columns are INTEGER codes; convert with the enum's `kod()` in one mapper class.
- Writes that belong together run in one transaction (`UnitOfWork`). A failed save must leave the database unchanged.
- Run `PRAGMA integrity_check` on startup and expose the result; implement backup with `VACUUM INTO` into the backups folder with rotation.
- Database file lives in `%LOCALAPPDATA%\SinBase\sinbase.db` (use `user.home`-based fallback on Linux for development). Path is injectable for tests.
- Integration tests use a temporary database file (`@TempDir`) and run the real migrations.
