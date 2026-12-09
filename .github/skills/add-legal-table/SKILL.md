---
name: add-legal-table
description: Add or correct a legal tariff table (putarina, zastita okoline, AO premium, porez, fixed fees) in the SIN Base seed data. Use when the client sends a new or corrected table.
---

# Add or correct a legal table

Legal numbers exist only in `docs/podaci/Tabele_kalkulator_registracije.txt` (source of truth for transcription) and in the seed migration. Never hard-code them in Java.

1. Add the table to `docs/podaci/Tabele_kalkulator_registracije.txt` first, in the same ASCII format, with the next free table number. Do not renumber existing tables (the SRS refers to them).
2. Decide the shape: reuse an existing table if the structure matches (see `schema.sql` section 4), otherwise add a new table with the conventions from the `add-flyway-migration` skill.
3. Convert values: `12,15 KM` -> `1215` fening; `1.040,10` -> `104010`. Ranges are inclusive on both ends; open-ended top range uses NULL. AO premium sub-groups use "preko X" (lower bound exclusive).
4. Generate seed rows with a script, not by hand, and commit the script's output only. Verify before committing:
   - no gaps or overlaps between consecutive ranges of the same table;
   - for putarina, `dio60 + dio40 = ukupno`;
   - for AO premium, each value equals the P6 value times the class percentage (rounded);
   - row counts match the number of rows in the source table.
5. **Do not silently "fix" suspicious source values.** If a value looks wrong (sums that do not add up, swapped rows), seed what the source says only if the schema allows it,
   otherwise seed the arithmetically consistent value, and write the difference in the seed header comment and in the PR description for the owner to confirm.
6. Add a repository lookup test with boundary values for the new table (lower edge, upper edge, one above, open-ended range).
7. Mention the source document and date in the migration comment.
