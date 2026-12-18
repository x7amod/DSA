package g2.campussystem.scheduling;

import g2.campussystem.shared.NotFoundException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Implements depth-first search over a CourseConflictGraph by hand, without
 * library graph helpers.
 *
 * <p>All methods take O(V + E) time and O(V) space, where V and E are the
 * numbers of vertices and edges reachable in the traversal; for components,
 * hasCycle, and findCycle these cover the whole graph.
 *
 * <p><b>Recursive vs iterative:</b> recursive is the textbook version but uses
 * one Java stack frame per level of depth, so a very long chain, on the order
 * of tens of thousands of vertices depending on the JVM stack size, can throw
 * StackOverflowError. iterative keeps its own explicit stack on the heap and
 * has no such limit. Both visit neighbours in adjacency order, so for the same
 * graph and start vertex they produce the same pre-order traversal. Every
 * other method in this class is iterative.
 */
public final class Dfs {

    private Dfs() {
    }

    // Traversal orders

    /**
     * Produces a pre-order depth-first traversal from the start vertex using
     * recursion.
     *
     * @throws NotFoundException    if start is not a vertex
     * @throws StackOverflowError   for extremely deep graphs; use iterative instead
     */
    public static List<String> recursive(CourseConflictGraph graph, String start) {
        requireVertex(graph, start);
        List<String> order = new ArrayList<>();
        visit(graph, start, new HashSet<>(), order);
        return order;
    }

    private static void visit(CourseConflictGraph graph, String vertex,
            Set<String> visited, List<String> order) {
        visited.add(vertex);
        order.add(vertex);
        for (String next : graph.neighbours(vertex)) {
            if (!visited.contains(next)) {
                visit(graph, next, visited, order);
            }
        }
    }

    /**
     * Produces a pre-order depth-first traversal from the start vertex using
     * an explicit stack of (vertex, next-neighbour-index) frames. The visiting
     * order matches recursive, but the iterative form is safe for arbitrarily
     * deep graphs.
     *
     * @throws NotFoundException if start is not a vertex
     */
    public static List<String> iterative(CourseConflictGraph graph, String start) {
        requireVertex(graph, start);
        List<String> order = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        traverse(start, visited, order, neighboursOf(graph), null);
        return order;
    }

    // Connected components

    /**
     * Returns the connected components of the graph, treating every edge as
     * undirected so the method is correct for any graph; conflict graphs are
     * already symmetric. Components are listed in order of the first vertex, in
     * insertion order, that starts them, and each component lists its vertices
     * in DFS pre-order. An empty graph yields an empty list, and an isolated
     * vertex forms a component of size one.
     */
    public static List<List<String>> components(CourseConflictGraph graph) {
        requireGraph(graph);

        Map<String, List<String>> undirected = new LinkedHashMap<>();
        for (String vertex : graph.vertices()) {
            undirected.computeIfAbsent(vertex, k -> new ArrayList<>());
            for (String next : graph.neighbours(vertex)) {
                undirected.get(vertex).add(next);
                undirected.computeIfAbsent(next, k -> new ArrayList<>()).add(vertex);
            }
        }

        List<List<String>> components = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        for (String vertex : graph.vertices()) {
            if (!visited.contains(vertex)) {
                List<String> component = new ArrayList<>();
                traverse(vertex, visited, component, undirected::get, null);
                components.add(component);
            }
        }
        return components;
    }

    // Cycle detection

    /**
     * Returns true if the directed graph contains a cycle, counting a self-loop
     * as a cycle.
     */
    public static boolean hasCycle(CourseConflictGraph graph) {
        return !findCycle(graph).isEmpty();
    }

