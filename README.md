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

Step 3 (JUnit 5 implementation, Surefire & JaCoCo) was done by Pair 2: Åsta Emilie Bergym & Victoria Rodríguez Álamo on branch `hotfix/junit-tests` (created from `develop`), following the Step 2 test case design by Pair 1 (`ISO2-2026-GrupoA01-Testing-P3`).

| Test class | Target unit | Tests | Techniques covered |
|---|---|---:|---|
| `domain/SensorReadingTest.java` | **TU1** (`SensorReading`) | 30 | EC, BVA, EG (`NaN`, `±Infinity`, `null`, validation order), Each-Use, Decision Coverage & MC/DC (`D10`–`D12`) |
| `domain/IrrigationAdvisorTest.java` | **TU2** (`IrrigationAdvisor`, `IrrigationAction`) | 64 | Each-Use (all final values of `m`, `t`, `r`, `time`), Error Guessing (`EG1`–`EG6`), Pairwise interactions, Decision Coverage (`D1`–`D9`), MC/DC (`D1`, `D4`, `D5`, `D6`, `D9`) |
| `ui/ConsoleAppTest.java` | `ConsoleApp` (UI) | 13 | Injected `BufferedReader` / `PrintStream`: valid inputs, comma decimals (`25,5`), `y`/`yes`/`n`/`no`, invalid formats, domain errors, EOF |

**Results (`mvn clean test`):** **107 tests run, 0 failures, 0 errors**.  
**JaCoCo coverage:** **94.7%** instructions (`373/394`), **100%** branches (`54/54`), **95.7%** lines (`89/93`), and **100%** coverage across all domain and UI classes (only `Main.main` remains uncovered as entry-point wiring).

