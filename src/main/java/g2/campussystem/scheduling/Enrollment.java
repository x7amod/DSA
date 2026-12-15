package g2.campussystem.scheduling;

import g2.campussystem.shared.DomainChecks;

/** A student's enrollment in a course. */
public record Enrollment(String studentId, String courseId) {

    public Enrollment {
        DomainChecks.requireText(studentId, "studentId");
        DomainChecks.requireText(courseId, "courseId");
    }
}
