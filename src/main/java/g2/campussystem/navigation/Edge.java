package g2.campussystem.navigation;

import g2.campussystem.shared.DomainChecks;

/**
 * One direction of a walkway between two campus buildings.
 *
 * An edge is stored in the adjacency list of the building it starts from and
 * records the building it leads to and the walking distance in whole meters.
 * The weight must be positive, because Dijkstra's shortest-path algorithm
 * does not work with zero or negative distances.
 *
 * @author Zahra Almosawi 202305120
 */
public final class Edge {

    private final String to;
    private final int weight;

    /**
     * @param to     id of the building this edge leads to
     * @param weight walking distance in meters, must be &gt; 0
     * @throws IllegalArgumentException if {@code to} is blank or {@code weight} &lt;= 0
     */
    public Edge(String to, int weight) {
        this.to = DomainChecks.requireText(to, "to");
        this.weight = DomainChecks.requirePositive(weight, "weight");
    }

    /** Id of the building this edge leads to. */
    public String getTo() {
        return to;
    }

    /** Walking distance in meters. */
    public int getWeight() {
        return weight;
    }

    @Override
    public String toString() {
        return "-> " + to + " (" + weight + " m)";
    }
}
