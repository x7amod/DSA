package g2.campussystem;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import org.junit.jupiter.api.Test;

class CampusSystemTest {

    private static String run(String commandInput) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        new CampusSystem(new Scanner(new StringReader(commandInput)), out).run();
        out.flush();
        return bytes.toString(StandardCharsets.UTF_8);
    }

    @Test
    void fullDemoExercisesAllFourModulesInOneRun() {
        String output = run("9\n10\n");

        assertTrue(output.contains(
                "Shortest route: Library -> Science Block -> Engineering Hall (250 m)"));
        assertTrue(output.contains("Total distance: 250 m"));
        assertTrue(output.contains("Name contains 'lab': R-101 Lab A, R-104 Lab B"));
        assertTrue(output.contains("Capacity at least 35: R-102 Classroom 12"));
        assertTrue(output.contains("Request 1: BK-1 CONFIRMED"));
        assertTrue(output.contains("Request 2: BK-2 WAITING"));
        assertTrue(output.contains(
                "Cancelled BK-1; promoted BK-2 for S-2 (CONFIRMED)"));
        assertTrue(output.contains("Rejected CS102 in TS-2"));
        assertTrue(output.contains("TIME_OVERLAP"));
        assertTrue(output.contains("Accepted CS102 in TS-3"));
        assertTrue(output.contains("Goodbye."));
        assertFalse(output.contains("Exception"));
        assertFalse(output.contains("\u001B["));
    }

    @Test
    void menuDrivesNavigationAndBookingWithPlainOutput() {
        String output = run(String.join("\n",
                "2", "B-LIB", "B-ENG",
                "3", "B-LIB",
                "3", "B-ENG",
                "0",
                "4",
                "6", "S-1", "R-101", "TS-1", "NORMAL",
                "7", "BK-1",
                "10", ""));

        assertTrue(output.contains("Library -> Science Block -> Engineering Hall (250 m)"));
        assertTrue(output.contains("Current location: Library (B-LIB)"));
        assertTrue(output.contains("Current location: Engineering Hall (B-ENG)"));
        assertTrue(output.contains("1. B-LIB - Library"));
        assertTrue(output.contains("Booking BK-1: CONFIRMED"));
        assertTrue(output.contains("Booking BK-1 cancelled."));
        assertTrue(output.contains("Goodbye."));
        assertFalse(output.contains("Exception"));
    }

    @Test
    void numberedChoicesSelectItemsById() {
        String output = run(String.join("\n",
                "2", "1", "2",
                "3", "2",
                "6", "1", "1", "1", "NORMAL",
                "7", "1",
                "8", "1", "2",
                "10", ""));

        assertTrue(output.contains("Library -> Science Block -> Engineering Hall (250 m)"));
        assertTrue(output.contains("Current location: Engineering Hall (B-ENG)"));
        assertTrue(output.contains("Booking BK-1: CONFIRMED"));
        assertTrue(output.contains("Booking BK-1 cancelled."));
        assertTrue(output.contains("Scheduled CS101 in TS-2."));
        assertFalse(output.contains("Exception"));
    }

    @Test
    void invalidInputAndUnknownIdsAreReportedWithoutStackTraces() {
        String output = run("99\n2\nNOPE\nB-LIB\n10\n");

        assertTrue(output.contains("Invalid option."));
        assertTrue(output.contains("Error: No building with id 'NOPE'"));
        assertTrue(output.contains("Goodbye."));
    }
}
