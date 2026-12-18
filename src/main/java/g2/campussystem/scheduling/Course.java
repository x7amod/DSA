package g2.campussystem.scheduling;

import g2.campussystem.shared.DomainChecks;
import g2.campussystem.shared.TimeSlot;

/** Represents a course that can be scheduled into a TimeSlot. */
public class Course {

    private final String id;
    private final String name;
    private final int capacity;

    public Course(String id, String name, int capacity) {
        this.id = DomainChecks.requireText(id, "id");
        this.name = DomainChecks.requireText(name, "name");
        this.capacity = DomainChecks.requirePositive(capacity, "capacity");
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getCapacity() {
        return capacity;
    }

    @Override
    public String toString() {
        return name + " (" + id + ", " + capacity + " seats)";
    }
}
