package g2.campussystem.navigation;

import static g2.campussystem.shared.TestFixtures.ENGINEERING;
import static g2.campussystem.shared.TestFixtures.LIBRARY;
import static g2.campussystem.shared.TestFixtures.SCIENCE;
import static g2.campussystem.shared.TestFixtures.STUDENT_CENTER;
import static org.junit.jupiter.api.Assertions.*;

import g2.campussystem.shared.Building;
import g2.campussystem.shared.NotFoundException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Tests the behavior of Dijkstra. Expected values are worked out by hand
 * from the campus graph in NavigationFixtures, and the cases cover shortest
 * paths, tie-breaking, unreachable targets and input validation.
 *
 * @author Zahra Almosawi 202305120
 */
class DijkstraTest {

    private static final String MISSING = "B-MARS";

    // Distances and paths

    @Test
    void directPathUsesTheSingleWalkway() {
        Route route = Dijkstra.shortestPath(NavigationFixtures.campus(), STUDENT_CENTER, LIBRARY);

        assertEquals(List.of(STUDENT_CENTER, LIBRARY), route.getPath());
        assertEquals(120, route.getTotalDistance());
    }

    @Test
    void multiHopPathIsShortestOverall() {
        // The chosen route totals 370 m (120 + 150 + 100), which is less than
        // the 400 m route through Science and the 520 m route through Library
        // and Engineering.
        Route route = Dijkstra.shortestPath(NavigationFixtures.campus(), STUDENT_CENTER, ENGINEERING);

        assertEquals(List.of(STUDENT_CENTER, LIBRARY, SCIENCE, ENGINEERING), route.getPath());
        assertEquals(370, route.getTotalDistance());
    }

    @Test
    void longerChainBeatsALongDirectWalkway() {
        // The direct Library-Engineering walkway is 400 m, while the
        // two-walkway route through Science costs 150 + 100 = 250 m.
        Route route = Dijkstra.shortestPath(NavigationFixtures.campus(), LIBRARY, ENGINEERING);

        assertEquals(List.of(LIBRARY, SCIENCE, ENGINEERING), route.getPath());
        assertEquals(250, route.getTotalDistance());
    }

    @Test
    void dijkstraGivesDistancesAndPredecessorsForEveryReachableBuilding() {
        DijkstraResult result = Dijkstra.dijkstra(NavigationFixtures.campus(), STUDENT_CENTER);

        assertEquals(STUDENT_CENTER, result.getSourceId());
        assertEquals(Map.of(LIBRARY, 120, ENGINEERING, 370, SCIENCE, 270, STUDENT_CENTER, 0),
                result.getDistances());
        assertEquals(Map.of(LIBRARY, STUDENT_CENTER, SCIENCE, LIBRARY, ENGINEERING, SCIENCE),
                result.getPredecessors());
    }

    @Test
    void distanceToMatchesShortestPath() {
        CampusGraph graph = NavigationFixtures.campus();

        assertEquals(370, Dijkstra.distanceTo(graph, STUDENT_CENTER, ENGINEERING));
        assertEquals(370, Dijkstra.distanceTo(graph, ENGINEERING, STUDENT_CENTER));
        assertEquals(0, Dijkstra.distanceTo(graph, LIBRARY, LIBRARY));
    }

    @Test
    void routeDistanceEqualsTheSumOfItsWalkwaysForEveryPair() {
        CampusGraph graph = NavigationFixtures.campus();

        for (String from : graph.buildingIds()) {
            for (String to : graph.buildingIds()) {
                Route route = Dijkstra.shortestPath(graph, from, to);
                List<String> path = route.getPath();
                assertEquals(from, path.get(0));
                assertEquals(to, path.get(path.size() - 1));

                int sum = 0;
                for (int i = 0; i + 1 < path.size(); i++) {
                    sum += graph.weightBetween(path.get(i), path.get(i + 1));
                }
                assertEquals(sum, route.getTotalDistance());
            }
        }
    }

    // Tie-breaking

    @Test
    void tieBetweenEqualRoutesKeepsTheBuildingAddedFirst() {
        // Both paths from B-A to B-D cost 200 m, and the tie is broken toward
        // B-B because it was inserted before B-C.
        CampusGraph graph = square("B-A", "B-B", "B-C", "B-D");

        Route route = Dijkstra.shortestPath(graph, "B-A", "B-D");

        assertEquals(List.of("B-A", "B-B", "B-D"), route.getPath());
        assertEquals(200, route.getTotalDistance());
    }

    @Test
    void tieBreakingFollowsInsertionOrder() {
        // The same square is built with B-C inserted before B-B, so the tie
        // now resolves to the route through B-C.
        CampusGraph graph = square("B-A", "B-C", "B-B", "B-D");

        assertEquals(List.of("B-A", "B-C", "B-D"), Dijkstra.shortestPath(graph, "B-A", "B-D").getPath());
    }

    @Test
    void tieBreakingIsTheSameOnEveryRun() {
        CampusGraph graph = square("B-A", "B-B", "B-C", "B-D");
        Route first = Dijkstra.shortestPath(graph, "B-A", "B-D");

        for (int i = 0; i < 20; i++) {
            assertEquals(first, Dijkstra.shortestPath(graph, "B-A", "B-D"));
        }
    }

    // Unreachable, unknown and edge cases

