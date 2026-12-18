package g2.campussystem.bookings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import g2.campussystem.resources.ResourceService;
import g2.campussystem.shared.DuplicateIdException;
import g2.campussystem.shared.InvalidOperationException;
import g2.campussystem.shared.NotFoundException;
import g2.campussystem.shared.Priority;
import g2.campussystem.shared.Resource;
import g2.campussystem.shared.TestFixtures;
import g2.campussystem.shared.TimeSlot;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BookingServiceTest {

    private ResourceService resources;
    private BookingService service;
    private TimeSlot ts1;
    private TimeSlot ts3;

    @BeforeEach
    void setUp() {
        resources = new ResourceService();
        for (Resource resource : TestFixtures.resources()) {
            resources.addResource(resource);
        }
        service = new BookingService(resources);
        service.addStudent("S-1");
        service.addStudent("S-2");
        service.addStudent("S-3");
        ts1 = TestFixtures.timeSlot("TS-1");
        ts3 = TestFixtures.timeSlot("TS-3");
    }

    @Test
    void requestForFreeRoomIsConfirmedImmediatelyAndUpdatesResource() {
        Booking booking = service.requestBooking(
                "S-1", TestFixtures.LAB_A, ts1, Priority.HIGH);

        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals(BookingStatus.CONFIRMED, service.bookingStatus(booking.getId()));
        assertEquals(List.of(booking), service.confirmedFor(TestFixtures.LAB_A));
        assertTrue(service.waitingList(TestFixtures.LAB_A, ts1).isEmpty());
        assertTrue(service.priorityOrder().isEmpty());

        Resource stored = resources.findById(TestFixtures.LAB_A).orElseThrow();
        assertFalse(stored.isAvailable());
        assertEquals(1, stored.getBookingCount());
    }

    @Test
    void secondRequestForSameRoomSlotWaitsAndOnlyOneBookingIsConfirmed() {
        Booking first = service.requestBooking(
                "S-1", TestFixtures.LAB_A, ts1, Priority.LOW);
        Booking second = service.requestBooking(
                "S-2", TestFixtures.LAB_A, ts1, Priority.HIGH);

        assertEquals(BookingStatus.CONFIRMED, first.getStatus());
        assertEquals(BookingStatus.WAITING, second.getStatus());
        assertEquals(List.of(first), service.confirmedFor(TestFixtures.LAB_A));
        assertEquals(List.of(second.getStudentId()),
                service.waitingList(TestFixtures.LAB_A, ts1).stream()
                        .map(StudentRequest::getStudentId).toList());
        assertEquals(1, service.priorityOrder().size());
        assertEquals(1, resources.findById(TestFixtures.LAB_A).orElseThrow().getBookingCount());
    }

    @Test
    void threeRequestsCancelPromotesFifoHeadThenNext() {
        Booking first = service.requestBooking(
                "S-1", TestFixtures.LAB_A, ts1, Priority.LOW);
        Booking second = service.requestBooking(
                "S-2", TestFixtures.LAB_A, ts1, Priority.NORMAL);
        Booking third = service.requestBooking(
                "S-3", TestFixtures.LAB_A, ts1, Priority.HIGH);

        assertEquals(1, service.confirmedFor(TestFixtures.LAB_A).size());
        assertEquals(2, service.waitingList(TestFixtures.LAB_A, ts1).size());
        assertEquals(BookingStatus.WAITING, second.getStatus());
        assertEquals(BookingStatus.WAITING, third.getStatus());

        Optional<Booking> promoted = service.cancelBooking(first.getId());
        assertTrue(promoted.isPresent());
        assertEquals(second.getId(), promoted.get().getId());
        assertEquals(BookingStatus.CONFIRMED, second.getStatus());
        assertEquals(BookingStatus.CANCELLED, first.getStatus());
        assertEquals(List.of(second), service.confirmedFor(TestFixtures.LAB_A));
        assertEquals(List.of(third.getStudentId()),
                service.waitingList(TestFixtures.LAB_A, ts1).stream()
                        .map(StudentRequest::getStudentId).toList());
        assertEquals(1, service.priorityOrder().size());
        assertEquals(2, resources.findById(TestFixtures.LAB_A).orElseThrow().getBookingCount());

        Optional<Booking> promotedAgain = service.cancelBooking(second.getId());
        assertEquals(third.getId(), promotedAgain.orElseThrow().getId());
        assertEquals(BookingStatus.CONFIRMED, third.getStatus());
        assertTrue(service.waitingList(TestFixtures.LAB_A, ts1).isEmpty());
        assertTrue(service.priorityOrder().isEmpty());

        assertTrue(service.cancelBooking(third.getId()).isEmpty());
        assertTrue(service.confirmedFor(TestFixtures.LAB_A).isEmpty());
        assertTrue(resources.findById(TestFixtures.LAB_A).orElseThrow().isAvailable());
    }

    @Test
    void samePriorityWaitingRequestsKeepArrivalOrder() {
        Booking occupant = service.requestBooking(
                "S-1", TestFixtures.LAB_A, ts1, Priority.NORMAL);
        Booking firstWaiting = service.requestBooking(
                "S-2", TestFixtures.LAB_A, ts1, Priority.LOW);
        Booking secondWaiting = service.requestBooking(
                "S-3", TestFixtures.LAB_A, ts1, Priority.LOW);

        assertEquals(List.of("S-2", "S-3"),
                service.priorityOrder().stream().map(StudentRequest::getStudentId).toList());
        assertEquals(firstWaiting.getId(),
                service.cancelBooking(occupant.getId()).orElseThrow().getId());
        assertEquals(secondWaiting.getId(),
                service.cancelBooking(firstWaiting.getId()).orElseThrow().getId());
    }

    @Test
    void processRequestsConfirmsHighestPriorityBeforeLowerRegardlessOfArrival() {
        Booking occupant = service.requestBooking(
                "S-1", TestFixtures.LAB_A, ts1, Priority.NORMAL);
        Booking low = service.requestBooking(
                "S-2", TestFixtures.LAB_A, ts1, Priority.LOW);
        Booking high = service.requestBooking(
                "S-3", TestFixtures.LAB_A, ts1, Priority.HIGH);

        assertEquals(List.of(high.getStudentId(), low.getStudentId()),
                service.priorityOrder().stream().map(StudentRequest::getStudentId).toList());

        // Since the room remains occupied, processing leaves the request queued without changing its state.
        assertTrue(service.processRequests().isEmpty());
        assertEquals(2, service.priorityOrder().size());
        assertEquals(BookingStatus.WAITING, high.getStatus());

        // The repository removes the occupant directly, bypassing the automatic FIFO promotion used by cancellation.
        ((BookingRepository) service).remove(occupant.getId());
        assertTrue(resources.findById(TestFixtures.LAB_A).orElseThrow().isAvailable());

        Optional<Booking> processed = service.processRequests();
        assertEquals(high.getId(), processed.orElseThrow().getId());
        assertEquals(BookingStatus.CONFIRMED, high.getStatus());
        assertEquals(BookingStatus.WAITING, low.getStatus());
        assertEquals(List.of(low.getStudentId()),
                service.waitingList(TestFixtures.LAB_A, ts1).stream()
                        .map(StudentRequest::getStudentId).toList());
        assertEquals(1, service.priorityOrder().size());

        assertEquals(low.getId(), service.cancelBooking(high.getId()).orElseThrow().getId());
        assertEquals(BookingStatus.CONFIRMED, low.getStatus());
    }

    @Test
    void processRequestsOnEmptyQueueReturnsEmpty() {
        assertTrue(service.processRequests().isEmpty());
    }

    @Test
    void cancelWithEmptyWaitingListLeavesNoDanglingState() {
        Booking booking = service.requestBooking(
                "S-1", TestFixtures.LAB_A, ts1, Priority.NORMAL);

        assertTrue(service.cancelBooking(booking.getId()).isEmpty());
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        assertTrue(service.confirmedFor(TestFixtures.LAB_A).isEmpty());
        assertTrue(service.waitingList(TestFixtures.LAB_A, ts1).isEmpty());
        assertTrue(service.priorityOrder().isEmpty());
        assertTrue(resources.findById(TestFixtures.LAB_A).orElseThrow().isAvailable());
        assertThrows(InvalidOperationException.class,
                () -> service.cancelBooking(booking.getId()));
    }

    @Test
    void cancellingWaitingBookingRemovesItFromWaitlistAndPriorityQueue() {
        Booking confirmed = service.requestBooking(
                "S-1", TestFixtures.LAB_A, ts1, Priority.NORMAL);
        Booking waiting = service.requestBooking(
                "S-2", TestFixtures.LAB_A, ts1, Priority.HIGH);

        assertTrue(service.cancelBooking(waiting.getId()).isEmpty());
        assertEquals(BookingStatus.CANCELLED, waiting.getStatus());
        assertTrue(service.waitingList(TestFixtures.LAB_A, ts1).isEmpty());
        assertTrue(service.priorityOrder().isEmpty());
        assertEquals(List.of(confirmed), service.confirmedFor(TestFixtures.LAB_A));

        assertTrue(service.cancelBooking(confirmed.getId()).isEmpty());
        assertTrue(resources.findById(TestFixtures.LAB_A).orElseThrow().isAvailable());
    }

    @Test
    void sameRoomInDifferentSlotsCanBothBeConfirmed() {
        Booking first = service.requestBooking(
                "S-1", TestFixtures.LAB_A, ts1, Priority.NORMAL);
        Booking second = service.requestBooking(
                "S-2", TestFixtures.LAB_A, ts3, Priority.NORMAL);

        assertEquals(2, service.confirmedFor(TestFixtures.LAB_A).size());
        assertFalse(resources.findById(TestFixtures.LAB_A).orElseThrow().isAvailable());

        assertTrue(service.cancelBooking(first.getId()).isEmpty());
        assertFalse(resources.findById(TestFixtures.LAB_A).orElseThrow().isAvailable());
        assertTrue(service.cancelBooking(second.getId()).isEmpty());
        assertTrue(resources.findById(TestFixtures.LAB_A).orElseThrow().isAvailable());
    }

    @Test
    void duplicateActiveRequestBySameStudentIsRejectedWithoutStateChange() {
        service.requestBooking("S-1", TestFixtures.LAB_A, ts1, Priority.NORMAL);

        assertThrows(InvalidOperationException.class,
                () -> service.requestBooking("S-1", TestFixtures.LAB_A, ts1, Priority.HIGH));
        assertEquals(1, service.confirmedFor(TestFixtures.LAB_A).size());
        assertTrue(service.waitingList(TestFixtures.LAB_A, ts1).isEmpty());
        assertTrue(service.priorityOrder().isEmpty());
        assertThrows(DuplicateIdException.class, () -> service.addStudent("S-1"));
        assertThrows(IllegalArgumentException.class, () -> service.addStudent(" "));
    }

    @Test
    void unknownIdsProduceExplicitErrors() {
        assertThrows(NotFoundException.class,
                () -> service.requestBooking("S-404", TestFixtures.LAB_A, ts1, Priority.NORMAL));
        assertThrows(NotFoundException.class,
                () -> service.requestBooking("S-1", "R-404", ts1, Priority.NORMAL));
        assertThrows(NotFoundException.class, () -> service.cancelBooking("BK-404"));
        assertThrows(NotFoundException.class, () -> service.bookingStatus("BK-404"));
        assertThrows(NotFoundException.class, () -> service.confirmedFor("R-404"));
        assertThrows(NotFoundException.class, () -> service.waitingList("R-404", ts1));
        assertTrue(service.priorityOrder().isEmpty());
    }

    @Test
    void repositoryContractStoresAndFindsBookings() {
        Booking booking = service.requestBooking(
                "S-1", TestFixtures.LAB_A, ts1, Priority.NORMAL);

        assertTrue(service.findById(booking.getId()).isPresent());
        assertEquals(List.of(booking), service.findAll());
        assertEquals(List.of(booking), service.findByStudentId("S-1"));
        assertEquals(List.of(booking), service.findByResourceId(TestFixtures.LAB_A));
        assertTrue(service.findById("BK-404").isEmpty());

        Booking manual = new Booking("Z-1", "S-2", TestFixtures.LAB_B, ts3, Priority.LOW);
        service.save(manual);
        assertEquals(List.of(booking.getId(), manual.getId()),
                service.findAll().stream().map(Booking::getId).toList());

        service.remove(manual.getId());
        assertTrue(service.findById(manual.getId()).isEmpty());
        assertThrows(NotFoundException.class, () -> service.remove(manual.getId()));
    }

    @Test
    void nothingIsPrinted() {
        PrintStream original = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured));
        try {
            Booking first = service.requestBooking(
                    "S-1", TestFixtures.LAB_A, ts1, Priority.NORMAL);
            Booking second = service.requestBooking(
                    "S-2", TestFixtures.LAB_A, ts1, Priority.HIGH);
            service.cancelBooking(first.getId());
            service.waitingList(TestFixtures.LAB_A, ts1);
            service.priorityOrder();
            service.bookingStatus(second.getId());
            service.confirmedFor(TestFixtures.LAB_A);
        } finally {
            System.setOut(original);
        }
        assertEquals("", captured.toString());
    }
}
