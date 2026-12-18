package g2.campussystem.scheduling;

import g2.campussystem.shared.DomainChecks;
import g2.campussystem.shared.NotFoundException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents an unweighted <b>directed</b> graph of course ids stored as
 * adjacency lists.
 *
 * <p>The graph is deliberately small and kept separate from the weighted campus
 * navigation graph used by Dijkstra, whose edges carry distances. Because a
 * conflict between two courses is symmetric, conflicts are added through
 * addUndirectedEdge, which stores one edge in each direction. A directed
 * representation is retained so that cycle detection remains meaningful, for
 * example for self-loops, 2-cycles, and 3-cycles.
 *
 * <p><b>Ordering:</b> Vertices are kept in insertion order, and each vertex's
 * neighbours are kept in the order the edges were added. Every traversal in
 * Dfs follows that order, so results are deterministic.
 *
 * <p><b>Space:</b> The graph uses O(V + E) space. addEdge takes O(deg(from))
 * time because it rejects duplicate edges, while every other mutator takes
 * O(1) time on average.
 */
public final class CourseConflictGraph {

    private final Map<String, List<String>> adjacency = new LinkedHashMap<>();
    private int edgeCount;

    /** Adds a vertex with the given id, doing nothing if it already exists. */
    public void addVertex(String id) {
        DomainChecks.requireText(id, "id");
        adjacency.putIfAbsent(id, new ArrayList<>());
    }

    /**
     * Adds the directed edge from -> to, creating either vertex if it does not
     * already exist. A self-loop, where from equals to, is allowed.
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

    /**
     * Adds the edge a -> b together with its reverse b -> a, storing a single
     * edge when a and b are the same vertex.
     */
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

    /** Returns a copy of the vertex ids in insertion order. */
    public List<String> vertices() {
        return new ArrayList<>(adjacency.keySet());
    }

    /**
     * Returns a read-only view of the out-neighbours of the given vertex, in
     * the order the edges were added.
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

    /**
     * Returns the number of directed edges stored in the graph; an undirected
     * edge therefore counts twice.
     */
    public int edgeCount() {
        return edgeCount;
    }
}
