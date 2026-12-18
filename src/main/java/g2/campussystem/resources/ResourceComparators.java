package g2.campussystem.resources;

import g2.campussystem.shared.MergeSort;
import g2.campussystem.shared.Resource;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Provides comparators for ordering resources, together with the single entry
 * point sortResources that sorts them using the project's own MergeSort.
 * None of the comparators breaks ties: because merge sort is stable,
 * resources that compare equal keep the order they had in the input list.
 * Sorting runs in O(n log n) time and uses O(n) space.
 */
public final class ResourceComparators {

    private static final Comparator<Resource> BY_CAPACITY_ASC =
            (a, b) -> Integer.compare(a.getCapacity(), b.getCapacity());

    /** Orders available resources before unavailable ones. */
    private static final Comparator<Resource> BY_AVAILABILITY =
            (a, b) -> Boolean.compare(b.isAvailable(), a.isAvailable());

    /**
     * Popularity is defined as the booking count, so the most booked resource
     * comes first.
     */
    private static final Comparator<Resource> BY_POPULARITY_DESC =
            (a, b) -> Integer.compare(b.getBookingCount(), a.getBookingCount());

    private ResourceComparators() {
    }

    /**
     * Returns a comparator that orders resources from smallest to largest
     * capacity.
     */
    public static Comparator<Resource> byCapacityAsc() {
        return BY_CAPACITY_ASC;
    }

    /**
     * Returns a comparator that places available resources before unavailable
     * ones.
     */
    public static Comparator<Resource> byAvailability() {
        return BY_AVAILABILITY;
    }

    /**
     * Returns a comparator that orders resources by descending booking count.
     */
    public static Comparator<Resource> byPopularityDesc() {
        return BY_POPULARITY_DESC;
    }

    /** Returns the comparator associated with the given sort key. */
    public static Comparator<Resource> forKey(SortKey key) {
        Objects.requireNonNull(key, "key");
        return switch (key) {
            case CAPACITY -> byCapacityAsc();
            case AVAILABILITY -> byAvailability();
            case POPULARITY -> byPopularityDesc();
        };
    }

    /**
     * Returns a new list containing the resources in the order defined by the
     * given comparator. The input list is never modified, and the sort is
     * stable, so resources that compare equal retain their original relative
     * order.
     */
    public static List<Resource> sortResources(
            List<Resource> resources, Comparator<Resource> comparator) {
        Objects.requireNonNull(resources, "resources");
        Objects.requireNonNull(comparator, "comparator");
        return MergeSort.sortedCopy(resources, comparator);
    }
}
