# ISO2-2026-GrupoA.01-Testing-P3

Step 1 (implementation, Pair 3) – Problem 3: greenhouse irrigation recommendations.
Testing problem 3: Alba & Rafael

## Run

```bash
mvn package
java -cp target/classes iso2.irrigation.Main
```

Inputs: soil moisture (%), temperature (C), rain forecast in next 24h (y/n), time (HH:mm).

## Structure (for the testing pairs)

| Class | Role |
|-------|------|
| `domain.IrrigationAdvisor` | Business rules. Method under test: `IrrigationAction recommend(SensorReading)` |
| `domain.SensorReading` | Immutable input. Constructor validates: moisture 0..100, temperature -50..60, time not null (`IllegalArgumentException`) |
| `domain.IrrigationAction` | Enum with the possible results |
| `ui.ConsoleApp` | Console I/O only (reader/stream injected, testable). No logic |
| `Main` | Entry point |

Tests go in `src/test/java/iso2/irrigation` (JUnit 5). Surefire and JaCoCo are already configured: `mvn test` generates `target/site/jacoco/index.html`.

## Assumptions (ambiguities in the statement)

- "Imminent rain" = "rain forecast in next 24h" (one boolean).
- "below/under" is strict (`<`), "exceeds/above" is strict (`>`), "between 20% and 40%" includes both limits.
- Peak hours are 12:00 to 16:00, both included.
- Rule priority:
  1. Emergency Drainage (moisture > 60 and temperature < 5).
  2. Peak hours: moisture < 10 -> Critical Watering (even with rain forecast); otherwise Heavy/Light Watering becomes "Postpone Watering".
  3. Normal rules: moisture < 40 and rain -> Do Not Water; temperature > 25, no rain and moisture < 20 -> Heavy; 20..40 -> Light.
- If no rule applies: `NO_ACTION`.

## Step 3 - JUnit tests (Pair 2)

Step 3 (JUnit 5 implementation, Surefire & JaCoCo) was done by Pair 2: Åsta Emilie Bergum & Victoria Rodríguez Álamo on branch `hotfix/junit-tests` (created from `develop`), implementing every test case of Pair 1's Step 2 design document (`ISO2-2026-GrupoA01-Testing-P3`).

| Test class | Target unit | Tests | Design sections covered |
|---|---|---:|---|
| `domain/SensorReadingTest.java` | **TU1** (`SensorReading`) | 76 | Sec. 6 (`TC-TU1-01..16`), Sec. 7 (`PW1-01..48`), Sec. 8 (`DC-01..04`), Sec. 9 (`MC-16..22` + validation order) |
| `domain/IrrigationAdvisorTest.java` | **TU2** (`IrrigationAdvisor`, `IrrigationAction`) | 208 | Sec. 4 (`EG1`–`EG6`), Sec. 6 (`TC-TU2-01..17`), Sec. 7 (`PW2-001..161`), Sec. 8 (`DC-05..12`), Sec. 9 (`MC-01..15`), enum descriptions |
| `ui/ConsoleAppTest.java` | `ConsoleApp` (UI) | 13 | Injected `BufferedReader` / `PrintStream`: valid inputs, comma decimals (`25,5`), `y`/`yes`/`n`/`no`, invalid formats, domain errors, EOF |

**Results (`mvn test`):** **297 tests run, 0 failures, 0 errors**.  
**JaCoCo coverage:** **94.7%** instructions (`373/394`), **100%** branches (`54/54`), **95.7%** lines (`89/93`), and **100%** coverage across all domain and UI classes (only `Main.main` remains uncovered as entry-point wiring).

