package g2.campussystem.navigation;

import static g2.campussystem.shared.TestFixtures.ENGINEERING;
import static g2.campussystem.shared.TestFixtures.LIBRARY;
import static g2.campussystem.shared.TestFixtures.SCIENCE;
import static g2.campussystem.shared.TestFixtures.STUDENT_CENTER;

import g2.campussystem.shared.Building;
import g2.campussystem.shared.TestFixtures;

/**
 * The shared four-building campus from {@link TestFixtures}, joined by five
 * walkways (distances in meters):
 *
 * <pre>
 *   Student Center --120-- Library --400-- Engineering Hall
 *          \                  |                 /
 *           300              150             100
 *             \               |               /
 *              `-------- Science Block ------'
 * </pre>
 *
 * @author Zahra Almosawi 202305120
 */
final class NavigationFixtures {

    /** A building with no walkways, for "unreachable" cases. */
    static final String ISOLATED = "B-NEW";

    private NavigationFixtures() {
    }

    /** A fresh graph on every call, so tests cannot affect each other. */
    static CampusGraph campus() {
        CampusGraph graph = new CampusGraph();
        for (Building building : TestFixtures.buildings()) {
            graph.addBuilding(building);
        }
        graph.addPath(STUDENT_CENTER, LIBRARY, 120);
        graph.addPath(STUDENT_CENTER, SCIENCE, 300);
        graph.addPath(LIBRARY, SCIENCE, 150);
        graph.addPath(LIBRARY, ENGINEERING, 400);
        graph.addPath(SCIENCE, ENGINEERING, 100);
        return graph;
    }

    /** The campus plus one building with no walkways. */
    static CampusGraph campusWithIsolatedBuilding() {
        CampusGraph graph = campus();
        graph.addBuilding(new Building(ISOLATED, "New Annex", "Not connected yet"));
        return graph;
    }
}
