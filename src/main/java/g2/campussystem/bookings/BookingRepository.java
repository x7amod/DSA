package g2.campussystem.bookings;

import g2.campussystem.shared.NotFoundException;
import java.util.List;
import java.util.Optional;

/** Storage contract for bookings; implemented by the bookings module. */
public interface BookingRepository {

    /** Inserts or replaces the booking with the same id. */
    void save(Booking booking);

    /** @throws NotFoundException if the id is unknown */
    void remove(String id);

    Optional<Booking> findById(String id);

    /** Defensive copy; mutations do not affect stored bookings. */
    List<Booking> findAll();

    List<Booking> findByStudentId(String studentId);

    List<Booking> findByResourceId(String resourceId);
}
