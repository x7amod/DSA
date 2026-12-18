package g2.campussystem.resources;

/**
 * Enumerates the criteria by which resources can be listed. The
 * ResourceComparators class maps each constant to its comparator.
 */
public enum SortKey {
    /** Orders resources by ascending capacity, with the smallest first. */
    CAPACITY,
    /** Places available resources before unavailable ones. */
    AVAILABILITY,
    /** Orders resources by descending booking count, with the most booked first. */
    POPULARITY
}
