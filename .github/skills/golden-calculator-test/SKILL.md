---
name: golden-calculator-test
description: Add or extend golden tests for the SIN Base registration price calculator. Use when implementing or changing any calculator component (putarina, zastita okoline, AO premium, porez, fixed fees).
---

# Golden tests for the calculator

A golden test checks the calculator against values that did **not** come from the code under test: real examples from the client or numbers a human computed
from the legal tables. Expected values must never be produced by running the implementation and pasting its output.

## File format
`sinbase-core/src/test/resources/golden/<slug>.json` (one file per case):
```json
{
  "opis": "Putnicko, dizel, 1900 cm3, 75 kW, 12 godina",
  "izvor": "klijent, primjer 3 (ili: izracunato rucno iz tabela 1, 14, 16)",
  "ulaz": { "vrsta": "PUTNICKO", "pogon": "DIZEL", "zapreminaCm3": 1900, "snagaKw": 75, "starostGodina": 12, "bonusMalusRazred": 6 },
  "ocekivano": {
    "putarinaFening": 7500,
    "zastitaOkolineFening": 1650,
    "fiksneFening": 18900,
    "polisaFening": 61400,
    "ukupnoFening": 89450
  }
}
```
(The numbers above only illustrate the format.) Every component and the total are asserted; a failure message must show the component name.

## Steps
1. Add the JSON file(s). Ask the issue author for real client examples if none are provided; if you must compute one by hand, show the calculation in the PR description.
2. Use the shared `GoldenCalculatorTest` (a `@ParameterizedTest` that loads all files in `golden/`). Create it if it does not exist; do not copy-paste it per case.
3. Cover at least: one passenger and one freight case, one case per fuel group, the oldtimer row, a range boundary, and the open-ended top range.
4. Cases that depend on an open SRS question (chapter 13) are tagged `"otvoreno": "Q<n>"` and are skipped until the question is answered.
