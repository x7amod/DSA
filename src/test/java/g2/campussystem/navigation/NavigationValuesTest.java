package g2.campussystem.navigation;

import static g2.campussystem.shared.TestFixtures.ENGINEERING;
import static g2.campussystem.shared.TestFixtures.LIBRARY;
import static g2.campussystem.shared.TestFixtures.SCIENCE;
import static g2.campussystem.shared.TestFixtures.STUDENT_CENTER;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests the value types Edge, Route and DijkstraResult, focusing on how they
 * store, validate, compare and expose their data.
 *
 * @author Zahra Almosawi 202305120
 */
class NavigationValuesTest {

    // Edge

    @Test
    void edgeKeepsItsTargetAndWeight() {
        Edge edge = new Edge(LIBRARY, 120);

        assertEquals(LIBRARY, edge.getTo());
        assertEquals(120, edge.getWeight());
        assertEquals("-> B-LIB (120 m)", edge.toString());
    }

    @Test
    void edgeRejectsBadValues() {
        assertThrows(IllegalArgumentException.class, () -> new Edge(null, 10));
        assertThrows(IllegalArgumentException.class, () -> new Edge("", 10));
        assertThrows(IllegalArgumentException.class, () -> new Edge(LIBRARY, 0));
        assertThrows(IllegalArgumentException.class, () -> new Edge(LIBRARY, -1));
    }

    // Route

    @Test
    void routeKeepsItsPathDistanceAndStops() {
        Route route = new Route(List.of(LIBRARY, SCIENCE, ENGINEERING), 250);

        assertFalse(route.isEmpty());
        assertEquals(List.of(LIBRARY, SCIENCE, ENGINEERING), route.getPath());
        assertEquals(250, route.getTotalDistance());
        assertEquals(2, route.getStopCount());
        assertEquals("B-LIB -> B-SCI -> B-ENG (250 m)", route.toString());
    }

    @Test
    void emptyRouteHasNoPathAndNoDistance() {
        Route route = Route.empty();

        assertTrue(route.isEmpty());
        assertTrue(route.getPath().isEmpty());
        assertEquals(Route.NO_ROUTE, route.getTotalDistance());
        assertEquals(0, route.getStopCount());
        assertEquals("No route", route.toString());
    }

    @Test
    void routeCopiesItsPathAndCannotBeChanged() {
        List<String> path = new ArrayList<>(List.of(LIBRARY, SCIENCE));
        Route route = new Route(path, 150);

        path.add(ENGINEERING);   // Mutating the caller's list must not alter the route.
        assertEquals(List.of(LIBRARY, SCIENCE), route.getPath());   // The stored path remains the original two buildings.
        assertThrows(UnsupportedOperationException.class, () -> route.getPath().add(ENGINEERING));
    }

    @Test
    void routeRejectsANullPath() {
        assertThrows(NullPointerException.class, () -> new Route(null, 0));
    }

    @Test
    void routesWithTheSamePathAndDistanceAreEqual() {
        Route a = new Route(List.of(LIBRARY, SCIENCE), 150);
        Route b = new Route(List.of(LIBRARY, SCIENCE), 150);

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void routesWithADifferentPathOrDistanceAreNotEqual() {
        Route route = new Route(List.of(LIBRARY, SCIENCE), 150);

        assertNotEquals(route, new Route(List.of(SCIENCE, LIBRARY), 150));
        assertNotEquals(route, new Route(List.of(LIBRARY, SCIENCE), 151));
        assertNotEquals(route, Route.empty());
        assertNotEquals(route, null);
        assertNotEquals(route, "B-LIB -> B-SCI");
    }

    // DijkstraResult

    @Test
    void resultKnowsItsSourceAndReachableBuildings() {
        DijkstraResult result = Dijkstra.dijkstra(NavigationFixtures.campus(), STUDENT_CENTER);

        assertEquals(STUDENT_CENTER, result.getSourceId());
        assertTrue(result.isReachable(ENGINEERING));
        assertTrue(result.isReachable(STUDENT_CENTER));
        assertEquals(0, result.getDistances().get(STUDENT_CENTER));
        assertFalse(result.getPredecessors().containsKey(STUDENT_CENTER));   // The source is never its own predecessor.
    }

    @Test
    void resultSaysUnreachableAndUnknownBuildingsAreNotReachable() {
        DijkstraResult result = Dijkstra.dijkstra(NavigationFixtures.campusWithIsolatedBuilding(), LIBRARY);

        assertFalse(result.isReachable(NavigationFixtures.ISOLATED));
        assertFalse(result.isReachable("B-MARS"));
        assertNull(result.getDistances().get(NavigationFixtures.ISOLATED));
    }
}
