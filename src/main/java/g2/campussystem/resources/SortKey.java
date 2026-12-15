package g2.campussystem.resources;

/** The criteria by which resources can be listed (see {@link ResourceComparators}). */
public enum SortKey {
    /** Smallest capacity first. */
    CAPACITY,
    /** Available resources first. */
    AVAILABILITY,
    /** Most-booked resources first (booking count, descending). */
    POPULARITY
}
