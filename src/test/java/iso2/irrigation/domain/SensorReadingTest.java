package iso2.irrigation.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for TU1: {@link SensorReading} constructor and getters.
 *
 * <p>Implements every test case of Pair 1's Step 2 design document
 * ({@code ISO2-2026-GrupoA01-Testing-P3}): Section 6 (Each-Use TC-TU1-01..16),
 * Section 7 (Pairwise 01..48), Section 8 (Decision Coverage DC-01..04),
 * and Section 9 (MC/DC MC-16..22).
 */
@DisplayName("TU1 - SensorReading constructor")
class SensorReadingTest {

    private static final String ERR_M = "Soil moisture must be between 0 and 100 (%)";
    private static final String ERR_T = "Temperature must be between -50 and 60 (C)";
    private static final String ERR_TIME = "Time must not be null";

    private static double parseDouble(String raw) {
        return switch (raw.trim()) {
            case "NaN" -> Double.NaN;
            case "+Infinity", "Infinity" -> Double.POSITIVE_INFINITY;
            case "-Infinity" -> Double.NEGATIVE_INFINITY;
            default -> Double.parseDouble(raw.trim());
        };
    }

    private static LocalTime parseTime(String raw) {
        String s = raw.trim();
        return "null".equals(s) ? null : LocalTime.parse(s);
    }

    private static void assertCase(String mRaw, String tRaw, boolean r, String timeRaw, String expected) {
        double m = parseDouble(mRaw);
        double t = parseDouble(tRaw);
        LocalTime time = parseTime(timeRaw);
        switch (expected.trim()) {
            case "valid" -> {
                SensorReading reading = new SensorReading(m, t, r, time);
                assertEquals(m, reading.getSoilMoisture());
                assertEquals(t, reading.getTemperature());
                assertEquals(r, reading.isRainForecast());
                assertEquals(time, reading.getTime());
            }
            case "IAE_M" -> {
                IllegalArgumentException ex = assertThrows(
                        IllegalArgumentException.class,
                        () -> new SensorReading(m, t, r, time));
                assertEquals(ERR_M, ex.getMessage());
            }
            case "IAE_T" -> {
                IllegalArgumentException ex = assertThrows(
                        IllegalArgumentException.class,
                        () -> new SensorReading(m, t, r, time));
                assertEquals(ERR_T, ex.getMessage());
            }
            case "IAE_TIME" -> {
                IllegalArgumentException ex = assertThrows(
                        IllegalArgumentException.class,
                        () -> new SensorReading(m, t, r, time));
                assertEquals(ERR_TIME, ex.getMessage());
            }
            default -> throw new IllegalArgumentException("Unknown expected outcome: " + expected);
        }
    }

    @Nested
    @DisplayName("Section 6 - Each-Use (TC-TU1-01 to TC-TU1-16)")
    class EachUseTests {

        @ParameterizedTest(name = "{0}: SensorReading({1}, {2}, {3}, {4}) -> {5}")
        @CsvSource({
                "TC-TU1-01, 0,         -50,       true,  00:00, valid",
                "TC-TU1-02, 50,        20,        false, 08:00, valid",
                "TC-TU1-03, 100,       60,        true,  23:59, valid",
                "TC-TU1-04, -5,        20,        false, 08:00, IAE_M",
                "TC-TU1-05, -0.1,      20,        false, 08:00, IAE_M",
                "TC-TU1-06, 100.1,     20,        false, 08:00, IAE_M",
                "TC-TU1-07, 150,       20,        false, 08:00, IAE_M",
                "TC-TU1-08, NaN,       20,        false, 08:00, IAE_M",
                "TC-TU1-09, +Infinity, 20,        false, 08:00, IAE_M",
                "TC-TU1-10, 50,        -60,       false, 08:00, IAE_T",
                "TC-TU1-11, 50,        -50.1,     false, 08:00, IAE_T",
                "TC-TU1-12, 50,        60.1,      false, 08:00, IAE_T",
                "TC-TU1-13, 50,        70,        false, 08:00, IAE_T",
                "TC-TU1-14, 50,        NaN,       false, 08:00, IAE_T",
                "TC-TU1-15, 50,        -Infinity, false, 08:00, IAE_T",
                "TC-TU1-16, 50,        20,        false, null,  IAE_TIME"
        })
        void eachUse(String id, String m, String t, boolean r, String time, String expected) {
            assertCase(m, t, r, time, expected);
        }
    }

    @Nested
    @DisplayName("Section 7 - Pairwise Coverage (PW1-01 to PW1-48)")
    class PairwiseTests {

