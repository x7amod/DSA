package g2.campussystem.navigation;

import static g2.campussystem.shared.TestFixtures.ENGINEERING;
import static g2.campussystem.shared.TestFixtures.LIBRARY;
import static g2.campussystem.shared.TestFixtures.SCIENCE;
import static g2.campussystem.shared.TestFixtures.STUDENT_CENTER;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests the behavior of NavigationHistory, including how visits are recorded,
 * how back navigation updates the current location, and how the history is
 * exposed as a snapshot.
 *
 * @author Zahra Almosawi 202305120
 */
class NavigationHistoryTest {

    @Test
    void newHistoryHasNoLocation() {
        NavigationHistory history = new NavigationHistory();

        assertNull(history.currentLocation());
        assertFalse(history.canGoBack());
        assertNull(history.back());
        assertTrue(history.snapshot().isEmpty());
    }

    @Test
    void recordVisitUpdatesTheCurrentLocation() {
        NavigationHistory history = new NavigationHistory();

        history.recordVisit(LIBRARY);
        assertEquals(LIBRARY, history.currentLocation());

        history.recordVisit(SCIENCE);
        assertEquals(SCIENCE, history.currentLocation());
        assertEquals(2, history.size());
    }

    @Test
    void backReturnsThePreviousBuildingAndMovesThere() {
        NavigationHistory history = visited(STUDENT_CENTER, LIBRARY, SCIENCE);

        assertEquals(LIBRARY, history.back());
        assertEquals(LIBRARY, history.currentLocation());
    }

    @Test
    void repeatedBackStopsAtTheFirstBuildingWithoutCrashing() {
        NavigationHistory history = visited(STUDENT_CENTER, LIBRARY, SCIENCE, ENGINEERING);

        assertEquals(SCIENCE, history.back());
        assertEquals(LIBRARY, history.back());
        assertEquals(STUDENT_CENTER, history.back());

        assertFalse(history.canGoBack());
        assertNull(history.back());   // At the first building there is no earlier location to return to.
        assertNull(history.back());
        assertEquals(STUDENT_CENTER, history.currentLocation());
        assertEquals(1, history.size());
    }

    @Test
    void canGoBackNeedsAtLeastTwoVisits() {
        NavigationHistory history = new NavigationHistory();
        history.recordVisit(LIBRARY);
        assertFalse(history.canGoBack());

        history.recordVisit(SCIENCE);
        assertTrue(history.canGoBack());
    }

    @Test
    void snapshotIsOldestToNewest() {
        NavigationHistory history = visited(STUDENT_CENTER, LIBRARY, SCIENCE);

        assertEquals(List.of(STUDENT_CENTER, LIBRARY, SCIENCE), history.snapshot());

        history.back();
        assertEquals(List.of(STUDENT_CENTER, LIBRARY), history.snapshot());
    }

    @Test
    void snapshotDoesNotExposeTheInternalStorage() {
        NavigationHistory history = visited(STUDENT_CENTER, LIBRARY);

        List<String> snapshot = history.snapshot();
        snapshot.clear();
        snapshot.add("B-FAKE");

        assertEquals(List.of(STUDENT_CENTER, LIBRARY), history.snapshot());
        assertEquals(LIBRARY, history.currentLocation());
    }

    @Test
    void clearHistoryForgetsEverything() {
        NavigationHistory history = visited(STUDENT_CENTER, LIBRARY, SCIENCE);

        history.clearHistory();

        assertNull(history.currentLocation());
        assertFalse(history.canGoBack());
        assertEquals(0, history.size());
        assertTrue(history.snapshot().isEmpty());

        history.recordVisit(ENGINEERING);
        assertEquals(ENGINEERING, history.currentLocation());
    }

    @Test
    void longHistoryGrowsPastTheInitialCapacity() {
        NavigationHistory history = new NavigationHistory();
        for (int i = 1; i <= 15; i++) {
            history.recordVisit("B-" + i);
        }

        assertEquals(15, history.size());
        assertEquals("B-15", history.currentLocation());
        assertEquals("B-14", history.back());
        assertEquals("B-1", history.snapshot().get(0));
    }

    @Test
    void blankBuildingIdIsRejected() {
        NavigationHistory history = new NavigationHistory();

        assertThrows(IllegalArgumentException.class, () -> history.recordVisit(" "));
        assertThrows(IllegalArgumentException.class, () -> history.recordVisit(null));
        assertNull(history.currentLocation());
    }

    private static NavigationHistory visited(String... buildingIds) {
        NavigationHistory history = new NavigationHistory();
        for (String id : buildingIds) {
            history.recordVisit(id);
        }
        return history;
    }
}
