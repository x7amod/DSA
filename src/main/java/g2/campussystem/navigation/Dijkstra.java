package g2.campussystem.navigation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Dijkstra's shortest path on the campus graph.
 * Each round picks the closest unvisited building with a linear scan,
 * then updates its neighbours' distances. Distances must be positive.
 *
 * Ties: the building added first wins, so results are always the same.
 * The graph is never changed.
 *
 * Complexity: O(V^2) time, O(V) space.
 *
 * @author Zahra Almosawi 202305120
 */
public final class Dijkstra {

    private static final int INFINITY = Integer.MAX_VALUE;

    private Dijkstra() {
    }

    /**
     * Shortest distance and predecessor for every building reachable from the source.
     *
     * @throws g2.campussystem.shared.NotFoundException if the source is unknown
     */
    public static DijkstraResult dijkstra(CampusGraph graph, String sourceId) {
        Objects.requireNonNull(graph, "graph");
        graph.getBuilding(sourceId);   // throws if unknown

        // Give each building an array index.
        List<String> ids = graph.buildingIds();
        int n = ids.size();
        Map<String, Integer> indexOf = new HashMap<>();
        for (int i = 0; i < n; i++) {
            indexOf.put(ids.get(i), i);
        }

        int[] dist = new int[n];
        int[] prev = new int[n];
        boolean[] visited = new boolean[n];
        Arrays.fill(dist, INFINITY);
        Arrays.fill(prev, -1);
        dist[indexOf.get(sourceId)] = 0;

        for (int round = 0; round < n; round++) {
            // Find the closest unvisited building (on a tie, the lower index wins).
            int current = -1;
            for (int i = 0; i < n; i++) {
                if (!visited[i] && dist[i] != INFINITY && (current == -1 || dist[i] < dist[current])) {
                    current = i;
                }
            }
            if (current == -1) {
                break;   // the rest are unreachable
            }
            visited[current] = true;

            for (Edge edge : graph.neighborsOf(ids.get(current))) {
                int next = indexOf.get(edge.getTo());
                if (visited[next]) {
                    continue;
                }
                int candidate = dist[current] + edge.getWeight();
                if (candidate < dist[next]) {   // "<" keeps the first route on a tie
                    dist[next] = candidate;
                    prev[next] = current;
                }
            }
        }

        Map<String, Integer> distances = new LinkedHashMap<>();
        Map<String, String> predecessors = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            if (dist[i] != INFINITY) {
                distances.put(ids.get(i), dist[i]);
                if (prev[i] != -1) {
                    predecessors.put(ids.get(i), ids.get(prev[i]));
                }
            }
        }
        return new DijkstraResult(sourceId, distances, predecessors);
    }

    /**
     * Shortest route between two buildings, or an empty route if unreachable.
     *
     * @throws g2.campussystem.shared.NotFoundException if a building is unknown
     */
    public static Route shortestPath(CampusGraph graph, String fromId, String toId) {
        Objects.requireNonNull(graph, "graph");
        graph.getBuilding(toId);   // throws if unknown
        DijkstraResult result = dijkstra(graph, fromId);
        if (!result.isReachable(toId)) {
            return Route.empty();
        }

        // Follow the predecessors back from the destination, then reverse.
        List<String> path = new ArrayList<>();
        for (String at = toId; at != null; at = result.getPredecessors().get(at)) {
            path.add(at);
        }
        Collections.reverse(path);
        return new Route(path, result.getDistances().get(toId));
    }

    /**
     * Shortest distance in meters, or -1 if unreachable.
     *
     * @throws g2.campussystem.shared.NotFoundException if a building is unknown
     */
    public static int distanceTo(CampusGraph graph, String fromId, String toId) {
        return shortestPath(graph, fromId, toId).getTotalDistance();
    }
}
