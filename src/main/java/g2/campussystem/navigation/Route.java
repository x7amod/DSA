package g2.campussystem.navigation;

import java.util.List;
import java.util.Objects;

/**
 * A route: building ids in travel order and the total distance in meters.
 * If there is no route, the path is empty and the distance is -1.
 *
 * @author Zahra Almosawi 202305120
 */
public final class Route {

    /** Distance of an empty route. */
    public static final int NO_ROUTE = -1;

    private static final Route EMPTY = new Route(List.of(), NO_ROUTE);

    private final List<String> path;
    private final int totalDistance;

    public Route(List<String> path, int totalDistance) {
        this.path = List.copyOf(Objects.requireNonNull(path, "path"));
        this.totalDistance = totalDistance;
    }

    /** The route used when there is no route. */
    public static Route empty() {
        return EMPTY;
    }

    /** True if there is no route. */
    public boolean isEmpty() {
        return path.isEmpty();
    }

    /** Building ids from start to end (read-only). */
    public List<String> getPath() {
        return path;
    }

    /** Total distance in meters, or -1 if empty. */
    public int getTotalDistance() {
        return totalDistance;
    }

    /** Number of walkways walked, or 0 if empty. */
    public int getStopCount() {
        return isEmpty() ? 0 : path.size() - 1;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Route other)) {
            return false;
        }
        return totalDistance == other.totalDistance && path.equals(other.path);
    }

    @Override
    public int hashCode() {
        return Objects.hash(path, totalDistance);
    }

    @Override
    public String toString() {
        if (isEmpty()) {
            return "No route";
        }
        return String.join(" -> ", path) + " (" + totalDistance + " m)";
    }
}
