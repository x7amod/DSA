package g2.campussystem.navigation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Stores the result of Dijkstra's algorithm from one source building. It
 * holds the distance to each reachable building and the predecessor that
 * appears immediately before each building on its shortest route.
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

    /** Returns the starting building id. */
    public String getSourceId() {
        return sourceId;
    }

    /** Returns a read-only map from each reachable building id to its distance in metres. */
    public Map<String, Integer> getDistances() {
        return distances;
    }

    /** Returns a read-only map from each building id to the id of the building preceding it on its shortest route. */
    public Map<String, String> getPredecessors() {
        return predecessors;
    }

    /** Returns true if the given building can be reached from the source. */
    public boolean isReachable(String buildingId) {
        return distances.containsKey(buildingId);
    }
}
