package g2.campussystem.navigation;

import g2.campussystem.shared.Building;
import g2.campussystem.shared.DuplicateIdException;
import g2.campussystem.shared.NotFoundException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The campus map as a graph.
 * Buildings are the vertices. Walkways are the edges, with a distance in meters.
 * Walkways go both ways.
 *
 * Each building keeps a map of its neighbours (adjacency list), so a walkway
 * can be found, added or updated in O(1) and is never added twice.
 *
 * Complexity (V = buildings, E = walkways, deg = walkways at one building):
 *   add building:    O(1)
 *   add path:        O(1)
 *   remove building: O(V + E)
 *   neighbours:      O(deg)
 *
 * @author Zahra Almosawi 202305120
 */
public final class CampusGraph {

    private final Map<String, Building> buildings = new LinkedHashMap<>();
    private final Map<String, Map<String, Edge>> adjacency = new LinkedHashMap<>();
    private int pathCount;

    /**
     * Adds a building as a new vertex with no walkways. O(1).
     *
     * @throws NullPointerException if {@code building} is null
     * @throws DuplicateIdException if a building with the same id is already in the graph
     */
    public void addBuilding(Building building) {
        Objects.requireNonNull(building, "building");
        String id = building.getId();
        if (buildings.containsKey(id)) {
            throw new DuplicateIdException(id);
        }
        buildings.put(id, building);
        adjacency.put(id, new LinkedHashMap<>());
    }

    /**
     * Removes a building and every walkway that touches it. O(deg), which is
     * within the O(V + E) bound.
     *
     * @throws NotFoundException if the building is not in the graph
     */
    public void removeBuilding(String id) {
        requireBuilding(id);
        Map<String, Edge> edges = adjacency.remove(id);
        for (String neighbour : edges.keySet()) {
            adjacency.get(neighbour).remove(id);
        }
        pathCount -= edges.size();
        buildings.remove(id);
    }

    /**
     * Adds a two-way walkway between two buildings. If the walkway already
     * exists, its weight is updated once in each direction; no duplicate edge
     * is added. O(1).
     *
     * @param weight walking distance in metres, must be &gt; 0
     * @throws NotFoundException if either building is not in the graph
     * @throws IllegalArgumentException if both ids are the same (a self-loop) or {@code weight} &lt;= 0
     */
    public void addPath(String fromId, String toId, int weight) {
        requireBuilding(fromId);
        requireBuilding(toId);
        if (fromId.equals(toId)) {
            throw new IllegalArgumentException(
                    "a path must join two different buildings, got a self-loop on " + fromId);
        }
        // Both edges are created before the graph changes, so a bad weight leaves it untouched.
        Edge forward = new Edge(toId, weight);
        Edge backward = new Edge(fromId, weight);

        boolean isNew = adjacency.get(fromId).put(toId, forward) == null;
        adjacency.get(toId).put(fromId, backward);
        if (isNew) {
            pathCount++;
        }
    }

    /**
     * Removes the walkway between two buildings in both directions. O(1).
     *
     * @return true if a walkway was removed, false if there was none
     * @throws NotFoundException if either building is not in the graph
     */
    public boolean removePath(String fromId, String toId) {
        requireBuilding(fromId);
        requireBuilding(toId);
        boolean removed = adjacency.get(fromId).remove(toId) != null;
        adjacency.get(toId).remove(fromId);
        if (removed) {
            pathCount--;
        }
        return removed;
    }

    /**
     * Whether a building with this id is in the graph. O(1).
     *
     * @throws NullPointerException if {@code id} is null
     */
    public boolean hasBuilding(String id) {
        Objects.requireNonNull(id, "id");
        return buildings.containsKey(id);
    }

    /**
     * Looks up a building by id. O(1).
     *
     * @throws NotFoundException if the building is not in the graph
     */
    public Building getBuilding(String id) {
        requireBuilding(id);
        return buildings.get(id);
    }

    /**
     * Whether a walkway joins the two buildings. O(1).
     *
     * @throws NotFoundException if either building is not in the graph
     */
    public boolean hasPath(String fromId, String toId) {
        requireBuilding(fromId);
        requireBuilding(toId);
        return adjacency.get(fromId).containsKey(toId);
    }

    /**
     * The walkways leaving a building, in the order they were added. The list
     * is a defensive copy: changing it does not change the graph. O(deg).
     *
     * @throws NotFoundException if the building is not in the graph
     */
    public List<Edge> neighborsOf(String id) {
        requireBuilding(id);
        return new ArrayList<>(adjacency.get(id).values());
    }

    /**
     * The distance in metres of the walkway joining two buildings. O(1).
     *
     * @throws NotFoundException if either building is not in the graph, or no walkway joins them
     */
    public int weightBetween(String fromId, String toId) {
        requireBuilding(fromId);
        requireBuilding(toId);
        Edge edge = adjacency.get(fromId).get(toId);
        if (edge == null) {
            throw new NotFoundException("No path between '" + fromId + "' and '" + toId + "'");
        }
        return edge.getWeight();
    }

    /** Building ids in the order they were added, as a copy. O(V). */
    public List<String> buildingIds() {
        return new ArrayList<>(buildings.keySet());
    }

    /** Number of buildings (vertices). O(1). */
    public int buildingCount() {
        return buildings.size();
    }

    /** Number of two-way walkways; each counts once, not once per direction. O(1). */
    public int pathCount() {
        return pathCount;
    }

    private void requireBuilding(String id) {
        Objects.requireNonNull(id, "id");
        if (!buildings.containsKey(id)) {
            throw new NotFoundException("building", id);
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("Campus map:\n");
        for (Map.Entry<String, Map<String, Edge>> entry : adjacency.entrySet()) {
            sb.append("  ").append(entry.getKey()).append(' ')
                    .append(entry.getValue().values()).append('\n');
        }
        return sb.toString();
    }
}
