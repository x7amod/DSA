package g2.campussystem.navigation;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;

/**
 * Performs breadth-first search (BFS) on the campus graph. The search visits
 * buildings one level at a time: first those one walkway away, then those two
 * walkways away, and so on, without considering edge distances. A visited set
 * ensures that each building is processed at most once, so cycles in the
 * graph do not cause repeated work. Neighbours are examined in the order in
 * which they were added to the graph.
 *
 * The running time is O(V + E) for V buildings and E walkways, and the
 * additional space used is O(V).
 *
 * @author Zahra Almosawi 202305120
 */
public final class BreadthFirstSearch {

    private BreadthFirstSearch() {
    }

    /**
     * Returns the buildings in the order in which breadth-first search visits
     * them, starting from startId. The starting building appears first, and
     * buildings closer to it generally appear before farther ones.
     *
     * @throws g2.campussystem.shared.NotFoundException if the start is unknown
     */
    public static List<String> bfs(CampusGraph graph, String startId) {
        return new ArrayList<>(levels(graph, startId).keySet());
    }

    /**
     * Returns every building reachable from startId, including startId
     * itself, in breadth-first visit order.
     *
     * @throws g2.campussystem.shared.NotFoundException if the start is unknown
     */
    public static Set<String> reachableFrom(CampusGraph graph, String startId) {
        return new LinkedHashSet<>(levels(graph, startId).keySet());
    }

    /**
     * Returns the number of walkways on the route with the fewest stops
     * between the two buildings, or -1 if no route exists. Because the search
     * ignores edge weights, this value counts hops rather than metres.
     *
     * @throws g2.campussystem.shared.NotFoundException if a building is unknown
     */
    public static int hopDistance(CampusGraph graph, String startId, String targetId) {
        Objects.requireNonNull(graph, "graph");
        graph.getBuilding(targetId);   // throws when the building is unknown
        Integer hops = levels(graph, startId).get(targetId);
        return hops == null ? -1 : hops;
    }

    /**
     * Returns true if every building can be reached from every other
     * building. An empty graph and a graph with a single building are both
     * treated as connected, since no pair of buildings is left unreachable.
     */
    public static boolean isConnected(CampusGraph graph) {
        Objects.requireNonNull(graph, "graph");
        if (graph.buildingCount() == 0) {
            return true;
        }
        String first = graph.buildingIds().get(0);
        return levels(graph, first).size() == graph.buildingCount();
    }

    /**
     * Runs the breadth-first search itself. The returned map contains each
     * reachable building and its number of hops from startId, in visit order.
     */
    private static Map<String, Integer> levels(CampusGraph graph, String startId) {
        Objects.requireNonNull(graph, "graph");
        graph.getBuilding(startId);   // throws when the building is unknown

        Set<String> visited = new HashSet<>();
        Queue<String> queue = new ArrayDeque<>();            // first-in, first-out order
        Map<String, Integer> hops = new LinkedHashMap<>();   // preserves visit order

        visited.add(startId);
        queue.add(startId);
        hops.put(startId, 0);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            for (Edge edge : graph.neighborsOf(current)) {
                String next = edge.getTo();
                if (visited.add(next)) {   // returns false when already visited
                    hops.put(next, hops.get(current) + 1);
                    queue.add(next);
                }
            }
        }
        return hops;
    }
}
