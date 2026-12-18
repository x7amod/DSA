package g2.campussystem.navigation;

import static g2.campussystem.shared.TestFixtures.ENGINEERING;
import static g2.campussystem.shared.TestFixtures.LIBRARY;
import static g2.campussystem.shared.TestFixtures.SCIENCE;
import static g2.campussystem.shared.TestFixtures.STUDENT_CENTER;
import static org.junit.jupiter.api.Assertions.*;

import g2.campussystem.shared.Building;
import g2.campussystem.shared.NotFoundException;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Tests the behavior of BreadthFirstSearch on the shared campus graph defined
 * in NavigationFixtures. The tests cover traversal order, cycle handling,
 * reachability, hop counts and validation of unknown or null inputs.
 *
 * @author Zahra Almosawi 202305120
 */
class BreadthFirstSearchTest {

    private static final String MISSING = "B-MARS";

    // Traversal order

    @Test
    void visitsLevelByLevel() {
        // The search expands level by level: Student Center at depth 0,
        // Library and Science at depth 1, and Engineering at depth 2.
        assertEquals(List.of(STUDENT_CENTER, LIBRARY, SCIENCE, ENGINEERING),
                BreadthFirstSearch.bfs(NavigationFixtures.campus(), STUDENT_CENTER));
    }

    @Test
    void orderFollowsTheOrderWalkwaysWereAdded() {
        // LIBRARY was linked to ENGINEERING before SCIENCE, so the adjacency
        // list preserves that insertion order during traversal.
        assertEquals(List.of(ENGINEERING, LIBRARY, SCIENCE, STUDENT_CENTER),
                BreadthFirstSearch.bfs(NavigationFixtures.campus(), ENGINEERING));
    }

    @Test
    void sameGraphAlwaysGivesTheSameOrder() {
        CampusGraph graph = NavigationFixtures.campus();
        List<String> first = BreadthFirstSearch.bfs(graph, LIBRARY);

        for (int i = 0; i < 20; i++) {
            assertEquals(first, BreadthFirstSearch.bfs(graph, LIBRARY));
        }
    }

    // Cycles

    @Test
    void cycleEndsAndVisitsEachBuildingOnce() {
        // The test builds a ring in which B-A connects to B-B, B-B to B-C,
        // B-C to B-D and B-D back to B-A.
        CampusGraph ring = graphOf("B-A", "B-B", "B-C", "B-D");
        ring.addPath("B-A", "B-B", 10);
        ring.addPath("B-B", "B-C", 10);
        ring.addPath("B-C", "B-D", 10);
        ring.addPath("B-D", "B-A", 10);

        List<String> order = BreadthFirstSearch.bfs(ring, "B-A");

        assertEquals(List.of("B-A", "B-B", "B-D", "B-C"), order);
        assertEquals(4, Set.copyOf(order).size());   // Each building appears only once despite the cycle.
        assertEquals(2, BreadthFirstSearch.hopDistance(ring, "B-A", "B-C"));
    }

    @Test
    void campusTriangleIsVisitedOnce() {
        // Student Center, Library and Science form a triangle, so the cycle
        // must not cause repeated visits.
        List<String> order = BreadthFirstSearch.bfs(NavigationFixtures.campus(), LIBRARY);

        assertEquals(4, order.size());
        assertEquals(4, Set.copyOf(order).size());
    }

    // Reachability

    @Test
    void reachableFromIncludesTheStartAndEverythingConnected() {
        assertEquals(Set.of(STUDENT_CENTER, LIBRARY, SCIENCE, ENGINEERING),
                BreadthFirstSearch.reachableFrom(NavigationFixtures.campusWithIsolatedBuilding(), LIBRARY));
    }

    @Test
    void reachableFromAnIsolatedBuildingIsOnlyItself() {
        assertEquals(Set.of(NavigationFixtures.ISOLATED),
                BreadthFirstSearch.reachableFrom(
                        NavigationFixtures.campusWithIsolatedBuilding(), NavigationFixtures.ISOLATED));
    }

    // Hop distance

    @Test
    void hopDistanceToANeighbourIsOne() {
        assertEquals(1, BreadthFirstSearch.hopDistance(NavigationFixtures.campus(), STUDENT_CENTER, LIBRARY));
    }

    @Test
    void hopDistanceToADistantBuildingCountsWalkwaysNotMeters() {
        // The fewest-walkway route uses two walkways, for example
        // Student Center -> Library -> Engineering, whereas the
        // distance-minimizing route uses three.
        assertEquals(2, BreadthFirstSearch.hopDistance(NavigationFixtures.campus(), STUDENT_CENTER, ENGINEERING));
    }

