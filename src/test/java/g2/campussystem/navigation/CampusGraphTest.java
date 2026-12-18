package g2.campussystem.navigation;

import static g2.campussystem.shared.TestFixtures.ENGINEERING;
import static g2.campussystem.shared.TestFixtures.LIBRARY;
import static g2.campussystem.shared.TestFixtures.SCIENCE;
import static g2.campussystem.shared.TestFixtures.STUDENT_CENTER;
import static org.junit.jupiter.api.Assertions.*;

import g2.campussystem.shared.Building;
import g2.campussystem.shared.DuplicateIdException;
import g2.campussystem.shared.NotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests the operations of CampusGraph together with the validation rules that
 * reject invalid input.
 *
 * @author Zahra Almosawi 202305120
 */
class CampusGraphTest {

    private static final String MISSING = "B-MARS";

    // Basic operations

    @Test
    void emptyGraphHasNoBuildingsOrPaths() {
        CampusGraph graph = new CampusGraph();

        assertEquals(0, graph.buildingCount());
        assertEquals(0, graph.pathCount());
        assertTrue(graph.buildingIds().isEmpty());
    }

    @Test
    void addBuildingAddsAVertexThatCanBeLookedUpById() {
        CampusGraph graph = new CampusGraph();
        Building library = new Building(LIBRARY, "Library", "");

        graph.addBuilding(library);

        assertTrue(graph.hasBuilding(LIBRARY));
        assertSame(library, graph.getBuilding(LIBRARY));
        assertEquals(1, graph.buildingCount());
        assertTrue(graph.neighborsOf(LIBRARY).isEmpty());
    }

    @Test
    void sharedCampusHasFourBuildingsAndFivePaths() {
        CampusGraph graph = NavigationFixtures.campus();

        assertEquals(4, graph.buildingCount());
        assertEquals(5, graph.pathCount());
        assertEquals(List.of(LIBRARY, ENGINEERING, SCIENCE, STUDENT_CENTER), graph.buildingIds());
        assertFalse(graph.hasBuilding(MISSING));
    }

    @Test
    void addPathIsUndirectedWithTheSameWeightBothWays() {
        CampusGraph graph = NavigationFixtures.campus();

        assertTrue(graph.hasPath(LIBRARY, SCIENCE));
        assertTrue(graph.hasPath(SCIENCE, LIBRARY));
        assertEquals(150, graph.weightBetween(LIBRARY, SCIENCE));
        assertEquals(150, graph.weightBetween(SCIENCE, LIBRARY));
        assertFalse(graph.hasPath(STUDENT_CENTER, ENGINEERING));
    }

    @Test
    void neighborsOfListsEveryWalkwayInInsertionOrder() {
        CampusGraph graph = NavigationFixtures.campus();

        List<Edge> edges = graph.neighborsOf(LIBRARY);

        assertEquals(List.of(STUDENT_CENTER, SCIENCE, ENGINEERING),
                edges.stream().map(Edge::getTo).toList());
        assertEquals(List.of(120, 150, 400),
                edges.stream().map(Edge::getWeight).toList());
    }

    @Test
    void neighborsOfReturnsADefensiveCopy() {
        CampusGraph graph = NavigationFixtures.campus();

        List<Edge> copy = graph.neighborsOf(LIBRARY);
        copy.clear();

        assertEquals(3, graph.neighborsOf(LIBRARY).size());
        assertNotSame(graph.neighborsOf(LIBRARY), graph.neighborsOf(LIBRARY));
    }

    @Test
    void addingAnExistingPathUpdatesTheWeightOnceWithoutDuplicates() {
        CampusGraph graph = NavigationFixtures.campus();

        graph.addPath(SCIENCE, LIBRARY, 90);   // Adding the same walkway in reverse order should update its weight.

        assertEquals(5, graph.pathCount());
        assertEquals(90, graph.weightBetween(LIBRARY, SCIENCE));
        assertEquals(90, graph.weightBetween(SCIENCE, LIBRARY));
        assertEquals(3, graph.neighborsOf(LIBRARY).size());
        assertEquals(3, graph.neighborsOf(SCIENCE).size());
    }

    @Test
    void removePathRemovesBothDirections() {
        CampusGraph graph = NavigationFixtures.campus();

        assertTrue(graph.removePath(LIBRARY, ENGINEERING));

        assertFalse(graph.hasPath(LIBRARY, ENGINEERING));
        assertFalse(graph.hasPath(ENGINEERING, LIBRARY));
        assertEquals(4, graph.pathCount());
    }

    @Test
    void removingAMissingPathReturnsFalseAndChangesNothing() {
        CampusGraph graph = NavigationFixtures.campus();

        assertFalse(graph.removePath(STUDENT_CENTER, ENGINEERING));
        assertEquals(5, graph.pathCount());
    }

