package g2.campussystem.resources;

import g2.campussystem.shared.MergeSort;
import g2.campussystem.shared.Resource;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Comparators for ordering resources and the single entry point
 * ({@link #sortResources}) that sorts them with the project's own
 * {@link MergeSort}.
 *
 * <p>None of the comparators breaks ties: because merge sort is stable, resources
 * that compare equal keep the order they had in the input list.
 *
 * <p>{@code sortResources} runs in O(n log n) time and O(n) space.
 */
public final class ResourceComparators {

    private static final Comparator<Resource> BY_CAPACITY_ASC =
            (a, b) -> Integer.compare(a.getCapacity(), b.getCapacity());

    /** Available resources sort before unavailable ones. */
    private static final Comparator<Resource> BY_AVAILABILITY =
            (a, b) -> Boolean.compare(b.isAvailable(), a.isAvailable());

    /** Popularity is the booking count; the most booked resource comes first. */
    private static final Comparator<Resource> BY_POPULARITY_DESC =
            (a, b) -> Integer.compare(b.getBookingCount(), a.getBookingCount());

    private ResourceComparators() {
    }

    /** Smallest capacity first. */
    public static Comparator<Resource> byCapacityAsc() {
        return BY_CAPACITY_ASC;
    }

    /** Available resources first. */
    public static Comparator<Resource> byAvailability() {
        return BY_AVAILABILITY;
    }

    /** Highest booking count first. */
    public static Comparator<Resource> byPopularityDesc() {
        return BY_POPULARITY_DESC;
    }

    /** Maps a {@link SortKey} to its comparator. */
    public static Comparator<Resource> forKey(SortKey key) {
        Objects.requireNonNull(key, "key");
        return switch (key) {
            case CAPACITY -> byCapacityAsc();
            case AVAILABILITY -> byAvailability();
            case POPULARITY -> byPopularityDesc();
        };
    }

    /**
     * Returns a new list with the resources in the order given by
     * {@code comparator}. The input list is never mutated. Stable.
     */
    public static List<Resource> sortResources(
            List<Resource> resources, Comparator<Resource> comparator) {
        Objects.requireNonNull(resources, "resources");
        Objects.requireNonNull(comparator, "comparator");
        return MergeSort.sortedCopy(resources, comparator);
    }
}
