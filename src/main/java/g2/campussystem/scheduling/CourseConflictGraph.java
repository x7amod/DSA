package g2.campussystem.scheduling;

import g2.campussystem.shared.DomainChecks;
import g2.campussystem.shared.NotFoundException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Unweighted <b>directed</b> graph of course ids stored as adjacency lists.
 *
 * <p>This graph is deliberately small and separate from the weighted campus
 * navigation graph (Dijkstra), whose edges carry distances. A conflict between
 * two courses is symmetric, so conflicts are added with
 * {@link #addUndirectedEdge}, which stores one edge in each direction. A
 * directed graph is used so that cycle detection is meaningful (self-loops,
 * 2-cycles, 3-cycles).
 *
 * <p><b>Ordering:</b> vertices are kept in insertion order and each vertex's
 * neighbours are kept in the order the edges were added. Every traversal in
 * {@link Dfs} follows that order, so results are deterministic.
 *
 * <p><b>Space:</b> O(V + E). {@code addEdge} is O(deg(from)) because it rejects
 * duplicate edges; every other mutator is O(1) on average.
 */
public final class CourseConflictGraph {

    private final Map<String, List<String>> adjacency = new LinkedHashMap<>();
    private int edgeCount;

    /** Adds a vertex; does nothing if it already exists. */
    public void addVertex(String id) {
        DomainChecks.requireText(id, "id");
        adjacency.putIfAbsent(id, new ArrayList<>());
    }

    /**
     * Adds the directed edge {@code from -> to}, creating missing vertices.
     * A self-loop ({@code from.equals(to)}) is allowed.
     *
     * @return false if the edge already existed
     */
    public boolean addEdge(String from, String to) {
        addVertex(from);
        addVertex(to);

        List<String> neighbours = adjacency.get(from);
        if (neighbours.contains(to)) {
            return false;
        }
        neighbours.add(to);
        edgeCount++;
        return true;
    }

    /** Adds {@code a -> b} and {@code b -> a} (a single edge for a self-loop). */
    public void addUndirectedEdge(String a, String b) {
        addEdge(a, b);
        if (!a.equals(b)) {
            addEdge(b, a);
        }
    }

    public boolean contains(String id) {
        return id != null && adjacency.containsKey(id);
    }

    public boolean hasEdge(String from, String to) {
        List<String> neighbours = adjacency.get(from);
        return neighbours != null && neighbours.contains(to);
    }

    /** Vertex ids in insertion order (a copy). */
    public List<String> vertices() {
        return new ArrayList<>(adjacency.keySet());
    }

    /**
     * Read-only view of the out-neighbours of {@code id}, in the order the edges
     * were added.
     *
     * @throws NotFoundException if the vertex does not exist
     */
    public List<String> neighbours(String id) {
        List<String> neighbours = adjacency.get(id);
        if (neighbours == null) {
            throw new NotFoundException("course", String.valueOf(id));
        }
        return Collections.unmodifiableList(neighbours);
    }

    public int vertexCount() {
        return adjacency.size();
    }

    /** Number of directed edges (an undirected edge counts twice). */
    public int edgeCount() {
        return edgeCount;
    }
}
