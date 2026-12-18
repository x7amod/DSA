package g2.campussystem.scheduling;

import g2.campussystem.shared.DomainChecks;

/**
 * Represents a student's enrollment in a course, identified by the student id
 * and the course id.
 */
public record Enrollment(String studentId, String courseId) {

    public Enrollment {
        DomainChecks.requireText(studentId, "studentId");
        DomainChecks.requireText(courseId, "courseId");
    }
}
