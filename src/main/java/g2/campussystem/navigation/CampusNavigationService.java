package g2.campussystem.navigation;

import g2.campussystem.shared.Building;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Provides a facade for the navigation module and is the only class that
 * other modules should call. It delegates work to CampusGraph, Dijkstra,
 * BreadthFirstSearch, and NavigationHistory, while retaining only the map and
 * the student's visit history. The class prints nothing; results are returned
 * to the caller instead.
 *
 * Complexity (V = buildings, E = walkways, n = visits):
 *   addBuilding, addPath, walkTo, goBack: O(1) amortized
 *   removeBuilding: O(V + E)
 *   findRoute: O(V^2) (Dijkstra)
 *   reachableBuildings: O(V + E) (BFS)
 *   describeRoute: O(k), k = buildings on the route
 *   history: O(n)
 *
 * @author Zahra Almosawi 202305120
 */
public final class CampusNavigationService {

    private final CampusGraph graph;
    private final NavigationHistory history = new NavigationHistory();

    /**
     * Creates a service with an empty map.
     */
    public CampusNavigationService() {
        this(new CampusGraph());
    }

    /**
     * Creates a service that operates on the given map.
     */
    public CampusNavigationService(CampusGraph graph) {
        this.graph = Objects.requireNonNull(graph, "graph");
    }

    // Map operations

    /** Adds a building to the underlying map. */
    public void addBuilding(Building building) {
        graph.addBuilding(building);
    }

    /** Adds an undirected walkway, or updates its distance if it already exists. */
    public void addPath(String fromId, String toId, int meters) {
        graph.addPath(fromId, toId, meters);
    }

    /**
     * Removes a building and all of its walkways. Past visits remain in the
     * history as a record of where the student has been.
     */
    public void removeBuilding(String id) {
        graph.removeBuilding(id);
    }

    /** Returns true if the building is present on the map. */
    public boolean hasBuilding(String id) {
        return graph.hasBuilding(id);
    }

    // Route operations

    /**
     * Returns the shortest route between two buildings, including its total
     * distance and stop count. An empty route indicates that the destination
     * cannot be reached.
     *
     * @throws g2.campussystem.shared.NotFoundException if a building is unknown
     */
    public Route findRoute(String fromId, String toId) {
        return Dijkstra.shortestPath(graph, fromId, toId);
    }

    /**
     * Returns the buildings reachable from fromId, ordered from nearest to
     * farthest according to breadth-first search. The starting building itself
     * is not included in the result.
     *
     * @throws g2.campussystem.shared.NotFoundException if the building is unknown
     */
    public List<String> reachableBuildings(String fromId) {
        List<String> order = BreadthFirstSearch.bfs(graph, fromId);
        return new ArrayList<>(order.subList(1, order.size()));   // remove the starting building
    }

    /**
     * Formats a route as readable text using building names, for example,
     * "Library -> Science Block -> Engineering Hall (250 m)". An empty route is
     * rendered as "No route".
     *
     * @throws g2.campussystem.shared.NotFoundException if a building on the route is unknown
     */
    public String describeRoute(Route route) {
        Objects.requireNonNull(route, "route");
        if (route.isEmpty()) {
            return "No route";
        }
        List<String> names = new ArrayList<>();
        for (String id : route.getPath()) {
            names.add(graph.getBuilding(id).getName());
        }
        return String.join(" -> ", names) + " (" + route.getTotalDistance() + " m)";
    }

    // Walking and history operations

    /**
     * Records a walk to the given building: the building becomes the current
     * location and is added to the visit history exactly once.
     *
     * @throws g2.campussystem.shared.NotFoundException if the building is unknown
     */
    public Building walkTo(String buildingId) {
        Building building = graph.getBuilding(buildingId);   // throws when the building is unknown
        history.recordVisit(buildingId);
        return building;
    }

    /**
     * Moves back to the previous building and returns its id. At the first
     * building, or before any walk has been recorded, nothing changes and null
     * is returned.
     */
    public String goBack() {
        return history.back();
    }

    /** Returns true if calling goBack() would change the current location. */
    public boolean canGoBack() {
        return history.canGoBack();
    }

    /** Returns the current building id, or null before the first walk. */
    public String currentLocation() {
        return history.currentLocation();
    }

    /** Returns the visited building ids from oldest to newest as a new list. */
    public List<String> history() {
        return history.snapshot();
    }

    /** Removes all recorded visits. */
    public void clearHistory() {
        history.clearHistory();
    }
}
