package g2.campussystem.resources;

import g2.campussystem.shared.Resource;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Provides binary search operations over resources that are already sorted.
 * Each search requires the input list to be ordered according to the
 * comparator being used, because the algorithm discards half of the remaining
 * range at every step. A single search therefore takes O(log n) time, where n
 * is the list size; when sorting is required first, the total time becomes
 * O(n log n).
 *
 * @author Zainab Almahdi 202302211
 */
public final class BinarySearch {

    private BinarySearch() {
    }

    /**
     * Returns the index of the first resource that compares equal to the given
     * key. After a match the search continues in the left half, so when
     * duplicates exist the earliest index is returned. If no resource matches,
     * the method returns -(insertionPoint) - 1, where insertionPoint is the
     * index at which the key would be inserted to keep the list sorted.
     */
    public static int indexOf(
            List<Resource> sortedResources,
            Comparator<Resource> comparator,
            Resource key) {
        Objects.requireNonNull(sortedResources, "sortedResources");
        Objects.requireNonNull(comparator, "comparator");
        Objects.requireNonNull(key, "key");

        int low = 0;
        int high = sortedResources.size() - 1;
        int firstMatch = -1;

        while (low <= high) {
            int middle = low + (high - low) / 2;
            int comparison = comparator.compare(sortedResources.get(middle), key);

            if (comparison < 0) {
                low = middle + 1;
            } else if (comparison > 0) {
                high = middle - 1;
            } else {
                firstMatch = middle;
                high = middle - 1;
            }
        }

        if (firstMatch >= 0) {
            return firstMatch;
        }

        return -(low) - 1;
    }

    /**
     * Returns the first resource whose capacity is at least the given minimum.
     * The list must be sorted by capacity in ascending order. The method
     * performs a lower-bound binary search, so it takes O(log n) time, and
     * returns an empty Optional when no resource meets the threshold.
     */
    public static Optional<Resource> firstCapacityAtLeast(
            List<Resource> sortedByCapacity, int minimumCapacity) {
        Objects.requireNonNull(sortedByCapacity, "sortedByCapacity");

        int low = 0;
        int high = sortedByCapacity.size();

        while (low < high) {
            int middle = low + (high - low) / 2;

            if (sortedByCapacity.get(middle).getCapacity() < minimumCapacity) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }

        if (low == sortedByCapacity.size()) {
            return Optional.empty();
        }

        return Optional.of(sortedByCapacity.get(low));
    }
}