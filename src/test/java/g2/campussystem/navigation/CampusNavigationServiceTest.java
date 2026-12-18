package g2.campussystem.navigation;

import static g2.campussystem.shared.TestFixtures.ENGINEERING;
import static g2.campussystem.shared.TestFixtures.LIBRARY;
import static g2.campussystem.shared.TestFixtures.SCIENCE;
import static g2.campussystem.shared.TestFixtures.STUDENT_CENTER;
import static org.junit.jupiter.api.Assertions.*;

import g2.campussystem.shared.Building;
import g2.campussystem.shared.DuplicateIdException;
import g2.campussystem.shared.NotFoundException;
import g2.campussystem.shared.TestFixtures;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests the behavior of CampusNavigationService on the shared campus defined
 * in NavigationFixtures. The cases exercise map management, route search,
 * route descriptions, reachability and navigation history.
 *
 * @author Zahra Almosawi 202305120
 */
class CampusNavigationServiceTest {

    private static final String MISSING = "B-MARS";

    // Integration scenario

    @Test
    void fullJourneyThroughTheService() {
        // The map is assembled entirely through the service API rather than
        // injected from a shared fixture.
        CampusNavigationService nav = new CampusNavigationService();
        for (Building building : TestFixtures.buildings()) {
            nav.addBuilding(building);
        }
        nav.addPath(STUDENT_CENTER, LIBRARY, 120);
        nav.addPath(STUDENT_CENTER, SCIENCE, 300);
        nav.addPath(LIBRARY, SCIENCE, 150);
        nav.addPath(LIBRARY, ENGINEERING, 400);
        nav.addPath(SCIENCE, ENGINEERING, 100);

        // Route lookup is checked for path, distance, stop count and description.
        Route route = nav.findRoute(STUDENT_CENTER, ENGINEERING);
        assertEquals(List.of(STUDENT_CENTER, LIBRARY, SCIENCE, ENGINEERING), route.getPath());
        assertEquals(370, route.getTotalDistance());
        assertEquals(3, route.getStopCount());
        assertEquals("Student Center -> Library -> Science Block -> Engineering Hall (370 m)",
                nav.describeRoute(route));

        // Two visits populate the history, and one back step returns to the
        // previous location.
        nav.walkTo(STUDENT_CENTER);
        nav.walkTo(ENGINEERING);
        assertEquals(ENGINEERING, nav.currentLocation());
        assertEquals(List.of(STUDENT_CENTER, ENGINEERING), nav.history());

        assertEquals(STUDENT_CENTER, nav.goBack());
        assertEquals(STUDENT_CENTER, nav.currentLocation());
        assertEquals(List.of(STUDENT_CENTER), nav.history());
    }

    // Map management

