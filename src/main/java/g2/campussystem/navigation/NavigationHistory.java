package g2.campussystem.navigation;

import g2.campussystem.shared.DomainChecks;
import java.util.List;

/**
 * The buildings a student has visited, kept on a {@link Stack}.
 * The top of the stack is the current location; back() pops it to return
 * to the building before, like a browser's back button.
 *
 * Complexity: recordVisit O(1) amortized, currentLocation, back and
 * canGoBack O(1), snapshot O(n).
 *
 * @author Zahra Almosawi 202305120
 */
public final class NavigationHistory {

    private final Stack<String> visits = new Stack<>();

    /** Records a visit; the building becomes the current location. */
    public void recordVisit(String buildingId) {
        visits.push(DomainChecks.requireText(buildingId, "buildingId"));
    }

    /** The current building, or null if nothing has been visited yet. */
    public String currentLocation() {
        return visits.isEmpty() ? null : visits.peek();
    }

    /**
     * Goes back one building and returns it, the new current location.
     * At the first building there is no history: nothing changes and null is returned.
     */
    public String back() {
        if (!canGoBack()) {
            return null;
        }
        visits.pop();
        return visits.peek();
    }

    /** True if there is a building to go back to. */
    public boolean canGoBack() {
        return visits.size() > 1;
    }

    /** The visits from oldest to newest, as a new list. */
    public List<String> snapshot() {
        return visits.toList();
    }

    /** Number of visits stored. */
    public int size() {
        return visits.size();
    }

    /** Forgets every visit. */
    public void clearHistory() {
        visits.clear();
    }
}
