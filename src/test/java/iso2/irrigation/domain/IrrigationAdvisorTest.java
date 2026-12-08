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
 * <p>Covers Each-Use (Section 4.2 final values), Error Guessing combinations (EG1-EG6),
 * Pairwise interactions, Decision Coverage (D1-D9), and MC/DC for all compound decisions.
 */
class IrrigationAdvisorTest {

    private final IrrigationAdvisor advisor = new IrrigationAdvisor();

    private IrrigationAction recommend(double moisture, double temp, boolean rain, String time) {
        return advisor.recommend(new SensorReading(moisture, temp, rain, LocalTime.parse(time)));
    }

    @Test
    @DisplayName("Null SensorReading throws IllegalArgumentException")
    void rejectsNullReading() {
        assertThrows(IllegalArgumentException.class, () -> advisor.recommend(null));
    }

    @Test
    @DisplayName("Every IrrigationAction has a non-empty description")
    void allActionsHaveDescriptions() {
        for (IrrigationAction action : IrrigationAction.values()) {
            assertNotNull(action.getDescription());
            assertFalse(action.getDescription().isBlank());
        }
    }

    @Nested
    @DisplayName("Each-Use Tests (all final values from Section 4.2)")
    class EachUseTests {

        /**
         * Covers all 16 values of m, all 9 values of t, both values of r,
         * and all 10 values of time at least once.
         */
        @ParameterizedTest(name = "EU-{index}: m={0}, t={1}, r={2}, time={3} -> {4}")
        @CsvSource({
                "0.0,   -50.0, false, 00:00,    NO_ACTION",
                "5.0,   -10.0, true,  08:00,    DO_NOT_WATER",
                "9.9,    4.9,  false, 11:59,    NO_ACTION",
                "10.0,   5.0,  true,  12:00,    DO_NOT_WATER",
                "15.0,  15.0,  false, 14:00,    NO_ACTION",
                "19.9,  25.0,  true,  16:00,    DO_NOT_WATER",
                "20.0,  25.1,  false, 16:00:01, LIGHT_WATERING",
                "30.0,  35.0,  true,  16:01,    DO_NOT_WATER",
                "39.9,  60.0,  false, 20:00,    LIGHT_WATERING",
                "40.0,  35.0,  false, 23:59,    LIGHT_WATERING",
                "40.1,  35.0,  false, 08:00,    NO_ACTION",
                "50.0,  15.0,  true,  14:00,    NO_ACTION",
                "60.0,   4.9,  false, 08:00,    NO_ACTION",
                "60.1,   4.9,  false, 08:00,    EMERGENCY_DRAINAGE",
                "80.0,  -10.0, true,  14:00,    EMERGENCY_DRAINAGE",
                "100.0,  60.0, false, 20:00,    NO_ACTION"
        })
        void eachUseValues(double m, double t, boolean r, String time, IrrigationAction expected) {
            assertEquals(expected, recommend(m, t, r, time));
        }
    }

    @Nested
    @DisplayName("Error Guessing on Suspicious Combinations (EG1-EG6)")
    class ErrorGuessingCombinations {

        @Test
        @DisplayName("EG1: m=80, t=-10, time=14:00 -> ED wins over peak hours")
        void eg1EmergencyDrainageWinsOverPeak() {
            assertEquals(EMERGENCY_DRAINAGE, recommend(80.0, -10.0, false, "14:00"));
        }

        @Test
        @DisplayName("EG2: m=5, r=true, time=14:00 -> CW even with rain forecast")
        void eg2CriticalWateringWinsOverRain() {
            assertEquals(CRITICAL_WATERING, recommend(5.0, 15.0, true, "14:00"));
        }

        @Test
        @DisplayName("EG3: m=30, r=true, time=14:00 -> DNW is not turned into PW")
        void eg3DoNotWaterNotPostponedDuringPeak() {
            assertEquals(DO_NOT_WATER, recommend(30.0, 35.0, true, "14:00"));
        }

        @Test
        @DisplayName("EG4: m=5, t=35, r=false, time=08:00 -> HW outside peak hours")
        void eg4CriticalMoistureOutsidePeakIsHeavyWatering() {
            assertEquals(HEAVY_WATERING, recommend(5.0, 35.0, false, "08:00"));
        }

        @Test
        @DisplayName("EG5: m=5, t=15, r=false, time=08:00 -> NA when not hot outside peak")
        void eg5VeryDryButNotHotOutsidePeakIsNoAction() {
            assertEquals(NO_ACTION, recommend(5.0, 15.0, false, "08:00"));
        }

