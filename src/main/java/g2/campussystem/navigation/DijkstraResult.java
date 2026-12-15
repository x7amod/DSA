package g2.campussystem.navigation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Result of Dijkstra from one building: the distance to each reachable
 * building and the building before it on the route (its predecessor).
 *
 * @author Zahra Almosawi 202305120
 */
public final class DijkstraResult {

    private final String sourceId;
    private final Map<String, Integer> distances;
    private final Map<String, String> predecessors;

    DijkstraResult(String sourceId, Map<String, Integer> distances, Map<String, String> predecessors) {
        this.sourceId = Objects.requireNonNull(sourceId, "sourceId");
        this.distances = Collections.unmodifiableMap(new LinkedHashMap<>(distances));
        this.predecessors = Collections.unmodifiableMap(new LinkedHashMap<>(predecessors));
    }

    /** The starting building. */
    public String getSourceId() {
        return sourceId;
    }

    /** Distance in meters to each reachable building (read-only). */
    public Map<String, Integer> getDistances() {
        return distances;
    }

    /** The building before each one on its shortest route (read-only). */
    public Map<String, String> getPredecessors() {
        return predecessors;
    }

    /** True if the building can be reached. */
    public boolean isReachable(String buildingId) {
        return distances.containsKey(buildingId);
    }
}
