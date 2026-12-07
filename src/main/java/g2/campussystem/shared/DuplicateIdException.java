package g2.campussystem.shared;

/** Thrown when an entity with the same id already exists. */
public class DuplicateIdException extends RuntimeException {

    public DuplicateIdException(String id) {
        super("An entry with id '" + id + "' already exists");
    }
}
