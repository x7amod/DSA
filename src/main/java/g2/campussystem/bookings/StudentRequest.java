package g2.campussystem.bookings;

import g2.campussystem.shared.DomainChecks;
import g2.campussystem.shared.Priority;
import g2.campussystem.shared.TimeSlot;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents a student's request to book a resource during a particular time
 * slot. The request records the student, resource, slot, priority and submission
 * time, and it is queued according to that priority.
 */
public class StudentRequest {

    private final String studentId;
    private final String resourceId;
    private final TimeSlot timeSlot;
    private final Priority priority;
    private final LocalDateTime requestTime;

    public StudentRequest(String studentId, String resourceId, TimeSlot timeSlot,
                          Priority priority, LocalDateTime requestTime) {
        this.studentId = DomainChecks.requireText(studentId, "studentId");
        this.resourceId = DomainChecks.requireText(resourceId, "resourceId");
        this.timeSlot = Objects.requireNonNull(timeSlot, "timeSlot");
        this.priority = Objects.requireNonNull(priority, "priority");
        this.requestTime = Objects.requireNonNull(requestTime, "requestTime");
    }

    public String getStudentId() {
        return studentId;
    }

    public String getResourceId() {
        return resourceId;
    }

    public TimeSlot getTimeSlot() {
        return timeSlot;
    }

    public Priority getPriority() {
        return priority;
    }

    public LocalDateTime getRequestTime() {
        return requestTime;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof StudentRequest other)) {
            return false;
        }
        return studentId.equals(other.studentId)
                && resourceId.equals(other.resourceId)
                && timeSlot.equals(other.timeSlot)
                && priority == other.priority
                && requestTime.equals(other.requestTime);
    }

    @Override
    public int hashCode() {
        return Objects.hash(studentId, resourceId, timeSlot, priority, requestTime);
    }

    @Override
    public String toString() {
        return studentId + " -> " + resourceId + " [" + priority + ", " + timeSlot.getId() + "]";
    }
}
