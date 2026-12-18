package g2.campussystem.bookings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import g2.campussystem.shared.Priority;
import g2.campussystem.shared.TestFixtures;
import g2.campussystem.shared.TimeSlot;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/** Tests for booking-owned types, covering status transitions and the value semantics of requests. */
class BookingModelTest {

    @Test
    void bookingStartsConfirmedAndCanBeCancelled() {
        Booking booking = new Booking("BK-1", "S-1", TestFixtures.LAB_A,
                TestFixtures.timeSlot("TS-1"), Priority.HIGH);

        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());

        booking.setStatus(BookingStatus.CANCELLED);
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
    }

    @Test
    void studentRequestsCompareByValue() {
        LocalDateTime now = LocalDateTime.of(2026, 9, 1, 8, 0);
        TimeSlot slot = TestFixtures.timeSlot("TS-1");
        StudentRequest first = new StudentRequest("S-1", TestFixtures.LAB_A, slot, Priority.HIGH, now);
        StudentRequest same = new StudentRequest("S-1", TestFixtures.LAB_A, slot, Priority.HIGH, now);
        StudentRequest low = new StudentRequest("S-1", TestFixtures.LAB_A, slot, Priority.LOW, now);

        assertEquals(first, same);
        assertEquals(first.hashCode(), same.hashCode());
        assertNotEquals(first, low);
    }
}
