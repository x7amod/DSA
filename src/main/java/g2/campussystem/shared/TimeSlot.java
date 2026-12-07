package g2.campussystem.shared;

import java.time.LocalDateTime;
import java.util.Objects;

/** An absolute time window used by bookings and the scheduler. */
public class TimeSlot {

    private final String id;
    private final LocalDateTime start;
    private final LocalDateTime end;

    public TimeSlot(String id, LocalDateTime start, LocalDateTime end) {
        this.id = DomainChecks.requireText(id, "id");
        this.start = Objects.requireNonNull(start, "start");
        this.end = Objects.requireNonNull(end, "end");
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("end must be after start");
        }
    }

    public String getId() {
        return id;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TimeSlot other)) {
            return false;
        }
        return id.equals(other.id) && start.equals(other.start) && end.equals(other.end);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, start, end);
    }

    @Override
    public String toString() {
        return id + " (" + start + " - " + end + ")";
    }
}