        @Test
        @DisplayName("EG6: m=40, t=35, r=true -> NA (40 is not < 40 and rain prevents LW)")
        void eg6Moisture40WithRainIsNoAction() {
            assertEquals(NO_ACTION, recommend(40.0, 35.0, true, "08:00"));
        }
    }

    @Nested
    @DisplayName("Pairwise Boundary & Rule Interaction Tests")
    class PairwiseTests {

        @ParameterizedTest(name = "PW-{index}: m={0}, t={1}, r={2}, time={3} -> {4}")
        @CsvSource({
                // Critical moisture (< 10) across temperatures, rain and peak/non-peak
                "9.9,   35.0, false, 12:00,    CRITICAL_WATERING",
                "9.9,   15.0, false, 16:00,    CRITICAL_WATERING",
                "9.9,   35.0, false, 11:59,    HEAVY_WATERING",
                "9.9,   35.0, false, 16:00:01, HEAVY_WATERING",
                "9.9,   25.0, false, 08:00,    NO_ACTION",
                "9.9,   35.0, true,  08:00,    DO_NOT_WATER",
                // Low moisture [10, 20)
                "10.0,  25.1, false, 12:00,    POSTPONE_WATERING",
                "10.0,  25.1, false, 16:00,    POSTPONE_WATERING",
                "10.0,  25.1, false, 11:59,    HEAVY_WATERING",
                "19.9,  35.0, false, 14:00,    POSTPONE_WATERING",
                "19.9,  35.0, false, 20:00,    HEAVY_WATERING",
                "19.9,  25.0, false, 14:00,    NO_ACTION",
                "19.9,  35.0, true,  14:00,    DO_NOT_WATER",
                // Medium moisture [20, 40)
                "20.0,  35.0, false, 08:00,    LIGHT_WATERING",
                "20.0,  35.0, false, 14:00,    POSTPONE_WATERING",
                "20.0,  25.0, false, 08:00,    NO_ACTION",
                "39.9,  35.0, true,  08:00,    DO_NOT_WATER",
                "39.9,  25.1, false, 14:00,    POSTPONE_WATERING",
                "39.9,  25.1, false, 16:01,    LIGHT_WATERING",
                // Exact boundary m = 40
                "40.0,  25.1, false, 08:00,    LIGHT_WATERING",
                "40.0,  25.1, false, 14:00,    POSTPONE_WATERING",
                "40.0,  25.0, false, 08:00,    NO_ACTION",
                "40.0,  35.0, true,  14:00,    NO_ACTION",
                // High moisture (40, 60]
                "40.1,  35.0, false, 08:00,    NO_ACTION",
                "60.0,   4.9, false, 14:00,    NO_ACTION",
                "60.0,  -50.0, true, 08:00,    NO_ACTION",
                // Very high moisture (> 60)
                "60.1,   4.9, true,  12:00,    EMERGENCY_DRAINAGE",
                "60.1,   5.0, false, 08:00,    NO_ACTION",
                "80.0,   4.9, false, 23:59,    EMERGENCY_DRAINAGE",
                "100.0,  5.0, true,  14:00,    NO_ACTION"
        })
        void pairwiseInteractions(double m, double t, boolean r, String time, IrrigationAction expected) {
            assertEquals(expected, recommend(m, t, r, time));
        }
    }

    @Nested
    @DisplayName("Decision Coverage (D1-D9)")
    class DecisionCoverageTests {

        @Test
        void d1EmergencyDrainageTrueAndFalse() {
            assertEquals(EMERGENCY_DRAINAGE, recommend(80.0, 0.0, false, "08:00")); // D1 = T
            assertEquals(NO_ACTION, recommend(50.0, 15.0, false, "08:00"));         // D1 = F
        }

        @Test
        void d2PeakHourAndD3CriticalWatering() {
            assertEquals(CRITICAL_WATERING, recommend(5.0, 15.0, false, "14:00")); // D2 = T, D3 = T
            assertEquals(NO_ACTION, recommend(50.0, 15.0, false, "14:00"));        // D2 = T, D3 = F, D4 = F
            assertEquals(HEAVY_WATERING, recommend(15.0, 35.0, false, "08:00"));   // D2 = F
        }

        @Test
        void d4PostponeWateringTrueAndFalse() {
            assertEquals(POSTPONE_WATERING, recommend(15.0, 35.0, false, "14:00")); // D4 = T (HW)
            assertEquals(POSTPONE_WATERING, recommend(30.0, 35.0, false, "14:00")); // D4 = T (LW)
            assertEquals(DO_NOT_WATER, recommend(30.0, 35.0, true, "14:00"));       // D4 = F (DNW)
        }

