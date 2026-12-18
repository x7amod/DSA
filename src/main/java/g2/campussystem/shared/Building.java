package g2.campussystem.shared;

/**
 * Represents a campus building with an identifier, a display name and an
 * optional description. The navigation module indexes buildings by the value
 * returned from getId(), so each identifier must be non-blank and unique.
 */
public class Building {

    private final String id;
    private final String name;
    private final String description;

    public Building(String id, String name, String description) {
        this.id = DomainChecks.requireText(id, "id");
        this.name = DomainChecks.requireText(name, "name");
        this.description = description == null ? "" : description;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return name + " (" + id + ")";
    }
}