    /**
     * Finds a directed cycle using three-colour depth-first search, where white
     * marks unvisited vertices, grey marks vertices on the current path, and
     * black marks finished vertices. An edge to a grey vertex closes a cycle.
     *
     * <p>Because a conflict edge is stored in both directions, every conflict
     * appears as a 2-cycle in this representation. Use components to group
     * conflicting courses, and reserve this method for genuinely directed
     * relations.
     *
     * @return the cycle with the first vertex repeated at the end, for example
     *         [a, b, c, a], where a self-loop is [a, a]; an empty list if the
     *         graph is acyclic
     */
    public static List<String> findCycle(CourseConflictGraph graph) {
        requireGraph(graph);

        Set<String> grey = new HashSet<>();
        Set<String> black = new HashSet<>();

        for (String root : graph.vertices()) {
            if (black.contains(root)) {
                continue;
            }

            List<Frame> path = new ArrayList<>();
            grey.add(root);
            path.add(new Frame(root, graph.neighbours(root)));

            while (!path.isEmpty()) {
                Frame top = path.get(path.size() - 1);
                if (top.next < top.neighbours.size()) {
                    String next = top.neighbours.get(top.next++);
                    if (grey.contains(next)) {
                        return cycleFrom(path, next);
                    }
                    if (!black.contains(next)) {
                        grey.add(next);
                        path.add(new Frame(next, graph.neighbours(next)));
                    }
                } else {
                    grey.remove(top.vertex);
                    black.add(top.vertex);
                    path.remove(path.size() - 1);
                }
            }
        }
        return new ArrayList<>();
    }

    private static List<String> cycleFrom(List<Frame> path, String closing) {
        int start = path.size() - 1;
        while (!path.get(start).vertex.equals(closing)) {
            start--;
        }
        List<String> cycle = new ArrayList<>();
        for (int i = start; i < path.size(); i++) {
            cycle.add(path.get(i).vertex);
        }
        cycle.add(closing);
        return cycle;
    }

    // Reachability checks

    /**
     * Returns true if the target vertex can be reached from the source vertex
     * by following edges. A vertex always reaches itself through a path of
     * length zero.
     *
     * @throws NotFoundException if either vertex is unknown
     */
    public static boolean pathExists(CourseConflictGraph graph, String from, String to) {
        requireVertex(graph, from);
        requireVertex(graph, to);
        return traverse(from, new HashSet<>(), new ArrayList<>(), neighboursOf(graph), to);
    }

    // Internal traversal helpers

    /**
     * Provides a source of out-neighbours so that a single traversal
     * implementation can serve both directed and undirected views.
     */
    private interface Adjacency {
        List<String> of(String vertex);
    }

    private static Adjacency neighboursOf(CourseConflictGraph graph) {
        return graph::neighbours;
    }

    /**
     * Shared iterative depth-first traversal that appends newly visited
     * vertices to order. When a target vertex is supplied, the traversal stops
     * early and returns true as soon as that vertex is visited; passing null
     * explores the whole reachable component.
     */
    private static boolean traverse(String start, Set<String> visited, List<String> order,
            Adjacency adjacency, String target) {
        List<Frame> stack = new ArrayList<>();
        visited.add(start);
        order.add(start);
        if (start.equals(target)) {
            return true;
        }
        stack.add(new Frame(start, adjacency.of(start)));

        while (!stack.isEmpty()) {
            Frame top = stack.get(stack.size() - 1);
            if (top.next < top.neighbours.size()) {
                String next = top.neighbours.get(top.next++);
                if (visited.add(next)) {
                    order.add(next);
                    if (next.equals(target)) {
                        return true;
                    }
                    stack.add(new Frame(next, adjacency.of(next)));
                }
            } else {
                stack.remove(stack.size() - 1);
            }
        }
        return false;
    }

    private static void requireGraph(CourseConflictGraph graph) {
        if (graph == null) {
            throw new NullPointerException("graph");
        }
    }

    private static void requireVertex(CourseConflictGraph graph, String vertex) {
        requireGraph(graph);
        if (!graph.contains(vertex)) {
            throw new NotFoundException("course", String.valueOf(vertex));
        }
    }

    /** Represents one level of the explicit DFS stack. */
    private static final class Frame {
        private final String vertex;
        private final List<String> neighbours;
        private int next;

        private Frame(String vertex, List<String> neighbours) {
            this.vertex = vertex;
            this.neighbours = neighbours;
        }
    }
}
