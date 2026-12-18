package g2.campussystem.shared;

/**
 * Indicates that a new entity cannot be stored because another entity already
 * uses the same identifier. The message includes the conflicting id so callers
 * can report it directly.
 */
public class DuplicateIdException extends RuntimeException {

    public DuplicateIdException(String id) {
        super("An entry with id '" + id + "' already exists");
    }
}
