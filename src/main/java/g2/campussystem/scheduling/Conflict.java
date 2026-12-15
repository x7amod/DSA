package g2.campussystem.scheduling;

import g2.campussystem.shared.DomainChecks;
import java.util.Objects;

/**
 * One reason why two courses clash. The pair is stored in id order
 * ({@code courseA} sorts before {@code courseB}) regardless of the order the
 * arguments were given in, so equal conflicts compare equal.
 *
 * @param detail human-readable evidence: the overlapping slot ids, the shared
 *               student ids (sorted) or the shared room id
 */
public record Conflict(String courseA, String courseB, ConflictReason reason, String detail) {

    public Conflict {
        DomainChecks.requireText(courseA, "courseA");
        DomainChecks.requireText(courseB, "courseB");
        Objects.requireNonNull(reason, "reason");
        detail = detail == null ? "" : detail;

        int order = courseA.compareTo(courseB);
        if (order == 0) {
            throw new IllegalArgumentException("a course cannot conflict with itself");
        }
        if (order > 0) {
            String swap = courseA;
            courseA = courseB;
            courseB = swap;
        }
    }

    /** True if {@code courseId} is one of the two courses. */
    public boolean involves(String courseId) {
        return courseA.equals(courseId) || courseB.equals(courseId);
    }
}
