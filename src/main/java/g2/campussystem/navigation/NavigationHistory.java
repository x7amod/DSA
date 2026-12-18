package g2.campussystem.navigation;

import g2.campussystem.shared.DomainChecks;
import java.util.List;

/**
 * Maintains the sequence of buildings a student has visited using a Stack.
 * The top of the stack represents the current location, and calling back()
 * pops it to return to the previously visited building, similar to a browser's
 * back button.
 *
 * Complexity: recordVisit is O(1) amortized; currentLocation, back, and
 * canGoBack are O(1); snapshot is O(n).
 *
 * @author Zahra Almosawi 202305120
 */
public final class NavigationHistory {

    private final Stack<String> visits = new Stack<>();

    /** Records a visit so that the given building becomes the current location. */
    public void recordVisit(String buildingId) {
        visits.push(DomainChecks.requireText(buildingId, "buildingId"));
    }

    /** Returns the current building id, or null if no visit has been recorded yet. */
    public String currentLocation() {
        return visits.isEmpty() ? null : visits.peek();
    }

    /**
     * Moves back one building in the history and returns the new current
     * location. At the first building there is no earlier entry, so nothing
     * changes and null is returned.
     */
    public String back() {
        if (!canGoBack()) {
            return null;
        }
        visits.pop();
        return visits.peek();
    }

    /** Returns true if there is an earlier building to move back to. */
    public boolean canGoBack() {
        return visits.size() > 1;
    }

    /** Returns the visits from oldest to newest as a new list. */
    public List<String> snapshot() {
        return visits.toList();
    }

    /** Returns the number of visits currently stored. */
    public int size() {
        return visits.size();
    }

    /** Removes all recorded visits. */
    public void clearHistory() {
        visits.clear();
    }
}
