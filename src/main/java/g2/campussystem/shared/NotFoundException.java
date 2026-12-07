package g2.campussystem.shared;

/** Thrown when an id cannot be resolved. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    public NotFoundException(String type, String id) {
        super("No " + type + " with id '" + id + "'");
    }
}
