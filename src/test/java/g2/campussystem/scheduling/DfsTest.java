package g2.campussystem.scheduling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import g2.campussystem.shared.NotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;

class DfsTest {

    /** a -> b, a -> c, b -> d, c -> d, d -> e */
    private static CourseConflictGraph diamond() {
        CourseConflictGraph graph = new CourseConflictGraph();
        graph.addEdge("a", "b");
        graph.addEdge("a", "c");
        graph.addEdge("b", "d");
        graph.addEdge("c", "d");
        graph.addEdge("d", "e");
        return graph;
    }

    private static CourseConflictGraph chain(int length, boolean closeCycle) {
        CourseConflictGraph graph = new CourseConflictGraph();
        for (int i = 0; i < length - 1; i++) {
            graph.addEdge("v" + i, "v" + (i + 1));
        }
        if (closeCycle) {
            graph.addEdge("v" + (length - 1), "v0");
        }
        return graph;
    }

    // ------------------------------------------------------------------ graph

    @Test
    void graphIgnoresDuplicateEdgesAndKeepsInsertionOrder() {
        CourseConflictGraph graph = new CourseConflictGraph();
        assertTrue(graph.addEdge("a", "c"));
        assertTrue(graph.addEdge("a", "b"));
        assertFalse(graph.addEdge("a", "c"));

        assertEquals(List.of("a", "c", "b"), graph.vertices());
        assertEquals(List.of("c", "b"), graph.neighbours("a"));
        assertEquals(2, graph.edgeCount());
        assertEquals(3, graph.vertexCount());
    }

    @Test
    void undirectedEdgeIsStoredBothWaysAndSelfLoopOnce() {
        CourseConflictGraph graph = new CourseConflictGraph();
        graph.addUndirectedEdge("a", "b");
        graph.addUndirectedEdge("c", "c");

        assertTrue(graph.hasEdge("a", "b"));
        assertTrue(graph.hasEdge("b", "a"));
        assertTrue(graph.hasEdge("c", "c"));
        assertEquals(3, graph.edgeCount());
    }

    @Test
    void neighboursOfUnknownVertexIsAnError() {
        CourseConflictGraph graph = new CourseConflictGraph();
        assertThrows(NotFoundException.class, () -> graph.neighbours("ghost"));
        assertThrows(IllegalArgumentException.class, () -> graph.addVertex(" "));
    }

    // -------------------------------------------------------------- traversal

    @Test
    void recursiveAndIterativeGiveTheSamePreOrder() {
        CourseConflictGraph graph = diamond();

        List<String> expected = List.of("a", "b", "d", "e", "c");
        assertEquals(expected, Dfs.recursive(graph, "a"));
        assertEquals(expected, Dfs.iterative(graph, "a"));
    }

    @Test
    void traversalOnlyVisitsWhatIsReachable() {
        CourseConflictGraph graph = diamond();
        graph.addVertex("island");

        assertEquals(List.of("b", "d", "e"), Dfs.recursive(graph, "b"));
        assertEquals(List.of("b", "d", "e"), Dfs.iterative(graph, "b"));
        assertEquals(List.of("island"), Dfs.iterative(graph, "island"));
    }

    @Test
    void traversalTerminatesOnCycles() {
        CourseConflictGraph graph = new CourseConflictGraph();
        graph.addEdge("a", "b");
        graph.addEdge("b", "c");
        graph.addEdge("c", "a");

        assertEquals(List.of("a", "b", "c"), Dfs.recursive(graph, "a"));
        assertEquals(List.of("a", "b", "c"), Dfs.iterative(graph, "a"));
    }

    @Test
    void traversalRejectsUnknownStartAndNullGraph() {
        CourseConflictGraph graph = diamond();
        assertThrows(NotFoundException.class, () -> Dfs.recursive(graph, "zzz"));
        assertThrows(NotFoundException.class, () -> Dfs.iterative(graph, "zzz"));
        assertThrows(NullPointerException.class, () -> Dfs.iterative(null, "a"));
    }

    @Test
    void iterativeHandlesATenThousandVertexChain() {
        CourseConflictGraph graph = chain(10_000, false);

        List<String> order = Dfs.iterative(graph, "v0");

        assertEquals(10_000, order.size());
        assertEquals("v0", order.get(0));
        assertEquals("v9999", order.get(9_999));
    }

