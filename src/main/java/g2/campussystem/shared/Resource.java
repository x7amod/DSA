package g2.campussystem.shared;

import java.util.Objects;

/**
 * A bookable room, lab or study room. {@code available} and {@code bookingCount}
 * are owned by the resource service; bookings only toggle them through it.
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