    @Test
    void mapChangesGoThroughToTheGraph() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());

        nav.addPath(STUDENT_CENTER, ENGINEERING, 200);   // A new direct walkway changes the shortest route.
        assertEquals(200, nav.findRoute(STUDENT_CENTER, ENGINEERING).getTotalDistance());

        nav.removeBuilding(LIBRARY);
        assertFalse(nav.hasBuilding(LIBRARY));
        assertThrows(NotFoundException.class, () -> nav.findRoute(LIBRARY, SCIENCE));
        assertEquals(List.of(SCIENCE, ENGINEERING), nav.findRoute(SCIENCE, ENGINEERING).getPath());
    }

    @Test
    void invalidMapChangesAreRejected() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());

        assertThrows(DuplicateIdException.class,
                () -> nav.addBuilding(new Building(LIBRARY, "Library 2", "")));
        assertThrows(NotFoundException.class, () -> nav.addPath(LIBRARY, MISSING, 10));
        assertThrows(IllegalArgumentException.class, () -> nav.addPath(LIBRARY, SCIENCE, 0));
        assertThrows(NotFoundException.class, () -> nav.removeBuilding(MISSING));
    }

    // Route search

    @Test
    void findRouteGivesDistanceAndStopsInOrder() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());

        Route route = nav.findRoute(LIBRARY, ENGINEERING);

        assertEquals(List.of(LIBRARY, SCIENCE, ENGINEERING), route.getPath());
        assertEquals(250, route.getTotalDistance());
        assertEquals(2, route.getStopCount());
    }

    @Test
    void findRouteToTheSameBuildingHasNoStops() {
        Route route = new CampusNavigationService(NavigationFixtures.campus()).findRoute(LIBRARY, LIBRARY);

        assertEquals(List.of(LIBRARY), route.getPath());
        assertEquals(0, route.getTotalDistance());
        assertEquals(0, route.getStopCount());
    }

    @Test
    void findRouteToAnUnreachableBuildingIsEmpty() {
        CampusNavigationService nav =
                new CampusNavigationService(NavigationFixtures.campusWithIsolatedBuilding());

        Route route = nav.findRoute(LIBRARY, NavigationFixtures.ISOLATED);

        assertTrue(route.isEmpty());
        assertEquals(0, route.getStopCount());
        assertEquals("No route", nav.describeRoute(route));
    }

    @Test
    void findRouteWithAnUnknownBuildingGivesAClearError() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());

        NotFoundException error = assertThrows(NotFoundException.class, () -> nav.findRoute(LIBRARY, MISSING));
        assertTrue(error.getMessage().contains(MISSING));
        assertThrows(NotFoundException.class, () -> nav.findRoute(MISSING, LIBRARY));
    }

    // Route descriptions

    @Test
    void describeRouteGivesTheExactText() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());

        assertEquals("Library -> Science Block -> Engineering Hall (250 m)",
                nav.describeRoute(nav.findRoute(LIBRARY, ENGINEERING)));
        assertEquals("Student Center -> Library (120 m)",
                nav.describeRoute(nav.findRoute(STUDENT_CENTER, LIBRARY)));
        assertEquals("Library (0 m)", nav.describeRoute(nav.findRoute(LIBRARY, LIBRARY)));
    }

    @Test
    void describeRouteIsTheSameEveryTime() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());
        Route route = nav.findRoute(STUDENT_CENTER, ENGINEERING);

        assertEquals(nav.describeRoute(route), nav.describeRoute(route));
    }

    // Reachable buildings

    @Test
    void reachableBuildingsAreInBfsOrderWithoutTheStart() {
        CampusNavigationService nav =
                new CampusNavigationService(NavigationFixtures.campusWithIsolatedBuilding());

        assertEquals(List.of(LIBRARY, SCIENCE, ENGINEERING), nav.reachableBuildings(STUDENT_CENTER));
        assertTrue(nav.reachableBuildings(NavigationFixtures.ISOLATED).isEmpty());
        assertThrows(NotFoundException.class, () -> nav.reachableBuildings(MISSING));
    }

    // Walking and history

    @Test
    void walkToRecordsEachVisitExactlyOnce() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());

        Building library = nav.walkTo(LIBRARY);
        nav.walkTo(SCIENCE);

        assertEquals("Library", library.getName());
        assertEquals(SCIENCE, nav.currentLocation());
        assertEquals(List.of(LIBRARY, SCIENCE), nav.history());
    }

    @Test
    void walkToAnUnknownBuildingIsRejectedAndNotRecorded() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());
        nav.walkTo(LIBRARY);

        assertThrows(NotFoundException.class, () -> nav.walkTo(MISSING));

        assertEquals(LIBRARY, nav.currentLocation());
        assertEquals(List.of(LIBRARY), nav.history());
    }

    @Test
    void goBackAtTheFirstLocationDoesNothing() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());

        assertNull(nav.goBack());          // No location has been recorded yet.
        assertNull(nav.currentLocation());

        nav.walkTo(LIBRARY);
        assertFalse(nav.canGoBack());
        assertNull(nav.goBack());          // The first recorded building has no predecessor to return to.
        assertEquals(LIBRARY, nav.currentLocation());
        assertEquals(List.of(LIBRARY), nav.history());
    }

    @Test
    void repeatedGoBackWalksBackThroughTheHistory() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());
        nav.walkTo(STUDENT_CENTER);
        nav.walkTo(LIBRARY);
        nav.walkTo(SCIENCE);

        assertEquals(LIBRARY, nav.goBack());
        assertEquals(STUDENT_CENTER, nav.goBack());
        assertNull(nav.goBack());
        assertEquals(STUDENT_CENTER, nav.currentLocation());
    }

    @Test
    void clearHistoryForgetsEveryVisit() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());
        nav.walkTo(LIBRARY);
        nav.walkTo(SCIENCE);

        nav.clearHistory();

        assertNull(nav.currentLocation());
        assertTrue(nav.history().isEmpty());
    }

    @Test
    void historyIsACopy() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());
        nav.walkTo(LIBRARY);

        nav.history().clear();

        assertEquals(List.of(LIBRARY), nav.history());
    }

    @Test
    void routeQueriesDoNotChangeTheHistory() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());
        nav.walkTo(LIBRARY);

        nav.findRoute(STUDENT_CENTER, ENGINEERING);
        nav.reachableBuildings(SCIENCE);

        assertEquals(List.of(LIBRARY), nav.history());
    }

    // Remaining service behavior

    @Test
    void nullGraphIsRejected() {
        assertThrows(NullPointerException.class, () -> new CampusNavigationService(null));
    }

    @Test
    void newServiceStartsEmpty() {
        CampusNavigationService nav = new CampusNavigationService();

        assertFalse(nav.hasBuilding(LIBRARY));
        assertNull(nav.currentLocation());
        assertFalse(nav.canGoBack());
        assertTrue(nav.history().isEmpty());
        assertThrows(NotFoundException.class, () -> nav.walkTo(LIBRARY));
    }

    @Test
    void hasBuildingIsTrueOnlyForBuildingsOnTheMap() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());

        assertTrue(nav.hasBuilding(LIBRARY));
        assertFalse(nav.hasBuilding(MISSING));
    }

    @Test
    void canGoBackIsTrueAfterTwoWalks() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());
        nav.walkTo(LIBRARY);
        nav.walkTo(SCIENCE);

        assertTrue(nav.canGoBack());
    }

    @Test
    void describeRouteRejectsNullAndUnknownBuildings() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());

        assertThrows(NullPointerException.class, () -> nav.describeRoute(null));
        assertThrows(NotFoundException.class,
                () -> nav.describeRoute(new Route(List.of(LIBRARY, MISSING), 10)));
    }

    @Test
    void clearHistoryOnAnEmptyHistoryIsSafe() {
        CampusNavigationService nav = new CampusNavigationService(NavigationFixtures.campus());

        nav.clearHistory();

        assertTrue(nav.history().isEmpty());
    }
}