    @Test
    void removeBuildingRemovesAllItsIncidentEdges() {
        CampusGraph graph = NavigationFixtures.campus();

        graph.removeBuilding(LIBRARY);

        assertFalse(graph.hasBuilding(LIBRARY));
        assertEquals(3, graph.buildingCount());
        assertEquals(2, graph.pathCount());   // Only the two walkways not connected to LIBRARY remain.
        for (String id : graph.buildingIds()) {
            assertTrue(graph.neighborsOf(id).stream().noneMatch(e -> e.getTo().equals(LIBRARY)));
        }
    }

    @Test
    void aRemovedBuildingCanBeAddedAgain() {
        CampusGraph graph = NavigationFixtures.campus();
        Building library = graph.getBuilding(LIBRARY);

        graph.removeBuilding(LIBRARY);
        graph.addBuilding(library);

        assertTrue(graph.hasBuilding(LIBRARY));
        assertTrue(graph.neighborsOf(LIBRARY).isEmpty());
    }

    // Rejection cases

    @Test
    void duplicateBuildingIdIsRejected() {
        CampusGraph graph = NavigationFixtures.campus();

        assertThrows(DuplicateIdException.class,
                () -> graph.addBuilding(new Building(LIBRARY, "Another Library", "")));
        assertEquals(4, graph.buildingCount());
        assertEquals("Library", graph.getBuilding(LIBRARY).getName());
    }

    @Test
    void unknownIdsAreRejectedByEveryOperation() {
        CampusGraph graph = NavigationFixtures.campus();

        assertThrows(NotFoundException.class, () -> graph.removeBuilding(MISSING));
        assertThrows(NotFoundException.class, () -> graph.addPath(LIBRARY, MISSING, 50));
        assertThrows(NotFoundException.class, () -> graph.addPath(MISSING, LIBRARY, 50));
        assertThrows(NotFoundException.class, () -> graph.removePath(LIBRARY, MISSING));
        assertThrows(NotFoundException.class, () -> graph.neighborsOf(MISSING));
        assertThrows(NotFoundException.class, () -> graph.weightBetween(LIBRARY, MISSING));
        assertThrows(NotFoundException.class, () -> graph.getBuilding(MISSING));
        assertThrows(NotFoundException.class, () -> graph.hasPath(MISSING, LIBRARY));
        assertEquals(4, graph.buildingCount());
        assertEquals(5, graph.pathCount());
    }

    @Test
    void weightBetweenBuildingsWithNoPathIsRejected() {
        CampusGraph graph = NavigationFixtures.campus();

        assertThrows(NotFoundException.class, () -> graph.weightBetween(STUDENT_CENTER, ENGINEERING));
    }

    @Test
    void selfLoopIsRejected() {
        CampusGraph graph = NavigationFixtures.campus();

        assertThrows(IllegalArgumentException.class, () -> graph.addPath(LIBRARY, LIBRARY, 10));
        assertTrue(graph.neighborsOf(LIBRARY).stream().noneMatch(e -> e.getTo().equals(LIBRARY)));
    }

    @Test
    void zeroOrNegativeWeightIsRejectedAndLeavesTheGraphUnchanged() {
        CampusGraph graph = NavigationFixtures.campus();

        assertThrows(IllegalArgumentException.class, () -> graph.addPath(STUDENT_CENTER, ENGINEERING, 0));
        assertThrows(IllegalArgumentException.class, () -> graph.addPath(LIBRARY, ENGINEERING, -5));

        assertFalse(graph.hasPath(STUDENT_CENTER, ENGINEERING));
        assertEquals(400, graph.weightBetween(LIBRARY, ENGINEERING));
        assertEquals(5, graph.pathCount());
    }

    @Test
    void nullArgumentsAreRejected() {
        CampusGraph graph = NavigationFixtures.campus();

        assertThrows(NullPointerException.class, () -> graph.addBuilding(null));
        assertThrows(NullPointerException.class, () -> graph.hasBuilding(null));
        assertThrows(NullPointerException.class, () -> graph.addPath(null, LIBRARY, 10));
    }

    @Test
    void edgeRejectsBlankTargetAndNonPositiveWeight() {
        assertThrows(IllegalArgumentException.class, () -> new Edge(" ", 10));
        assertThrows(IllegalArgumentException.class, () -> new Edge(LIBRARY, 0));
        assertEquals(10, new Edge(LIBRARY, 10).getWeight());
    }

    // Listing and text output

    @Test
    void buildingIdsReturnsACopy() {
        CampusGraph graph = NavigationFixtures.campus();

        graph.buildingIds().clear();

        assertEquals(4, graph.buildingIds().size());
    }

    @Test
    void toStringListsEveryBuildingAndItsWalkways() {
        CampusGraph graph = new CampusGraph();
        graph.addBuilding(new Building("B-A", "A", ""));
        graph.addBuilding(new Building("B-B", "B", ""));
        graph.addPath("B-A", "B-B", 30);

        assertEquals("Campus map:\n  B-A [-> B-B (30 m)]\n  B-B [-> B-A (30 m)]\n", graph.toString());
        assertEquals("Campus map:\n", new CampusGraph().toString());
    }
}
