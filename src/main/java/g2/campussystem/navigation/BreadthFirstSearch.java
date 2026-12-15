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
 * Breadth-first search on the campus graph.
 * Visits buildings level by level (1 walkway away, then 2, and so on),
 * ignoring distances. A visited set makes sure each building is visited
 * once, so cycles are safe. Neighbours are visited in the order they were added.
 *
 * Complexity: O(V + E) time, O(V) space.
 *
 * @author Zahra Almosawi 202305120
 */
public final class BreadthFirstSearch {

    private BreadthFirstSearch() {
    }

    /**
     * Buildings in the order BFS visits them, starting from startId.
     *
     * @throws g2.campussystem.shared.NotFoundException if the start is unknown
     */
    public static List<String> bfs(CampusGraph graph, String startId) {
        return new ArrayList<>(levels(graph, startId).keySet());
    }

    /**
     * Every building reachable from startId, including itself, in visit order.
     *
     * @throws g2.campussystem.shared.NotFoundException if the start is unknown
     */
    public static Set<String> reachableFrom(CampusGraph graph, String startId) {
        return new LinkedHashSet<>(levels(graph, startId).keySet());
    }

    /**
     * Number of walkways on the route with the fewest stops, or -1 if unreachable.
     *
     * @throws g2.campussystem.shared.NotFoundException if a building is unknown
     */
    public static int hopDistance(CampusGraph graph, String startId, String targetId) {
        Objects.requireNonNull(graph, "graph");
        graph.getBuilding(targetId);   // throws if unknown
        Integer hops = levels(graph, startId).get(targetId);
        return hops == null ? -1 : hops;
    }

    /**
     * True if every building can be reached from every other one.
     * An empty graph and a single building count as connected.
     */
    public static boolean isConnected(CampusGraph graph) {
        Objects.requireNonNull(graph, "graph");
        if (graph.buildingCount() == 0) {
            return true;
        }
        String first = graph.buildingIds().get(0);
        return levels(graph, first).size() == graph.buildingCount();
    }

    /** The BFS itself: each reachable building and its number of hops, in visit order. */
    private static Map<String, Integer> levels(CampusGraph graph, String startId) {
        Objects.requireNonNull(graph, "graph");
        graph.getBuilding(startId);   // throws if unknown

        Set<String> visited = new HashSet<>();
        Queue<String> queue = new ArrayDeque<>();            // FIFO
        Map<String, Integer> hops = new LinkedHashMap<>();   // keeps visit order

        visited.add(startId);
        queue.add(startId);
        hops.put(startId, 0);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            for (Edge edge : graph.neighborsOf(current)) {
                String next = edge.getTo();
                if (visited.add(next)) {   // false if already seen
                    hops.put(next, hops.get(current) + 1);
                    queue.add(next);
                }
            }
        }
        return hops;
    }
}
