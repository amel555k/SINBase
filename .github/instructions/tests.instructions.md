---
applyTo: "**/src/test/**"
---
# Test rules
- JUnit 5 + AssertJ. `@DisplayName` may be in Bosnian. Tests are deterministic: fixed `Clock`, no network, no real time, no random.
- Calculator tests are **golden tests**: input and expected components come from `src/test/resources/golden/*.json` (client examples or values computed by hand from the legal tables). **Never copy expected values from the code's own output.** Use the `golden-calculator-test` skill.
- Boundary cases are mandatory for range lookups: lower edge, upper edge, one above the upper edge, and the open-ended last range.
- Alert tests cover: exactly N days, expires today, already expired, threshold changed in settings.
- Persistence tests run real Flyway migrations on a temp file and verify constraints reject bad data (invalid enum code, bad date, duplicate `broj_polise`).
