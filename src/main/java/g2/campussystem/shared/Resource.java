package g2.campussystem.shared;

import java.util.Objects;

/**
 * Represents a bookable campus space such as a classroom, laboratory or study
 * room. The availability flag and booking count are treated as owned by the
 * resource service; booking code changes them only by calling that service so
 * that the two fields stay consistent with its records.
 */
public class Resource {

    private final String id;
    private final String name;
    private final ResourceType type;
    private final int capacity;
    private final String buildingId;
    private boolean available;
    private int bookingCount;

    public Resource(String id, String name, ResourceType type, int capacity, String buildingId) {
        this.id = DomainChecks.requireText(id, "id");
        this.name = DomainChecks.requireText(name, "name");
        this.type = Objects.requireNonNull(type, "type");
        this.capacity = DomainChecks.requirePositive(capacity, "capacity");
        this.buildingId = DomainChecks.requireText(buildingId, "buildingId");
        this.available = true;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public ResourceType getType() {
        return type;
    }

    public int getCapacity() {
        return capacity;
    }

    public String getBuildingId() {
        return buildingId;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public int getBookingCount() {
        return bookingCount;
    }

    public void incrementBookingCount() {
        bookingCount++;
    }

    public void setBookingCount(int bookingCount) {
        if (bookingCount < 0) {
            throw new IllegalArgumentException("bookingCount must be >= 0");
        }
        this.bookingCount = bookingCount;
    }

    @Override
    public String toString() {
        return name + " (" + id + ", " + type + ", " + capacity + " seats)";
    }
}
