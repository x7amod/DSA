package g2.campussystem.navigation;

import java.util.List;
import java.util.Objects;

/**
 * Represents a route as a sequence of building ids in travel order together
 * with the total distance in metres. When no route exists, the path is empty
 * and the distance is -1.
 *
 * @author Zahra Almosawi 202305120
 */
public final class Route {

    /** Distance value used for an empty route. */
    public static final int NO_ROUTE = -1;

    private static final Route EMPTY = new Route(List.of(), NO_ROUTE);

    private final List<String> path;
    private final int totalDistance;

    public Route(List<String> path, int totalDistance) {
        this.path = List.copyOf(Objects.requireNonNull(path, "path"));
        this.totalDistance = totalDistance;
    }

    /** Returns the shared route instance that represents the absence of a route. */
    public static Route empty() {
        return EMPTY;
    }

    /** Returns true if this route contains no buildings. */
    public boolean isEmpty() {
        return path.isEmpty();
    }

    /** Returns the building ids from start to end as a read-only list. */
    public List<String> getPath() {
        return path;
    }

    /** Returns the total distance in metres, or -1 for an empty route. */
    public int getTotalDistance() {
        return totalDistance;
    }

    /** Returns the number of walkways traversed, or 0 if the route is empty. */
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
