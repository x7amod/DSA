package g2.campussystem.navigation;

import g2.campussystem.shared.Building;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Facade for the navigation module: the only class other modules should call.
 * It passes work to CampusGraph, Dijkstra, BreadthFirstSearch and
 * NavigationHistory, and keeps only the map and the student's history.
 * Nothing is printed; results are returned.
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

    /** Starts with an empty map. */
    public CampusNavigationService() {
        this(new CampusGraph());
    }

    /** Starts with an existing map. */
    public CampusNavigationService(CampusGraph graph) {
        this.graph = Objects.requireNonNull(graph, "graph");
    }

    // ---------- map ----------

    /** Adds a building to the map. */
    public void addBuilding(Building building) {
        graph.addBuilding(building);
    }

    /** Adds a two-way walkway, or updates its distance. */
    public void addPath(String fromId, String toId, int meters) {
        graph.addPath(fromId, toId, meters);
    }

    /**
     * Removes a building and its walkways. Past visits stay in the history
     * as a record.
     */
    public void removeBuilding(String id) {
        graph.removeBuilding(id);
    }

    /** True if the building is on the map. */
    public boolean hasBuilding(String id) {
        return graph.hasBuilding(id);
    }

    // ---------- routes ----------

    /**
     * Shortest route, with its distance and stop count.
     * An empty route means the destination cannot be reached.
     *
     * @throws g2.campussystem.shared.NotFoundException if a building is unknown
     */
    public Route findRoute(String fromId, String toId) {
        return Dijkstra.shortestPath(graph, fromId, toId);
    }

    /**
     * Buildings reachable from fromId, nearest first (BFS order), not
     * including fromId itself.
     *
     * @throws g2.campussystem.shared.NotFoundException if the building is unknown
     */
    public List<String> reachableBuildings(String fromId) {
        List<String> order = BreadthFirstSearch.bfs(graph, fromId);
        return new ArrayList<>(order.subList(1, order.size()));   // drop the start
    }

    /**
     * A route as readable text using building names,
     * e.g. "Library -> Science Block -> Engineering Hall (250 m)".
     * An empty route gives "No route".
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

    // ---------- walking and history ----------

    /**
     * Walks to a building: it becomes the current location and is recorded
     * in the history exactly once.
     *
     * @throws g2.campussystem.shared.NotFoundException if the building is unknown
     */
    public Building walkTo(String buildingId) {
        Building building = graph.getBuilding(buildingId);   // throws if unknown
        history.recordVisit(buildingId);
        return building;
    }

    /**
     * Goes back to the previous building and returns its id.
     * At the first building (or before any walk) nothing changes and null
     * is returned.
     */
    public String goBack() {
        return history.back();
    }

    /** True if goBack() would move. */
    public boolean canGoBack() {
        return history.canGoBack();
    }

    /** The current building id, or null before the first walk. */
    public String currentLocation() {
        return history.currentLocation();
    }

    /** Visited building ids from oldest to newest, as a new list. */
    public List<String> history() {
        return history.snapshot();
    }

    /** Forgets every visit. */
    public void clearHistory() {
        history.clearHistory();
    }
}