    @Test
    void unreachableTargetGivesAnEmptyRoute() {
        CampusGraph graph = NavigationFixtures.campusWithIsolatedBuilding();

        Route route = Dijkstra.shortestPath(graph, LIBRARY, NavigationFixtures.ISOLATED);

        assertTrue(route.isEmpty());
        assertTrue(route.getPath().isEmpty());
        assertEquals(Route.NO_ROUTE, route.getTotalDistance());
        assertEquals(Route.NO_ROUTE, Dijkstra.distanceTo(graph, LIBRARY, NavigationFixtures.ISOLATED));
        assertFalse(Dijkstra.dijkstra(graph, LIBRARY).isReachable(NavigationFixtures.ISOLATED));
    }

    @Test
    void unknownSourceOrTargetIsRejected() {
        CampusGraph graph = NavigationFixtures.campus();

        assertThrows(NotFoundException.class, () -> Dijkstra.dijkstra(graph, MISSING));
        assertThrows(NotFoundException.class, () -> Dijkstra.shortestPath(graph, MISSING, LIBRARY));
        assertThrows(NotFoundException.class, () -> Dijkstra.shortestPath(graph, LIBRARY, MISSING));
        assertThrows(NotFoundException.class, () -> Dijkstra.distanceTo(graph, LIBRARY, MISSING));
    }

    @Test
    void singleBuildingGraph() {
        CampusGraph graph = new CampusGraph();
        graph.addBuilding(new Building("B-ONE", "Only Building", ""));

        DijkstraResult result = Dijkstra.dijkstra(graph, "B-ONE");
        Route route = Dijkstra.shortestPath(graph, "B-ONE", "B-ONE");

        assertEquals(Map.of("B-ONE", 0), result.getDistances());
        assertTrue(result.getPredecessors().isEmpty());
        assertEquals(List.of("B-ONE"), route.getPath());
        assertEquals(0, route.getTotalDistance());
    }

    @Test
    void disconnectedGraphOnlyReachesItsOwnPart() {
        // The graph consists of two disconnected pairs, B-A-B-B and B-C-B-D.
        CampusGraph graph = new CampusGraph();
        for (String id : List.of("B-A", "B-B", "B-C", "B-D")) {
            graph.addBuilding(new Building(id, id, ""));
        }
        graph.addPath("B-A", "B-B", 50);
        graph.addPath("B-C", "B-D", 70);

        DijkstraResult result = Dijkstra.dijkstra(graph, "B-A");

        assertEquals(Map.of("B-A", 0, "B-B", 50), result.getDistances());
        assertTrue(Dijkstra.shortestPath(graph, "B-A", "B-D").isEmpty());
        assertEquals(70, Dijkstra.distanceTo(graph, "B-C", "B-D"));
    }

    @Test
    void zeroAndNegativeDistancesNeverReachTheAlgorithm() {
        CampusGraph graph = NavigationFixtures.campus();

        assertThrows(IllegalArgumentException.class, () -> graph.addPath(STUDENT_CENTER, ENGINEERING, 0));
        assertThrows(IllegalArgumentException.class, () -> graph.addPath(STUDENT_CENTER, ENGINEERING, -10));

        assertEquals(370, Dijkstra.distanceTo(graph, STUDENT_CENTER, ENGINEERING));
    }

    @Test
    void doesNotModifyTheGraph() {
        CampusGraph graph = NavigationFixtures.campusWithIsolatedBuilding();
        List<String> before = snapshot(graph);

        Dijkstra.dijkstra(graph, STUDENT_CENTER);
        Dijkstra.shortestPath(graph, STUDENT_CENTER, ENGINEERING);
        Dijkstra.shortestPath(graph, LIBRARY, NavigationFixtures.ISOLATED);
        Dijkstra.distanceTo(graph, SCIENCE, LIBRARY);

        assertEquals(before, snapshot(graph));
        assertEquals(5, graph.buildingCount());
        assertEquals(5, graph.pathCount());
    }

    @Test
    void resultsCannotBeChanged() {
        DijkstraResult result = Dijkstra.dijkstra(NavigationFixtures.campus(), STUDENT_CENTER);
        Route route = Dijkstra.shortestPath(NavigationFixtures.campus(), STUDENT_CENTER, ENGINEERING);

        assertThrows(UnsupportedOperationException.class, () -> result.getDistances().put("X", 1));
        assertThrows(UnsupportedOperationException.class, () -> result.getPredecessors().clear());
        assertThrows(UnsupportedOperationException.class, () -> route.getPath().add("X"));
    }

    // Helpers

    /** Builds a four-vertex square in which a connects to b and c, and both connect to d, with every walkway measuring 100 m. */
    private static CampusGraph square(String a, String b, String c, String d) {
        CampusGraph graph = new CampusGraph();
        for (String id : List.of(a, b, c, d)) {
            graph.addBuilding(new Building(id, id, ""));
        }
        graph.addPath(a, b, 100);
        graph.addPath(a, c, 100);
        graph.addPath(b, d, 100);
        graph.addPath(c, d, 100);
        return graph;
    }

    /** Serializes each building and its walkways so the graph state can be compared before and after an operation. */
    private static List<String> snapshot(CampusGraph graph) {
        List<String> lines = new ArrayList<>();
        for (String id : graph.buildingIds()) {
            lines.add(id + " " + graph.neighborsOf(id));
        }
        return lines;
    }

    @Test
    void nullGraphIsRejected() {
        assertThrows(NullPointerException.class, () -> Dijkstra.dijkstra(null, LIBRARY));
        assertThrows(NullPointerException.class, () -> Dijkstra.shortestPath(null, LIBRARY, SCIENCE));
    }
}