        @ParameterizedTest(name = "PW1-{0}: SensorReading({1}, {2}, {3}, {4}) -> {5}")
        @CsvSource({
                "01, 0,         -50,       true,  00:00, valid",
                "02, 0,         20,        false, 08:00, valid",
                "03, 0,         60,        true,  23:59, valid",
                "04, 50,        -50,       false, 08:00, valid",
                "05, 50,        20,        true,  23:59, valid",
                "06, 50,        60,        false, 00:00, valid",
                "07, 100,       -50,       false, 23:59, valid",
                "08, 100,       20,        true,  00:00, valid",
                "09, 100,       60,        true,  08:00, valid",
                "10, -5,        -50,       true,  00:00, IAE_M",
                "11, -5,        20,        false, 08:00, IAE_M",
                "12, -5,        60,        true,  23:59, IAE_M",
                "13, -0.1,      20,        false, 08:00, IAE_M",
                "14, -0.1,      60,        true,  23:59, IAE_M",
                "15, -0.1,      -50,       false, 00:00, IAE_M",
                "16, 100.1,     60,        true,  23:59, IAE_M",
                "17, 100.1,     -50,       false, 00:00, IAE_M",
                "18, 100.1,     20,        true,  08:00, IAE_M",
                "19, 150,       -50,       false, 00:00, IAE_M",
                "20, 150,       20,        true,  08:00, IAE_M",
                "21, 150,       60,        false, 23:59, IAE_M",
                "22, NaN,       20,        true,  08:00, IAE_M",
                "23, NaN,       60,        false, 23:59, IAE_M",
                "24, NaN,       -50,       true,  00:00, IAE_M",
                "25, +Infinity, 60,        false, 23:59, IAE_M",
                "26, +Infinity, -50,       true,  00:00, IAE_M",
                "27, +Infinity, 20,        false, 08:00, IAE_M",
                "28, 0,         -60,       true,  00:00, IAE_T",
                "29, 50,        -60,       false, 08:00, IAE_T",
                "30, 100,       -60,       true,  23:59, IAE_T",
                "31, 50,        -50.1,     false, 08:00, IAE_T",
                "32, 100,       -50.1,     true,  23:59, IAE_T",
                "33, 0,         -50.1,     false, 00:00, IAE_T",
                "34, 100,       60.1,      true,  23:59, IAE_T",
                "35, 0,         60.1,      false, 00:00, IAE_T",
                "36, 50,        60.1,      true,  08:00, IAE_T",
                "37, 0,         70,        false, 00:00, IAE_T",
                "38, 50,        70,        true,  08:00, IAE_T",
                "39, 100,       70,        false, 23:59, IAE_T",
                "40, 50,        NaN,       true,  08:00, IAE_T",
                "41, 100,       NaN,       false, 23:59, IAE_T",
                "42, 0,         NaN,       true,  00:00, IAE_T",
                "43, 100,       -Infinity, false, 23:59, IAE_T",
                "44, 0,         -Infinity, true,  00:00, IAE_T",
                "45, 50,        -Infinity, false, 08:00, IAE_T",
                "46, 0,         -50,       true,  null,  IAE_TIME",
                "47, 50,        20,        false, null,  IAE_TIME",
                "48, 100,       60,        true,  null,  IAE_TIME"
        })
        void pairwise(String id, String m, String t, boolean r, String time, String expected) {
            assertCase(m, t, r, time, expected);
        }
    }

    @Nested
    @DisplayName("Section 8 - Decision Coverage (DC-01 to DC-04)")
    class DecisionCoverageTests {

        @ParameterizedTest(name = "{0}: SensorReading({1}, {2}, {3}, {4}) -> {5}")
        @CsvSource({
                "DC-01, -5, 20, false, 08:00, IAE_M",
                "DC-02, 50, 70, false, 08:00, IAE_T",
                "DC-03, 50, 20, false, null,  IAE_TIME",
                "DC-04, 50, 20, false, 08:00, valid"
        })
        void decisionCoverage(String id, String m, String t, boolean r, String time, String expected) {
            assertCase(m, t, r, time, expected);
        }
    }

    @Nested
    @DisplayName("Section 9 - MC/DC Coverage (MC-16 to MC-22 for D10 & D11)")
    class McdcTests {

        @ParameterizedTest(name = "{0}: SensorReading({1}, {2}, {3}, {4}) -> {5}")
        @CsvSource({
                "MC-16, 50,    20,    false, 08:00, valid",
                "MC-17, NaN,   20,    false, 08:00, IAE_M",
                "MC-18, -0.1,  20,    false, 08:00, IAE_M",
                "MC-19, 100.1, 20,    false, 08:00, IAE_M",
                "MC-20, 50,    NaN,   false, 08:00, IAE_T",
                "MC-21, 50,    -50.1, false, 08:00, IAE_T",
                "MC-22, 50,    60.1,  false, 08:00, IAE_T"
        })
        void mcdc(String id, String m, String t, boolean r, String time, String expected) {
            assertCase(m, t, r, time, expected);
        }

        @Test
        @DisplayName("Validation order: moisture checked before temperature and time")
        void validationOrder() {
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> new SensorReading(-5.0, 70.0, false, null));
            assertEquals(ERR_M, ex.getMessage());
        }
    }
}