    @Test
    void recursiveWorksOnShortChains() {
        assertEquals(500, Dfs.recursive(chain(500, false), "v0").size());
    }

    // ------------------------------------------------------------- components

    @Test
    void componentsOfADisconnectedGraph() {
        CourseConflictGraph graph = new CourseConflictGraph();
        graph.addUndirectedEdge("a", "b");
        graph.addUndirectedEdge("b", "c");
        graph.addUndirectedEdge("x", "y");
        graph.addVertex("lonely");

        assertEquals(
                List.of(List.of("a", "b", "c"), List.of("x", "y"), List.of("lonely")),
                Dfs.components(graph));
    }

    @Test
    void componentsOfEmptyAndSingleVertexGraphs() {
        CourseConflictGraph empty = new CourseConflictGraph();
        assertTrue(Dfs.components(empty).isEmpty());

        CourseConflictGraph single = new CourseConflictGraph();
        single.addVertex("only");
        assertEquals(List.of(List.of("only")), Dfs.components(single));
    }

    @Test
    void componentsTreatDirectedEdgesAsConnections() {
        CourseConflictGraph graph = new CourseConflictGraph();
        graph.addEdge("a", "b"); // one direction only
        graph.addEdge("c", "b");

        assertEquals(1, Dfs.components(graph).size());
        assertEquals(3, Dfs.components(graph).get(0).size());
    }

    // ----------------------------------------------------------------- cycles

    @Test
    void selfLoopIsACycle() {
        CourseConflictGraph graph = new CourseConflictGraph();
        graph.addEdge("a", "a");

        assertTrue(Dfs.hasCycle(graph));
        assertEquals(List.of("a", "a"), Dfs.findCycle(graph));
    }

    @Test
    void twoCycleIsDetected() {
        CourseConflictGraph graph = new CourseConflictGraph();
        graph.addEdge("a", "b");
        graph.addEdge("b", "a");

        assertTrue(Dfs.hasCycle(graph));
        assertEquals(List.of("a", "b", "a"), Dfs.findCycle(graph));
    }

    @Test
    void threeCycleIsDetectedAndReportedInOrder() {
        CourseConflictGraph graph = new CourseConflictGraph();
        graph.addEdge("a", "b");
        graph.addEdge("b", "c");
        graph.addEdge("c", "a");

        assertTrue(Dfs.hasCycle(graph));
        assertEquals(List.of("a", "b", "c", "a"), Dfs.findCycle(graph));
    }

    @Test
    void cycleReportExcludesTheTailLeadingIntoIt() {
        CourseConflictGraph graph = new CourseConflictGraph();
        graph.addEdge("t", "a");
        graph.addEdge("a", "b");
        graph.addEdge("b", "a");

        assertEquals(List.of("a", "b", "a"), Dfs.findCycle(graph));
    }

    @Test
    void acyclicGraphsHaveNoCycle() {
        assertFalse(Dfs.hasCycle(diamond())); // shared descendant is not a cycle
        assertTrue(Dfs.findCycle(diamond()).isEmpty());
        assertFalse(Dfs.hasCycle(new CourseConflictGraph()));
    }

    @Test
    void cycleInASecondComponentIsFound() {
        CourseConflictGraph graph = new CourseConflictGraph();
        graph.addEdge("a", "b");
        graph.addEdge("x", "y");
        graph.addEdge("y", "x");

        assertEquals(List.of("x", "y", "x"), Dfs.findCycle(graph));
    }

    @Test
    void cycleDetectionHandlesLongChains() {
        assertFalse(Dfs.hasCycle(chain(10_000, false)));
        assertTrue(Dfs.hasCycle(chain(10_000, true)));
    }

    // ------------------------------------------------------------ reachability

    @Test
    void pathExistsFollowsDirection() {
        CourseConflictGraph graph = diamond();

        assertTrue(Dfs.pathExists(graph, "a", "e"));
        assertFalse(Dfs.pathExists(graph, "e", "a"));
        assertFalse(Dfs.pathExists(graph, "b", "c"));
        assertTrue(Dfs.pathExists(graph, "b", "b"));
    }

    @Test
    void pathExistsRejectsUnknownVertices() {
        CourseConflictGraph graph = diamond();
        assertThrows(NotFoundException.class, () -> Dfs.pathExists(graph, "a", "zzz"));
        assertThrows(NotFoundException.class, () -> Dfs.pathExists(graph, "zzz", "a"));
    }
}
