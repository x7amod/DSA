package g2.campussystem.scheduling;

/** Why two courses are in conflict. A pair can have several reasons at once. */
public enum ConflictReason {
    /** The two courses' time slots overlap (back-to-back is not an overlap). */
    TIME_OVERLAP,
    /** The same student is enrolled in both courses while their slots overlap. */
    STUDENT_OVERLAP,
    /** Both courses use the same room while their slots overlap. */
    ROOM_OVERLAP
}
