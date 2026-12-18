package g2.campussystem.shared;

/**
 * Signals that a requested operation conflicts with a domain rule, such as
 * cancelling a booking that is already cancelled. The operation is rejected
 * before any state changes, so the failure leaves existing data unchanged.
 */
public class InvalidOperationException extends IllegalStateException {

    public InvalidOperationException(String message) {
        super(message);
    }
}