        @Test
        void d5ToD8StandardActionDecisions() {
            assertEquals(DO_NOT_WATER, recommend(30.0, 15.0, true, "08:00"));    // D5 = T
            assertEquals(HEAVY_WATERING, recommend(15.0, 35.0, false, "08:00")); // D5 = F, D6 = T, D7 = T
            assertEquals(LIGHT_WATERING, recommend(30.0, 35.0, false, "08:00")); // D5 = F, D6 = T, D7 = F, D8 = T
            assertEquals(NO_ACTION, recommend(50.0, 35.0, false, "08:00"));      // D5 = F, D6 = T, D7 = F, D8 = F
            assertEquals(NO_ACTION, recommend(30.0, 20.0, false, "08:00"));      // D5 = F, D6 = F
        }

        @Test
        void d9IsPeakHourBoundaries() {
            assertEquals(CRITICAL_WATERING, recommend(5.0, 15.0, false, "12:00")); // D9 = T (start)
            assertEquals(CRITICAL_WATERING, recommend(5.0, 15.0, false, "16:00")); // D9 = T (end)
            assertEquals(NO_ACTION, recommend(5.0, 15.0, false, "11:59"));         // D9 = F (before)
            assertEquals(NO_ACTION, recommend(5.0, 15.0, false, "16:00:01"));      // D9 = F (after)
        }
    }

    @Nested
    @DisplayName("MC/DC Coverage for Compound Decisions (D1, D4, D5, D6, D9)")
    class McdcTests {

        @Test
        @DisplayName("D1 MC/DC: m > 60 && t < 5")
        void d1Mcdc() {
            // Base (T, T) -> ED
            assertEquals(EMERGENCY_DRAINAGE, recommend(60.1, 4.9, false, "08:00"));
            // A flips (F, T) -> NA
            assertEquals(NO_ACTION, recommend(60.0, 4.9, false, "08:00"));
            // B flips (T, F) -> NA
            assertEquals(NO_ACTION, recommend(60.1, 5.0, false, "08:00"));
        }

        @Test
        @DisplayName("D4 MC/DC: standard == HW || standard == LW")
        void d4Mcdc() {
            // Base (F, F) -> NO_ACTION (not postponed)
            assertEquals(NO_ACTION, recommend(50.0, 35.0, false, "14:00"));
            // A flips (T, F) -> HW postponed to PW
            assertEquals(POSTPONE_WATERING, recommend(15.0, 35.0, false, "14:00"));
            // B flips (F, T) -> LW postponed to PW
            assertEquals(POSTPONE_WATERING, recommend(30.0, 35.0, false, "14:00"));
        }

        @Test
        @DisplayName("D5 MC/DC: m < 40 && r")
        void d5Mcdc() {
            // Base (T, T) -> DNW
            assertEquals(DO_NOT_WATER, recommend(39.9, 15.0, true, "08:00"));
            // A flips (F, T) -> NA
            assertEquals(NO_ACTION, recommend(40.0, 15.0, true, "08:00"));
            // B flips (T, F) -> NA
            assertEquals(NO_ACTION, recommend(39.9, 15.0, false, "08:00"));
        }

        @Test
        @DisplayName("D6 MC/DC: t > 25 && !r (with m = 40 so D5 is false)")
        void d6Mcdc() {
            // Base (T, T) -> LW
            assertEquals(LIGHT_WATERING, recommend(40.0, 25.1, false, "08:00"));
            // A flips (F, T) -> NA
            assertEquals(NO_ACTION, recommend(40.0, 25.0, false, "08:00"));
            // B flips (T, F) -> NA
            assertEquals(NO_ACTION, recommend(40.0, 25.1, true, "08:00"));
        }

        @Test
        @DisplayName("D9 MC/DC: !time.isBefore(12:00) && !time.isAfter(16:00)")
        void d9Mcdc() {
            // Base (T, T) -> peak -> CW
            assertEquals(CRITICAL_WATERING, recommend(5.0, 15.0, false, "14:00"));
            // A flips (F, T) -> before peak -> NA
            assertEquals(NO_ACTION, recommend(5.0, 15.0, false, "11:59"));
            // B flips (T, F) -> after peak -> NA
            assertEquals(NO_ACTION, recommend(5.0, 15.0, false, "16:00:01"));
        }
    }
}
