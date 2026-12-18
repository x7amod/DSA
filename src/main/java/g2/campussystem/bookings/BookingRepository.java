package g2.campussystem.bookings;

import g2.campussystem.shared.NotFoundException;
import java.util.List;
import java.util.Optional;

/**
 * Defines the storage operations required for bookings. The bookings module
 * supplies the implementation, while callers depend only on this interface.
 */
public interface BookingRepository {

    /** Stores a booking, replacing any existing booking that has the same identifier. */
    void save(Booking booking);

    /**
     * Removes the booking with the given identifier.
     *
     * @throws NotFoundException if the id is unknown
     */
    void remove(String id);

    Optional<Booking> findById(String id);

    /**
     * Returns all stored bookings as a defensive copy, so modifying the returned
     * list does not affect the repository's internal state.
     */
    List<Booking> findAll();

    List<Booking> findByStudentId(String studentId);

    List<Booking> findByResourceId(String resourceId);
}
