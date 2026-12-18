package g2.campussystem.shared;

/**
 * Signals that a lookup by identifier found no matching entity. The message
 * normally names the expected type and the unresolved id so the caller can
 * report which lookup failed.
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    public NotFoundException(String type, String id) {
        super("No " + type + " with id '" + id + "'");
    }
}
