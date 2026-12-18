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
 * Implements Dijkstra's shortest-path algorithm on the campus graph. In each
 * round, the algorithm selects the closest unvisited building using a linear
 * scan and then relaxes the distances of its neighbours. Edge weights must be
 * positive for the algorithm to remain valid.
 *
 * Ties are resolved in favour of the building that was added first, so the
 * computed result is deterministic. The graph itself is never modified.
 *
 * The running time is O(V^2) for V buildings, and the space used is O(V).
 *
 * @author Zahra Almosawi 202305120
 */
public final class Dijkstra {

    private static final int INFINITY = Integer.MAX_VALUE;

    private Dijkstra() {
    }

    /**
     * Computes the shortest distance from the source to every reachable
     * building together with each building's predecessor on that shortest
     * path.
     *
     * @throws g2.campussystem.shared.NotFoundException if the source is unknown
     */
    public static DijkstraResult dijkstra(CampusGraph graph, String sourceId) {
        Objects.requireNonNull(graph, "graph");
        graph.getBuilding(sourceId);   // throws when the building is unknown

        // Assign each building a dense array index.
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
            // Select the closest unvisited building; ties go to the lower index.
            int current = -1;
            for (int i = 0; i < n; i++) {
                if (!visited[i] && dist[i] != INFINITY && (current == -1 || dist[i] < dist[current])) {
                    current = i;
                }
            }
            if (current == -1) {
                break;   // remaining buildings are unreachable
            }
            visited[current] = true;

            for (Edge edge : graph.neighborsOf(ids.get(current))) {
                int next = indexOf.get(edge.getTo());
                if (visited[next]) {
                    continue;
                }
                int candidate = dist[current] + edge.getWeight();
                if (candidate < dist[next]) {   // strict comparison keeps the first route on a tie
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
     * Returns the shortest route between two buildings, or an empty route if
     * the destination is unreachable.
     *
     * @throws g2.campussystem.shared.NotFoundException if a building is unknown
     */
    public static Route shortestPath(CampusGraph graph, String fromId, String toId) {
        Objects.requireNonNull(graph, "graph");
        graph.getBuilding(toId);   // throws when the building is unknown
        DijkstraResult result = dijkstra(graph, fromId);
        if (!result.isReachable(toId)) {
            return Route.empty();
        }

        // Trace predecessors from the destination to the source, then reverse the path.
        List<String> path = new ArrayList<>();
        for (String at = toId; at != null; at = result.getPredecessors().get(at)) {
            path.add(at);
        }
        Collections.reverse(path);
        return new Route(path, result.getDistances().get(toId));
    }

    /**
     * Returns the shortest distance in metres between two buildings, or -1 if
     * the destination is unreachable.
     *
     * @throws g2.campussystem.shared.NotFoundException if the building is unknown
     */
    public static int distanceTo(CampusGraph graph, String fromId, String toId) {
        return shortestPath(graph, fromId, toId).getTotalDistance();
    }
}
