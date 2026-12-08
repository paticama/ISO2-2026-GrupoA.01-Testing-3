package iso2.irrigation.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalTime;

import static iso2.irrigation.domain.IrrigationAction.CRITICAL_WATERING;
import static iso2.irrigation.domain.IrrigationAction.DO_NOT_WATER;
import static iso2.irrigation.domain.IrrigationAction.EMERGENCY_DRAINAGE;
import static iso2.irrigation.domain.IrrigationAction.HEAVY_WATERING;
import static iso2.irrigation.domain.IrrigationAction.LIGHT_WATERING;
import static iso2.irrigation.domain.IrrigationAction.NO_ACTION;
import static iso2.irrigation.domain.IrrigationAction.POSTPONE_WATERING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for TU2: {@link IrrigationAdvisor#recommend(SensorReading)}
 * and {@link IrrigationAction}.
 *
 * <p>Implements every test case of Pair 1's Step 2 design document
 * ({@code ISO2-2026-GrupoA01-Testing-P3}): Section 4 (EG1-EG6),
 * Section 6 (Each-Use TC-TU2-01..17), Section 7 (Pairwise PW2-001..161),
 * Section 8 (Decision Coverage DC-05..12), and Section 9 (MC/DC MC-01..15).
 */
@DisplayName("TU2 - IrrigationAdvisor.recommend")
class IrrigationAdvisorTest {

    private final IrrigationAdvisor advisor = new IrrigationAdvisor();

    private IrrigationAction recommend(double m, double t, boolean r, String time) {
        return advisor.recommend(new SensorReading(m, t, r, LocalTime.parse(time)));
    }

    private static IrrigationAction mapAction(String code) {
        return switch (code.trim()) {
            case "ED" -> EMERGENCY_DRAINAGE;
            case "CW" -> CRITICAL_WATERING;
            case "PW" -> POSTPONE_WATERING;
            case "HW" -> HEAVY_WATERING;
            case "LW" -> LIGHT_WATERING;
            case "DNW" -> DO_NOT_WATER;
            case "NA" -> NO_ACTION;
            default -> throw new IllegalArgumentException("Unknown action code: " + code);
        };
    }

    @Test
    @DisplayName("Every IrrigationAction enum value has a non-empty description")
    void allActionsHaveDescriptions() {
        for (IrrigationAction action : IrrigationAction.values()) {
            assertNotNull(action.getDescription());
            assertFalse(action.getDescription().isBlank());
        }
    }

    @Nested
    @DisplayName("Section 4 - Error Guessing on Suspicious Combinations (EG1-EG6)")
    class ErrorGuessingCombinations {

        @Test
        @DisplayName("EG1: m=80, t=-10, time=14:00 -> ED wins over peak hours")
        void eg1() {
            assertEquals(EMERGENCY_DRAINAGE, recommend(80.0, -10.0, false, "14:00"));
        }

        @Test
        @DisplayName("EG2: m=5, r=true, time=14:00 -> CW even with rain forecast")
        void eg2() {
            assertEquals(CRITICAL_WATERING, recommend(5.0, 15.0, true, "14:00"));
        }

        @Test
        @DisplayName("EG3: m=30, r=true, time=14:00 -> DNW not turned into PW")
        void eg3() {
            assertEquals(DO_NOT_WATER, recommend(30.0, 35.0, true, "14:00"));
        }

        @Test
        @DisplayName("EG4: m=5, t=35, r=false, time=08:00 -> HW outside peak hours")
        void eg4() {
            assertEquals(HEAVY_WATERING, recommend(5.0, 35.0, false, "08:00"));
        }

        @Test
        @DisplayName("EG5: m=5, t=15, r=false, time=08:00 -> NA when not hot outside peak")
        void eg5() {
            assertEquals(NO_ACTION, recommend(5.0, 15.0, false, "08:00"));
        }

        @Test
        @DisplayName("EG6: m=40, t=35, r=true -> NA (40 is not < 40 and rain prevents LW)")
        void eg6() {
            assertEquals(NO_ACTION, recommend(40.0, 35.0, true, "08:00"));
        }
    }

    @Nested
    @DisplayName("Section 6 - Each-Use (TC-TU2-01 to TC-TU2-17)")
    class EachUseTests {

        @Test
        @DisplayName("TC-TU2-01: recommend(null) -> IAE")
        void tcTu201NullReading() {
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> advisor.recommend(null));
            assertEquals("Reading must not be null", ex.getMessage());
        }

        @ParameterizedTest(name = "{0}: recommend({1}, {2}, {3}, {4}) -> {5}")
        @CsvSource({
                "TC-TU2-02, 0,     -10,  true,  08:00,    DNW",
                "TC-TU2-03, 5,     -50,  true,  16:00,    CW",
                "TC-TU2-04, 9.9,   5,    true,  14:00,    CW",
                "TC-TU2-05, 10,    25.1, false, 12:00,    PW",
                "TC-TU2-06, 15,    25.1, false, 16:00:01, HW",
                "TC-TU2-07, 19.9,  60,   true,  20:00,    DNW",
                "TC-TU2-08, 20,    35,   false, 20:00,    LW",
                "TC-TU2-09, 30,    25,   true,  00:00,    DNW",
                "TC-TU2-10, 39.9,  60,   true,  16:00:01, DNW",
                "TC-TU2-11, 40,    15,   false, 11:59,    NA",
                "TC-TU2-12, 40.1,  25,   false, 08:00,    NA",
                "TC-TU2-13, 50,    35,   true,  23:59,    NA",
                "TC-TU2-14, 60,    -50,  false, 16:01,    NA",
                "TC-TU2-15, 60.1,  -10,  false, 11:59,    ED",
                "TC-TU2-16, 80,    4.9,  true,  16:01,    ED",
                "TC-TU2-17, 100,   4.9,  false, 16:00,    ED"
        })
        void eachUse(String id, double m, double t, boolean r, String time, String expected) {
            assertEquals(mapAction(expected), recommend(m, t, r, time));
        }
    }

    @Nested
    @DisplayName("Section 7 - Pairwise Coverage (PW2-001 to PW2-161)")
    class PairwiseTests {

        @Test
        @DisplayName("PW2-001: recommend(null) -> IAE")
        void pw2001NullReading() {
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> advisor.recommend(null));
            assertEquals("Reading must not be null", ex.getMessage());
        }

        @ParameterizedTest(name = "PW2-{0}: recommend({1}, {2}, {3}, {4}) -> {5}")
        @CsvSource({
                "002, 0,    15,   true,  00:00,    DNW",
                "003, 0,    25.1, false, 08:00,    HW",
                "004, 0,    60,   false, 11:59,    HW",
                "005, 0,    35,   true,  12:00,    CW",
                "006, 0,    25,   false, 14:00,    CW",
                "007, 0,    -50,  false, 16:00,    CW",
                "008, 0,    4.9,  true,  16:00:01, DNW",
                "009, 0,    -10,  true,  16:01,    DNW",
                "010, 0,    5,    false, 20:00,    NA",
                "011, 0,    4.9,  false, 23:59,    NA",
                "012, 5,    -10,  false, 00:00,    NA",
                "013, 5,    5,    true,  08:00,    DNW",
                "014, 5,    25,   true,  11:59,    DNW",
                "015, 5,    4.9,  false, 12:00,    CW",
                "016, 5,    35,   false, 14:00,    CW",
                "017, 5,    60,   true,  16:00,    CW",
                "018, 5,    -50,  false, 16:00:01, NA",
                "019, 5,    15,   false, 16:01,    NA",
                "020, 5,    25.1, true,  20:00,    DNW",
                "021, 5,    15,   true,  23:59,    DNW",
                "022, 9.9,  25,   false, 00:00,    NA",
                "023, 9.9,  4.9,  true,  08:00,    DNW",
                "024, 9.9,  -10,  true,  11:59,    DNW",
                "025, 9.9,  25.1, false, 12:00,    CW",
                "026, 9.9,  5,    true,  14:00,    CW",
                "027, 9.9,  15,   false, 16:00,    CW",
                "028, 9.9,  35,   false, 16:00:01, HW",
                "029, 9.9,  60,   false, 16:01,    HW",
                "030, 9.9,  -50,  true,  20:00,    DNW",
                "031, 9.9,  -10,  false, 23:59,    NA",
                "032, 10,   -50,  false, 00:00,    NA",
                "033, 10,   -10,  true,  08:00,    DNW",
                "034, 10,   5,    false, 11:59,    NA",
                "035, 10,   15,   false, 12:00,    NA",
                "036, 10,   4.9,  false, 14:00,    NA",
                "037, 10,   25,   true,  16:00,    DNW",
                "038, 10,   60,   false, 16:00:01, HW",
                "039, 10,   35,   false, 16:01,    HW",
                "040, 10,   4.9,  false, 20:00,    NA",
                "041, 10,   25.1, true,  23:59,    DNW",
                "042, 15,   5,    true,  00:00,    DNW",
                "043, 15,   15,   false, 08:00,    NA",
                "044, 15,   35,   false, 11:59,    HW",
                "045, 15,   25,   false, 12:00,    NA",
                "046, 15,   -50,  false, 14:00,    NA",
                "047, 15,   4.9,  true,  16:00,    DNW",
                "048, 15,   25.1, false, 16:00:01, HW",
                "049, 15,   -10,  true,  16:01,    DNW",
                "050, 15,   60,   false, 20:00,    HW",
                "051, 15,   25,   false, 23:59,    NA",
                "052, 19.9, 4.9,  false, 00:00,    NA",
                "053, 19.9, 35,   true,  08:00,    DNW",
                "054, 19.9, 15,   true,  11:59,    DNW",
                "055, 19.9, -50,  true,  12:00,    DNW",
                "056, 19.9, 60,   false, 14:00,    PW",
                "057, 19.9, 25.1, true,  16:00,    DNW",
                "058, 19.9, 25,   true,  16:00:01, DNW",
                "059, 19.9, 5,    true,  16:01,    DNW",
                "060, 19.9, -10,  true,  20:00,    DNW",
                "061, 19.9, 35,   false, 23:59,    HW",
                "062, 20,   35,   true,  00:00,    DNW",
                "063, 20,   25,   false, 08:00,    NA",
                "064, 20,   4.9,  true,  11:59,    DNW",
                "065, 20,   60,   true,  12:00,    DNW",
                "066, 20,   15,   true,  14:00,    DNW",
                "067, 20,   -10,  false, 16:00,    NA",
                "068, 20,   5,    true,  16:00:01, DNW",
                "069, 20,   25.1, false, 16:01,    LW",
                "070, 20,   15,   true,  20:00,    DNW",
                "071, 20,   -50,  true,  23:59,    DNW",
                "072, 30,   60,   false, 00:00,    LW",
                "073, 30,   -50,  true,  08:00,    DNW",
                "074, 30,   25.1, false, 11:59,    LW",
                "075, 30,   5,    false, 12:00,    NA",
                "076, 30,   -10,  true,  14:00,    DNW",
                "077, 30,   35,   true,  16:00,    DNW",
                "078, 30,   15,   true,  16:00:01, DNW",
                "079, 30,   25,   false, 16:01,    NA",
                "080, 30,   35,   true,  20:00,    DNW",
                "081, 30,   4.9,  false, 23:59,    NA",
                "082, 39.9, 25.1, false, 00:00,    LW",
                "083, 39.9, 60,   true,  08:00,    DNW",
                "084, 39.9, -50,  false, 11:59,    NA",
                "085, 39.9, -10,  true,  12:00,    DNW",
                "086, 39.9, 4.9,  false, 14:00,    NA",
                "087, 39.9, 5,    true,  16:00,    DNW",
                "088, 39.9, 35,   false, 16:00:01, LW",
                "089, 39.9, 15,   true,  16:01,    DNW",
                "090, 39.9, 25,   false, 20:00,    NA",
                "091, 39.9, 60,   false, 23:59,    LW",
                "092, 40,   35,   false, 00:00,    LW",
                "093, 40,   -10,  true,  08:00,    NA",
                "094, 40,   25,   true,  11:59,    NA",
                "095, 40,   60,   false, 12:00,    PW",
                "096, 40,   25.1, false, 14:00,    PW",
                "097, 40,   5,    false, 16:00,    NA",
                "098, 40,   -50,  false, 16:00:01, NA",
                "099, 40,   4.9,  true,  16:01,    NA",
                "100, 40,   15,   true,  20:00,    NA",
                "101, 40,   5,    false, 23:59,    NA",
                "102, 40.1, 25,   false, 00:00,    NA",
                "103, 40.1, 25.1, true,  08:00,    NA",
                "104, 40.1, -10,  true,  11:59,    NA",
                "105, 40.1, 5,    true,  12:00,    NA",
                "106, 40.1, 15,   false, 14:00,    NA",
                "107, 40.1, -50,  true,  16:00,    NA",
                "108, 40.1, 35,   false, 16:00:01, NA",
                "109, 40.1, 60,   true,  16:01,    NA",
                "110, 40.1, 4.9,  false, 20:00,    NA",
                "111, 40.1, 15,   true,  23:59,    NA",
                "112, 50,   4.9,  false, 00:00,    NA",
                "113, 50,   -10,  true,  08:00,    NA",
                "114, 50,   35,   false, 11:59,    NA",
                "115, 50,   5,    false, 12:00,    NA",
                "116, 50,   25,   true,  14:00,    NA",
                "117, 50,   60,   false, 16:00,    NA",
                "118, 50,   -10,  false, 16:00:01, NA",
                "119, 50,   -50,  false, 16:01,    NA",
                "120, 50,   15,   false, 20:00,    NA",
                "121, 50,   25.1, false, 23:59,    NA",
                "122, 60,   -50,  true,  00:00,    NA",
                "123, 60,   15,   false, 08:00,    NA",
                "124, 60,   35,   false, 11:59,    NA",
                "125, 60,   25.1, false, 12:00,    NA",
                "126, 60,   5,    false, 14:00,    NA",
                "127, 60,   25,   false, 16:00,    NA",
                "128, 60,   4.9,  true,  16:00:01, NA",
                "129, 60,   60,   false, 16:01,    NA",
                "130, 60,   -10,  false, 20:00,    NA",
                "131, 60,   -50,  false, 23:59,    NA",
                "132, 60.1, -50,  false, 00:00,    ED",
                "133, 60.1, 60,   true,  08:00,    NA",
                "134, 60.1, 5,    false, 11:59,    NA",
                "135, 60.1, 4.9,  true,  12:00,    ED",
                "136, 60.1, 15,   true,  14:00,    NA",
                "137, 60.1, 25,   false, 16:00,    NA",
                "138, 60.1, 35,   true,  16:00:01, NA",
                "139, 60.1, 25.1, false, 16:01,    NA",
                "140, 60.1, -10,  true,  20:00,    ED",
                "141, 60.1, 4.9,  true,  23:59,    ED",
                "142, 80,   25.1, false, 00:00,    NA",
                "143, 80,   25,   true,  08:00,    NA",
                "144, 80,   -10,  false, 11:59,    ED",
                "145, 80,   -50,  false, 12:00,    ED",
                "146, 80,   35,   true,  14:00,    NA",
                "147, 80,   15,   false, 16:00,    NA",
                "148, 80,   4.9,  true,  16:00:01, ED",
                "149, 80,   60,   true,  16:01,    NA",
                "150, 80,   5,    false, 20:00,    NA",
                "151, 80,   60,   false, 23:59,    NA",
                "152, 100,  35,   true,  00:00,    NA",
                "153, 100,  60,   false, 08:00,    NA",
                "154, 100,  25,   false, 11:59,    NA",
                "155, 100,  25.1, false, 12:00,    NA",
                "156, 100,  4.9,  false, 14:00,    ED",
                "157, 100,  15,   true,  16:00,    NA",
                "158, 100,  -10,  true,  16:00:01, ED",
                "159, 100,  5,    true,  16:01,    NA",
                "160, 100,  -50,  false, 20:00,    ED",
                "161, 100,  25.1, false, 23:59,    NA"
        })
        void pairwise(String id, double m, double t, boolean r, String time, String expected) {
            assertEquals(mapAction(expected), recommend(m, t, r, time));
        }
    }

    @Nested
    @DisplayName("Section 8 - Decision Coverage (DC-05 to DC-12)")
    class DecisionCoverageTests {

        @Test
        @DisplayName("DC-05: recommend(null) -> IAE (D1 = T)")
        void dc05NullReading() {
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> advisor.recommend(null));
            assertEquals("Reading must not be null", ex.getMessage());
        }

        @ParameterizedTest(name = "{0}: recommend({1}, {2}, {3}, {4}) -> {5}")
        @CsvSource({
                "DC-06, 80, -10, false, 14:00, ED",
                "DC-07, 5,  20,  false, 14:00, CW",
                "DC-08, 15, 35,  false, 14:00, PW",
                "DC-09, 30, 20,  true,  14:00, DNW",
                "DC-10, 30, 35,  false, 08:00, LW",
                "DC-11, 50, 35,  false, 08:00, NA",
                "DC-12, 50, 20,  false, 08:00, NA"
        })
        void decisionCoverage(String id, double m, double t, boolean r, String time, String expected) {
            assertEquals(mapAction(expected), recommend(m, t, r, time));
        }
    }

    @Nested
    @DisplayName("Section 9 - MC/DC Coverage (MC-01 to MC-15 for D2, D9, D4, D5, D6)")
    class McdcTests {

        @ParameterizedTest(name = "{0}: recommend({1}, {2}, {3}, {4}) -> {5}")
        @CsvSource({
                // D2: m > 60 && t < 5
                "MC-01, 80, -10, false, 08:00, ED",
                "MC-02, 50, -10, false, 08:00, NA",
                "MC-03, 80,  20, false, 08:00, NA",
                // D9: !time.isBefore(12:00) && !time.isAfter(16:00)
                "MC-04, 15,  35, false, 14:00, PW",
                "MC-05, 15,  35, false, 08:00, HW",
                "MC-06, 15,  35, false, 20:00, HW",
                // D4: st == HW || st == LW (peak)
                "MC-07, 15,  35, false, 14:00, PW",
                "MC-08, 30,  35, false, 14:00, PW",
                "MC-09, 50,  35, false, 14:00, NA",
                // D5: m < 40 && r
                "MC-10, 30,  20, true,  08:00, DNW",
                "MC-11, 50,  20, true,  08:00, NA",
                "MC-12, 30,  20, false, 08:00, NA",
                // D6: t > 25 && !r (m = 40 so D5 is false)
                "MC-13, 40,  35, false, 08:00, LW",
                "MC-14, 40,  20, false, 08:00, NA",
                "MC-15, 40,  35, true,  08:00, NA"
        })
        void mcdc(String id, double m, double t, boolean r, String time, String expected) {
            assertEquals(mapAction(expected), recommend(m, t, r, time));
        }
    }
}
