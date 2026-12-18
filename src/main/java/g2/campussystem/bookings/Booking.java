package g2.campussystem.bookings;

import g2.campussystem.shared.DomainChecks;
import g2.campussystem.shared.Priority;
import g2.campussystem.shared.TimeSlot;
import java.util.Objects;

/**
 * Represents a booking created from a StudentRequest. Its status changes over
 * time as the booking is confirmed or cancelled.
 */
public class Booking {

    private final String id;
    private final String studentId;
    private final String resourceId;
    private final TimeSlot timeSlot;
    private final Priority priority;
    private BookingStatus status;

    public Booking(String id, String studentId, String resourceId, TimeSlot timeSlot, Priority priority) {
        this(id, studentId, resourceId, timeSlot, priority, BookingStatus.CONFIRMED);
    }

    public Booking(String id, String studentId, String resourceId, TimeSlot timeSlot,
                   Priority priority, BookingStatus status) {
        this.id = DomainChecks.requireText(id, "id");
        this.studentId = DomainChecks.requireText(studentId, "studentId");
        this.resourceId = DomainChecks.requireText(resourceId, "resourceId");
        this.timeSlot = Objects.requireNonNull(timeSlot, "timeSlot");
        this.priority = Objects.requireNonNull(priority, "priority");
        this.status = Objects.requireNonNull(status, "status");
    }

    public String getId() {
        return id;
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

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = Objects.requireNonNull(status, "status");
    }

    @Override
    public String toString() {
        return id + " [" + status + ", " + studentId + " -> " + resourceId + ", " + timeSlot.getId() + "]";
    }
}
