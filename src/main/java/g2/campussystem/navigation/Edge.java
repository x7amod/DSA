package g2.campussystem.navigation;

import g2.campussystem.shared.DomainChecks;

/**
 * Represents one direction of a walkway between two campus buildings. An edge
 * is stored in the adjacency list of its starting building and records both
 * the destination building and the walking distance in whole metres. The
 * weight must be strictly positive because Dijkstra's shortest-path algorithm
 * does not produce valid results with zero or negative distances.
 *
 * @author Zahra Almosawi 202305120
 */
public final class Edge {

    private final String to;
    private final int weight;

    /**
     * Creates an edge leading to the given building with the given positive
     * walking distance.
     *
     * @param to     id of the building this edge leads to
     * @param weight walking distance in metres; it must be &gt; 0
     * @throws IllegalArgumentException if to is blank or weight &lt;= 0
     */
    public Edge(String to, int weight) {
        this.to = DomainChecks.requireText(to, "to");
        this.weight = DomainChecks.requirePositive(weight, "weight");
    }

    /** Returns the id of the building this edge leads to. */
    public String getTo() {
        return to;
    }

    /** Returns the walking distance in metres. */
    public int getWeight() {
        return weight;
    }

    @Override
    public String toString() {
        return "-> " + to + " (" + weight + " m)";
    }
}
