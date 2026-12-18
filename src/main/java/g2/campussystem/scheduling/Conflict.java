package g2.campussystem.scheduling;

import g2.campussystem.shared.DomainChecks;
import java.util.Objects;

/**
 * Represents one reason why two courses clash. The pair of course ids is
 * stored in id order, with courseA sorting before courseB, regardless of the
 * order in which the arguments were supplied; as a result, equal conflicts
 * compare equal.
 *
 * @param detail human-readable evidence for the conflict, such as the
 *               overlapping slot ids, the sorted shared student ids, or the
 *               shared room id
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

    /** Returns true if the given course id is one of the two conflicting courses. */
    public boolean involves(String courseId) {
        return courseA.equals(courseId) || courseB.equals(courseId);
    }
}