    @Test
    void hopDistanceToItselfIsZero() {
        assertEquals(0, BreadthFirstSearch.hopDistance(NavigationFixtures.campus(), SCIENCE, SCIENCE));
    }

    @Test
    void hopDistanceToAnUnreachableBuildingIsMinusOne() {
        assertEquals(-1, BreadthFirstSearch.hopDistance(
                NavigationFixtures.campusWithIsolatedBuilding(), LIBRARY, NavigationFixtures.ISOLATED));
    }

    // Connectivity

    @Test
    void campusIsConnected() {
        assertTrue(BreadthFirstSearch.isConnected(NavigationFixtures.campus()));
    }

    @Test
    void isolatedBuildingMakesTheGraphDisconnected() {
        assertFalse(BreadthFirstSearch.isConnected(NavigationFixtures.campusWithIsolatedBuilding()));
    }

    @Test
    void twoSeparatePartsAreDisconnected() {
        // The graph contains two separate pairs, B-A-B-B and B-C-B-D, with no
        // walkway linking the pairs.
        CampusGraph graph = graphOf("B-A", "B-B", "B-C", "B-D");
        graph.addPath("B-A", "B-B", 10);
        graph.addPath("B-C", "B-D", 10);

        assertFalse(BreadthFirstSearch.isConnected(graph));
        assertEquals(List.of("B-A", "B-B"), BreadthFirstSearch.bfs(graph, "B-A"));
        assertEquals(Set.of("B-C", "B-D"), BreadthFirstSearch.reachableFrom(graph, "B-C"));
        assertEquals(-1, BreadthFirstSearch.hopDistance(graph, "B-A", "B-D"));

        graph.addPath("B-B", "B-C", 10);   // Adding one link between the components reconnects the graph.
        assertTrue(BreadthFirstSearch.isConnected(graph));
    }

    // Empty, single-building and unknown-building cases

    @Test
    void emptyGraphCountsAsConnected() {
        assertTrue(BreadthFirstSearch.isConnected(new CampusGraph()));
    }

    @Test
    void singleBuilding() {
        CampusGraph graph = graphOf("B-ONE");

        assertEquals(List.of("B-ONE"), BreadthFirstSearch.bfs(graph, "B-ONE"));
        assertEquals(Set.of("B-ONE"), BreadthFirstSearch.reachableFrom(graph, "B-ONE"));
        assertEquals(0, BreadthFirstSearch.hopDistance(graph, "B-ONE", "B-ONE"));
        assertTrue(BreadthFirstSearch.isConnected(graph));
    }

    @Test
    void unknownBuildingsAreRejected() {
        CampusGraph graph = NavigationFixtures.campus();

        assertThrows(NotFoundException.class, () -> BreadthFirstSearch.bfs(graph, MISSING));
        assertThrows(NotFoundException.class, () -> BreadthFirstSearch.reachableFrom(graph, MISSING));
        assertThrows(NotFoundException.class, () -> BreadthFirstSearch.hopDistance(graph, MISSING, LIBRARY));
        assertThrows(NotFoundException.class, () -> BreadthFirstSearch.hopDistance(graph, LIBRARY, MISSING));
        assertThrows(NotFoundException.class, () -> BreadthFirstSearch.bfs(new CampusGraph(), MISSING));
    }

    @Test
    void doesNotModifyTheGraph() {
        CampusGraph graph = NavigationFixtures.campusWithIsolatedBuilding();

        BreadthFirstSearch.bfs(graph, LIBRARY);
        BreadthFirstSearch.isConnected(graph);
        BreadthFirstSearch.hopDistance(graph, STUDENT_CENTER, ENGINEERING);

        assertEquals(5, graph.buildingCount());
        assertEquals(5, graph.pathCount());
    }

    /** Creates a graph containing the given building identifiers with no walkways between them. */
    private static CampusGraph graphOf(String... ids) {
        CampusGraph graph = new CampusGraph();
        for (String id : ids) {
            graph.addBuilding(new Building(id, id, ""));
        }
        return graph;
    }

    @Test
    void nullGraphIsRejected() {
        assertThrows(NullPointerException.class, () -> BreadthFirstSearch.bfs(null, LIBRARY));
        assertThrows(NullPointerException.class, () -> BreadthFirstSearch.isConnected(null));
    }
}
