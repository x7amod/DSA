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
 * Represents the campus map as a graph. Buildings form the vertices of the
 * graph, while walkways form the edges, each carrying a distance in metres.
 * Every walkway is undirected, so it can be travelled in both directions.
 *
 * Each building stores a map of its neighbours, an arrangement known as an
 * adjacency list. This structure allows a walkway to be found, added, or
 * updated in O(1) time and prevents duplicate entries between the same pair
 * of buildings.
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
     * Adds a building to the graph as a new, isolated vertex with no walkways.
     * The operation takes O(1) time.
     *
     * @throws NullPointerException if building is null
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
     * Removes a building together with every walkway incident to it. The cost
     * is O(deg) for that building's degree, which falls within the O(V + E)
     * bound.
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
     * Adds an undirected walkway between two buildings. If the walkway already
     * exists, its weight is updated in both directions without creating
     * duplicate edge objects. The operation takes O(1) time.
     *
     * @param weight walking distance in metres; it must be &gt; 0
     * @throws NotFoundException if either building is not in the graph
     * @throws IllegalArgumentException if both ids are the same (a self-loop) or weight &lt;= 0
     */
    public void addPath(String fromId, String toId, int weight) {
        requireBuilding(fromId);
        requireBuilding(toId);
        if (fromId.equals(toId)) {
            throw new IllegalArgumentException(
                    "a path must join two different buildings, got a self-loop on " + fromId);
        }
        // Construct both edges before mutating the graph so an invalid weight leaves it unchanged.
        Edge forward = new Edge(toId, weight);
        Edge backward = new Edge(fromId, weight);

        boolean isNew = adjacency.get(fromId).put(toId, forward) == null;
        adjacency.get(toId).put(fromId, backward);
        if (isNew) {
            pathCount++;
        }
    }

    /**
     * Removes the walkway between two buildings in both directions. The
     * operation takes O(1) time.
     *
     * @return true if a walkway was removed, or false if none existed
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
     * Returns true if the graph contains a building with the given id. The
     * check takes O(1) time.
     *
     * @throws NullPointerException if id is null
     */
    public boolean hasBuilding(String id) {
        Objects.requireNonNull(id, "id");
        return buildings.containsKey(id);
    }

    /**
     * Retrieves a building by its id in O(1) time.
     *
     * @throws NotFoundException if the building is not in the graph
     */
    public Building getBuilding(String id) {
        requireBuilding(id);
        return buildings.get(id);
    }

    /**
     * Returns true if a walkway directly joins the two buildings. The check
     * takes O(1) time.
     *
     * @throws NotFoundException if either building is not in the graph
     */
    public boolean hasPath(String fromId, String toId) {
        requireBuilding(fromId);
        requireBuilding(toId);
        return adjacency.get(fromId).containsKey(toId);
    }

    /**
     * Returns the walkways leaving a building in the order in which they were
     * added. The returned list is a defensive copy, so modifying it does not
     * change the graph. The cost is O(deg).
     *
     * @throws NotFoundException if the building is not in the graph
     */
    public List<Edge> neighborsOf(String id) {
        requireBuilding(id);
        return new ArrayList<>(adjacency.get(id).values());
    }

    /**
     * Returns the distance in metres of the walkway joining two buildings. The
     * lookup takes O(1) time.
     *
     * @throws NotFoundException if either building is not in the graph, or if no walkway joins them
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

    /**
     * Returns the building ids in the order in which they were added. The
     * result is a copy, and the cost is O(V).
     */
    public List<String> buildingIds() {
        return new ArrayList<>(buildings.keySet());
    }

    /** Returns the number of buildings (vertices) in the graph in O(1) time. */
    public int buildingCount() {
        return buildings.size();
    }

    /**
     * Returns the number of undirected walkways; each walkway is counted once
     * rather than once per direction. The operation takes O(1) time.
     */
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
