package g2.campussystem.scheduling;

/**
 * Identifies why two courses are in conflict. A single pair of courses can
 * carry several reasons at once.
 */
public enum ConflictReason {
    /** The two courses' time slots overlap; back-to-back slots are not an overlap. */
    TIME_OVERLAP,
    /** The same student is enrolled in both courses while their time slots overlap. */
    STUDENT_OVERLAP,
    /** Both courses are assigned the same room while their time slots overlap. */
    ROOM_OVERLAP
}
