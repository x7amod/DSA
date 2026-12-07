package g2.campussystem.shared;

/** Thrown when an operation is rejected by a domain rule, leaving state unchanged. */
public class InvalidOperationException extends IllegalStateException {

    public InvalidOperationException(String message) {
        super(message);
    }
}
