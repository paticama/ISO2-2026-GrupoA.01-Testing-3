package iso2.irrigation.ui;

import iso2.irrigation.domain.IrrigationAdvisor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link ConsoleApp} using injected streams.
 *
 * <p>Verifies input parsing (comma decimals, y/yes/n/no, HH:mm),
 * delegation to {@link IrrigationAdvisor}, and error handling.
 */
class ConsoleAppTest {

    private String runConsole(String input) throws IOException {
        BufferedReader reader = new BufferedReader(new StringReader(input));
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(baos, true, StandardCharsets.UTF_8);
        new ConsoleApp(reader, out, new IrrigationAdvisor()).run();
        return baos.toString(StandardCharsets.UTF_8);
    }

    @ParameterizedTest(name = "Valid console run: m={0}, t={1}, r={2}, time={3} -> {4}")
    @CsvSource({
            "15,     30,    n,   08:00, Heavy Watering",
            "25.5,   30,    no,  08:00, Light Watering",
            "30,     20,    y,   08:00, Do Not Water",
            "30,     20,    yes, 14:00, Do Not Water",
            "80,     -5,    n,   14:00, Emergency Drainage",
            "5,      15,    y,   14:00, Critical Watering",
            "25,     35,    n,   14:00, Postpone Watering"
    })
    void validInputsPrintRecommendation(String m, String t, String r, String time, String expected) throws IOException {
        String output = runConsole(m + "\n" + t + "\n" + r + "\n" + time + "\n");
        assertTrue(output.contains("Recommendation: " + expected), "Unexpected output: " + output);
    }

    @Test
    @DisplayName("Accepts comma as decimal separator (e.g. 25,5)")
    void acceptsCommaDecimal() throws IOException {
        String output = runConsole("25,5\n30,2\nn\n08:00\n");
        assertTrue(output.contains("Recommendation: Light Watering"), "Unexpected output: " + output);
    }

    @Test
    @DisplayName("Rejects non-numeric input")
    void rejectsInvalidNumber() throws IOException {
        String output = runConsole("abc\n");
        assertTrue(output.contains("Error: 'abc' is not a valid number"), "Unexpected output: " + output);
    }

    @Test
    @DisplayName("Rejects invalid rain answer")
    void rejectsInvalidRain() throws IOException {
        String output = runConsole("30\n20\nmaybe\n");
        assertTrue(output.contains("Error: Answer must be y or n"), "Unexpected output: " + output);
    }

    @Test
    @DisplayName("Rejects invalid time format")
    void rejectsInvalidTime() throws IOException {
        String output = runConsole("30\n20\nn\n24:00\n");
        assertTrue(output.contains("Error: '24:00' is not a valid time"), "Unexpected output: " + output);
    }

    @Test
    @DisplayName("Displays domain validation error for out-of-range values")
    void displaysDomainError() throws IOException {
        String output = runConsole("150\n20\nn\n08:00\n");
        assertTrue(output.contains("Error: Soil moisture must be between 0 and 100"), "Unexpected output: " + output);
    }

    @Test
    @DisplayName("Handles unexpected end of input")
    void handlesUnexpectedEof() throws IOException {
        String output = runConsole("");
        assertTrue(output.contains("Error: Unexpected end of input"), "Unexpected output: " + output);
    }
}
