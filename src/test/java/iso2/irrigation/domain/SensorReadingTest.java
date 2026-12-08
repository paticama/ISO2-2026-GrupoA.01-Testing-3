package iso2.irrigation.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for TU1: {@link SensorReading} constructor and getters.
 *
 * <p>Covers all final test values from Step 2 (Section 4.1), Each-Use,
 * Decision Coverage (D10-D12), and MC/DC for compound validation conditions.
 */
class SensorReadingTest {

    private static final double VALID_MOISTURE = 50.0;
    private static final double VALID_TEMP = 20.0;
    private static final boolean VALID_RAIN = false;
    private static final LocalTime VALID_TIME = LocalTime.of(8, 0);

    @Nested
    @DisplayName("Each-Use & Boundary / Equivalence Classes / Error Guessing (TU1)")
    class EachUseAndBoundaries {

        @ParameterizedTest(name = "Valid soil moisture m={0}")
        @ValueSource(doubles = {0.0, 50.0, 100.0})
        void acceptsValidSoilMoisture(double moisture) {
            SensorReading reading = new SensorReading(moisture, VALID_TEMP, VALID_RAIN, VALID_TIME);
            assertEquals(moisture, reading.getSoilMoisture());
            assertEquals(VALID_TEMP, reading.getTemperature());
            assertEquals(VALID_RAIN, reading.isRainForecast());
            assertEquals(VALID_TIME, reading.getTime());
        }

        @ParameterizedTest(name = "Invalid soil moisture m={0}")
        @ValueSource(doubles = {-5.0, -0.1, 100.1, 150.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
        void rejectsInvalidSoilMoisture(double moisture) {
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> new SensorReading(moisture, VALID_TEMP, VALID_RAIN, VALID_TIME));
            assertTrue(ex.getMessage().contains("Soil moisture"));
        }

        @ParameterizedTest(name = "Valid temperature t={0}")
        @ValueSource(doubles = {-50.0, 20.0, 60.0})
        void acceptsValidTemperature(double temperature) {
            SensorReading reading = new SensorReading(VALID_MOISTURE, temperature, VALID_RAIN, VALID_TIME);
            assertEquals(temperature, reading.getTemperature());
        }

        @ParameterizedTest(name = "Invalid temperature t={0}")
        @ValueSource(doubles = {-60.0, -50.1, 60.1, 70.0, Double.NaN, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY})
        void rejectsInvalidTemperature(double temperature) {
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> new SensorReading(VALID_MOISTURE, temperature, VALID_RAIN, VALID_TIME));
            assertTrue(ex.getMessage().contains("Temperature"));
        }

        @ParameterizedTest(name = "Rain forecast r={0}")
        @ValueSource(booleans = {true, false})
        void acceptsBothRainValues(boolean rain) {
            SensorReading reading = new SensorReading(VALID_MOISTURE, VALID_TEMP, rain, VALID_TIME);
            assertEquals(rain, reading.isRainForecast());
        }

        @ParameterizedTest(name = "Valid time={0}")
        @CsvSource({"00:00", "08:00", "23:59"})
        void acceptsValidTimes(String timeText) {
            LocalTime time = LocalTime.parse(timeText);
            SensorReading reading = new SensorReading(VALID_MOISTURE, VALID_TEMP, VALID_RAIN, time);
            assertEquals(time, reading.getTime());
        }

        @Test
        @DisplayName("Null time throws IllegalArgumentException (D12 = T)")
        void rejectsNullTime() {
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> new SensorReading(VALID_MOISTURE, VALID_TEMP, VALID_RAIN, null));
            assertTrue(ex.getMessage().contains("Time"));
        }

        @Test
        @DisplayName("Validation order: checks moisture first, then temperature, then time")
        void checksValidationOrder() {
            IllegalArgumentException ex1 = assertThrows(
                    IllegalArgumentException.class,
                    () -> new SensorReading(-5.0, 70.0, false, null));
            assertTrue(ex1.getMessage().contains("Soil moisture"));

            IllegalArgumentException ex2 = assertThrows(
                    IllegalArgumentException.class,
                    () -> new SensorReading(50.0, 70.0, false, null));
            assertTrue(ex2.getMessage().contains("Temperature"));
        }
    }

    @Nested
    @DisplayName("MC/DC Coverage for D10, D11 and D12")
    class McdcTests {

        @Test
        @DisplayName("D10 MC/DC: isNaN(m) || m < 0 || m > 100")
        void d10MoistureMcdc() {
            // Base case: F, F, F -> valid
            SensorReading valid = new SensorReading(50.0, VALID_TEMP, VALID_RAIN, VALID_TIME);
            assertEquals(50.0, valid.getSoilMoisture());

            // Condition 1 (isNaN): T, -, - -> throws
            assertThrows(IllegalArgumentException.class,
                    () -> new SensorReading(Double.NaN, VALID_TEMP, VALID_RAIN, VALID_TIME));
            // Condition 2 (m < 0): F, T, - -> throws
            assertThrows(IllegalArgumentException.class,
                    () -> new SensorReading(-0.1, VALID_TEMP, VALID_RAIN, VALID_TIME));
            // Condition 3 (m > 100): F, F, T -> throws
            assertThrows(IllegalArgumentException.class,
                    () -> new SensorReading(100.1, VALID_TEMP, VALID_RAIN, VALID_TIME));
        }

        @Test
        @DisplayName("D11 MC/DC: isNaN(t) || t < -50 || t > 60")
        void d11TemperatureMcdc() {
            // Base case: F, F, F -> valid
            SensorReading valid = new SensorReading(VALID_MOISTURE, 20.0, VALID_RAIN, VALID_TIME);
            assertEquals(20.0, valid.getTemperature());

            // Condition 1 (isNaN): T, -, - -> throws
            assertThrows(IllegalArgumentException.class,
                    () -> new SensorReading(VALID_MOISTURE, Double.NaN, VALID_RAIN, VALID_TIME));
            // Condition 2 (t < -50): F, T, - -> throws
            assertThrows(IllegalArgumentException.class,
                    () -> new SensorReading(VALID_MOISTURE, -50.1, VALID_RAIN, VALID_TIME));
            // Condition 3 (t > 60): F, F, T -> throws
            assertThrows(IllegalArgumentException.class,
                    () -> new SensorReading(VALID_MOISTURE, 60.1, VALID_RAIN, VALID_TIME));
        }

        @Test
        @DisplayName("D12 Decision/MC/DC: time == null")
        void d12TimeDecision() {
            // F -> valid
            assertEquals(VALID_TIME,
                    new SensorReading(VALID_MOISTURE, VALID_TEMP, VALID_RAIN, VALID_TIME).getTime());
            // T -> throws
            assertThrows(IllegalArgumentException.class,
                    () -> new SensorReading(VALID_MOISTURE, VALID_TEMP, VALID_RAIN, null));
        }
    }
}
