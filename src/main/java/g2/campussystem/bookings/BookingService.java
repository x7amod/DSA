package g2.campussystem.bookings;

import g2.campussystem.resources.ResourceService;
import g2.campussystem.shared.DomainChecks;
import g2.campussystem.shared.DuplicateIdException;
import g2.campussystem.shared.InvalidOperationException;
import g2.campussystem.shared.MergeSort;
import g2.campussystem.shared.NotFoundException;
import g2.campussystem.shared.Priority;
import g2.campussystem.shared.Resource;
import g2.campussystem.shared.TimeSlot;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Serves as the facade for the bookings module. When a student requests a free
 * room and slot, the booking is confirmed immediately. If the room and slot are
 * already occupied, the request becomes WAITING and is added both to
 * the FIFO (first-in, first-out) waiting list for that room and slot and to the
 * priority queue of pending requests.
 *
 * <p>Cancelling a confirmed booking promotes the first request from the matching
 * waiting list. Calling processRequests() works differently: it removes the
 * highest-priority pending request and confirms it if its room and slot are free.
 * Room availability and popularity are updated through ResourceService, so this
 * service does not maintain a second copy of resource data. The service produces
 * no console output.</p>
 *
 * <h2>Complexity</h2>
 * <ul>
 *   <li>Lookups, student registration and slot occupancy checks take O(1)
 *       average time because they rely on hash maps and sets.</li>
 *   <li>requestBooking takes O(log n) when the request enters the priority queue
 *       and O(1) average time otherwise.</li>
 *   <li>processRequests takes O(log n) to poll and re-offer a request, plus O(w)
 *       to remove it from one waiting list, where w is the length of that
 *       room and slot's waiting list.</li>
 *   <li>cancelBooking takes O(n) in the worst case to remove a waiting request
 *       from its queue and to scan query results; promotion itself takes
 *       O(log n + w).</li>
 *   <li>confirmedFor, waitingList, priorityOrder and repository queries take
 *       between O(n) and O(n log n) time.</li>
 * </ul>
 */
public final class BookingService implements BookingRepository {

    private static final Comparator<Booking> BY_ID =
            (a, b) -> a.getId().compareTo(b.getId());
    private static final Comparator<Booking> BY_SLOT_THEN_ID = (a, b) -> {
        int byStart = a.getTimeSlot().getStart().compareTo(b.getTimeSlot().getStart());
        if (byStart != 0) {
            return byStart;
        }
        int bySlot = a.getTimeSlot().getId().compareTo(b.getTimeSlot().getId());
        return bySlot != 0 ? bySlot : a.getId().compareTo(b.getId());
    };

    private record SlotKey(String resourceId, TimeSlot timeSlot) {
    }

    private record ActiveRequest(String studentId, String resourceId, TimeSlot timeSlot) {
    }

    private record Entry(Booking booking, StudentRequest request) {
    }

    private final ResourceService resources;
    private final Set<String> students = new HashSet<>();
    private final Map<String, Entry> entries = new HashMap<>();
    private final Map<StudentRequest, String> bookingIdByRequest = new HashMap<>();
    private final Map<SlotKey, String> confirmedBySlot = new HashMap<>();
    private final Map<SlotKey, RequestQueue> waitingLists = new HashMap<>();
    private final Map<String, Integer> confirmedCountByResource = new HashMap<>();
    private final Set<ActiveRequest> activeRequests = new HashSet<>();
    private final BookingPriorityQueue pending = new BookingPriorityQueue();

    private long nextBookingNumber;
    private LocalDateTime lastRequestTime;

    public BookingService(ResourceService resources) {
        this.resources = Objects.requireNonNull(resources, "resources");
    }

    // Student registration

    /**
     * Registers a student who is allowed to make booking requests. Blank
     * identifiers are rejected with an IllegalArgumentException, and an
     * identifier that is already registered raises a DuplicateIdException.
     */
    public void addStudent(String studentId) {
        DomainChecks.requireText(studentId, "studentId");
        if (!students.add(studentId)) {
            throw new DuplicateIdException(studentId);
        }
    }

    // Booking request lifecycle

    /**
     * Creates a booking request for the given student, resource, time slot and
     * priority. The booking is confirmed immediately when the room and slot have
     * neither a confirmed booking nor a waiting list. Otherwise the booking is
     * stored with the WAITING status and added to the waiting list and
     * the priority queue.
     *
     * @throws NotFoundException         unknown student or resource
     * @throws InvalidOperationException this student already has an active request
     *                                   for the same room and slot
     */
    public Booking requestBooking(String studentId, String resourceId,
                                  TimeSlot timeSlot, Priority priority) {
        DomainChecks.requireText(studentId, "studentId");
        DomainChecks.requireText(resourceId, "resourceId");
        Objects.requireNonNull(timeSlot, "timeSlot");
        Objects.requireNonNull(priority, "priority");

        requireStudent(studentId);
        requireResource(resourceId);

        ActiveRequest active = new ActiveRequest(studentId, resourceId, timeSlot);
        if (!activeRequests.add(active)) {
            throw new InvalidOperationException("Student '" + studentId
                    + "' already has an active booking for '" + resourceId
                    + "' in " + timeSlot.getId());
        }

        SlotKey key = new SlotKey(resourceId, timeSlot);
        StudentRequest request = new StudentRequest(
                studentId, resourceId, timeSlot, priority, nextRequestTime());
        Booking booking = new Booking(
                nextBookingId(), studentId, resourceId, timeSlot, priority, BookingStatus.WAITING);
        entries.put(booking.getId(), new Entry(booking, request));

        boolean free = !confirmedBySlot.containsKey(key) && !waitingLists.containsKey(key);
        if (free) {
            confirm(booking);
        } else {
            bookingIdByRequest.put(request, booking.getId());
            pending.offer(request);
            waitingLists.computeIfAbsent(key, ignored -> new RequestQueue()).enqueue(request);
        }
        return booking;
    }

    /**
     * Removes the highest-priority pending request and confirms it when its room
     * and slot are free. If the room and slot are still occupied, the request is
     * placed back into the priority queue and the rest of the state remains
     * unchanged.
     */
    public Optional<Booking> processRequests() {
        if (pending.isEmpty()) {
            return Optional.empty();
        }
        StudentRequest request = pending.poll();
        String bookingId = bookingIdByRequest.get(request);
        Entry entry = bookingId == null ? null : entries.get(bookingId);
        if (entry == null || entry.booking().getStatus() != BookingStatus.WAITING) {
            bookingIdByRequest.remove(request);
            return Optional.empty();
        }

        SlotKey key = new SlotKey(request.getResourceId(), request.getTimeSlot());
        if (confirmedBySlot.containsKey(key)) {
            pending.offer(request);
            return Optional.empty();
        }

        RequestQueue waiting = waitingLists.get(key);
        if (waiting != null) {
            waiting.remove(request);
            if (waiting.isEmpty()) {
                waitingLists.remove(key);
            }
        }
        bookingIdByRequest.remove(request);
        confirm(entry.booking());
        return Optional.of(entry.booking());
    }

    /**
     * Cancels the booking with the given identifier. Cancelling a confirmed
     * booking releases its hold on the slot and promotes the first request from
     * the waiting list for the same room and slot, returning the promoted
     * booking. Cancelling a waiting booking removes it from both the waiting list
     * and the priority queue.
     *
     * @return the promoted booking, or empty if no request was waiting
     * @throws NotFoundException         unknown booking id
     * @throws InvalidOperationException booking is already cancelled
     */
    public Optional<Booking> cancelBooking(String bookingId) {
        Entry entry = requireEntry(bookingId);
        Booking booking = entry.booking();
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new InvalidOperationException(
                    "Booking '" + bookingId + "' is already cancelled");
        }

        SlotKey key = new SlotKey(booking.getResourceId(), booking.getTimeSlot());
        activeRequests.remove(new ActiveRequest(
                booking.getStudentId(), booking.getResourceId(), booking.getTimeSlot()));
        bookingIdByRequest.remove(entry.request());

        if (booking.getStatus() == BookingStatus.WAITING) {
            RequestQueue waiting = waitingLists.get(key);
            if (waiting != null) {
                waiting.remove(entry.request());
                if (waiting.isEmpty()) {
                    waitingLists.remove(key);
                }
            }
            if (entry.request() != null) {
                pending.remove(entry.request());
            }
            booking.setStatus(BookingStatus.CANCELLED);
            return Optional.empty();
        }

        booking.setStatus(BookingStatus.CANCELLED);
        confirmedBySlot.remove(key);
        decrementConfirmed(booking.getResourceId());

        RequestQueue waiting = waitingLists.get(key);
        if (waiting == null || waiting.isEmpty()) {
            waitingLists.remove(key);
            refreshAvailability(booking.getResourceId());
            return Optional.empty();
        }

        StudentRequest next = waiting.dequeue();
        if (waiting.isEmpty()) {
            waitingLists.remove(key);
        }
        pending.remove(next);
        String promotedId = bookingIdByRequest.remove(next);
        Entry promotedEntry = promotedId == null ? null : entries.get(promotedId);
        if (promotedEntry == null) {
            throw new IllegalStateException("Waiting list references an unknown request");
        }
        Booking promoted = promotedEntry.booking();
        confirm(promoted);
        return Optional.of(promoted);
    }

    // Query operations

    /**
     * Returns the confirmed bookings for a resource, ordered first by slot start
     * time and then by booking identifier. The resource identifier is validated,
     * and the result is produced with a stable merge sort in O(n log n) time.
     */
    public List<Booking> confirmedFor(String resourceId) {
        requireResource(resourceId);
        List<Booking> result = new ArrayList<>();
        for (Entry entry : entries.values()) {
            Booking booking = entry.booking();
            if (booking.getStatus() == BookingStatus.CONFIRMED
                    && booking.getResourceId().equals(resourceId)) {
                result.add(booking);
            }
        }
        return MergeSort.sortedCopy(result, BY_SLOT_THEN_ID);
    }

    /**
     * Returns a snapshot of the FIFO waiting list for one room and time slot. If
     * no waiting list exists for that pair, an empty list is returned. The
     * resource identifier must be valid and the time slot non-null.
     */
    public List<StudentRequest> waitingList(String resourceId, TimeSlot timeSlot) {
        requireResource(resourceId);
        Objects.requireNonNull(timeSlot, "timeSlot");
        RequestQueue waiting = waitingLists.get(new SlotKey(resourceId, timeSlot));
        return waiting == null ? List.of() : waiting.snapshot();
    }

    /**
     * Returns the pending requests in priority order, with the highest priority
     * first, without modifying the queue.
     */
    public List<StudentRequest> priorityOrder() {
        return pending.snapshot();
    }

    /**
     * Returns the current status of the booking with the given identifier.
     *
     * @throws NotFoundException if the booking id is unknown
     */
    public BookingStatus bookingStatus(String bookingId) {
        return requireEntry(bookingId).booking().getStatus();
    }

    // BookingRepository storage operations

    /**
     * Stores a booking directly as a low-level repository operation. Booking
     * lifecycle rules such as queue membership are not updated here, so normal
     * creation should go through requestBooking.
     */
    @Override
    public void save(Booking booking) {
        Objects.requireNonNull(booking, "booking");
        Entry existing = entries.get(booking.getId());
        entries.put(booking.getId(), new Entry(
                booking, existing == null ? null : existing.request()));
    }

    /**
     * Deletes a booking at the repository level. Unlike cancelBooking, this
     * operation does not promote a waiting request, so callers that need normal
     * cancellation behaviour should use the service method instead.
     */
    @Override
    public void remove(String id) {
        Entry entry = requireEntry(id);
        Booking booking = entry.booking();
        SlotKey key = new SlotKey(booking.getResourceId(), booking.getTimeSlot());

        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            confirmedBySlot.remove(key);
            decrementConfirmed(booking.getResourceId());
            refreshAvailability(booking.getResourceId());
        } else if (booking.getStatus() == BookingStatus.WAITING) {
            RequestQueue waiting = waitingLists.get(key);
            if (waiting != null) {
                waiting.remove(entry.request());
                if (waiting.isEmpty()) {
                    waitingLists.remove(key);
                }
            }
            if (entry.request() != null) {
                pending.remove(entry.request());
            }
        }
        activeRequests.remove(new ActiveRequest(
                booking.getStudentId(), booking.getResourceId(), booking.getTimeSlot()));
        bookingIdByRequest.remove(entry.request());
        entries.remove(id);
    }

    @Override
    public Optional<Booking> findById(String id) {
        Entry entry = id == null ? null : entries.get(id);
        return entry == null ? Optional.empty() : Optional.of(entry.booking());
    }

    @Override
    public List<Booking> findAll() {
        return sortedBookings(entries.values());
    }

    @Override
    public List<Booking> findByStudentId(String studentId) {
        Objects.requireNonNull(studentId, "studentId");
        List<Entry> matches = new ArrayList<>();
        for (Entry entry : entries.values()) {
            if (entry.booking().getStudentId().equals(studentId)) {
                matches.add(entry);
            }
        }
        return sortedBookings(matches);
    }

    @Override
    public List<Booking> findByResourceId(String resourceId) {
        Objects.requireNonNull(resourceId, "resourceId");
        List<Entry> matches = new ArrayList<>();
        for (Entry entry : entries.values()) {
            if (entry.booking().getResourceId().equals(resourceId)) {
                matches.add(entry);
            }
        }
        return sortedBookings(matches);
    }

    // Internal helpers

    private void confirm(Booking booking) {
        SlotKey key = new SlotKey(booking.getResourceId(), booking.getTimeSlot());
        booking.setStatus(BookingStatus.CONFIRMED);
        confirmedBySlot.put(key, booking.getId());
        confirmedCountByResource.merge(booking.getResourceId(), 1, Integer::sum);
        resources.setAvailability(booking.getResourceId(), false);
        resources.incrementPopularity(booking.getResourceId());
    }

    private void decrementConfirmed(String resourceId) {
        int count = confirmedCountByResource.getOrDefault(resourceId, 0);
        if (count <= 1) {
            confirmedCountByResource.remove(resourceId);
        } else {
            confirmedCountByResource.put(resourceId, count - 1);
        }
    }

    private void refreshAvailability(String resourceId) {
        resources.setAvailability(resourceId,
                !confirmedCountByResource.containsKey(resourceId));
    }

    private List<Booking> sortedBookings(Iterable<Entry> source) {
        List<Booking> bookings = new ArrayList<>();
        for (Entry entry : source) {
            bookings.add(entry.booking());
        }
        return MergeSort.sortedCopy(bookings, BY_ID);
    }

    private String nextBookingId() {
        String id;
        do {
            id = "BK-" + (++nextBookingNumber);
        } while (entries.containsKey(id));
        return id;
    }

    private LocalDateTime nextRequestTime() {
        LocalDateTime now = LocalDateTime.now();
        if (lastRequestTime != null && !now.isAfter(lastRequestTime)) {
            now = lastRequestTime.plusNanos(1);
        }
        lastRequestTime = now;
        return now;
    }

    private void requireStudent(String studentId) {
        Objects.requireNonNull(studentId, "studentId");
        if (!students.contains(studentId)) {
            throw new NotFoundException("student", studentId);
        }
    }

    private Resource requireResource(String resourceId) {
        DomainChecks.requireText(resourceId, "resourceId");
        return resources.findById(resourceId)
                .orElseThrow(() -> new NotFoundException("resource", resourceId));
    }

    private Entry requireEntry(String bookingId) {
        Entry entry = bookingId == null ? null : entries.get(bookingId);
        if (entry == null) {
            throw new NotFoundException("booking", String.valueOf(bookingId));
        }
        return entry;
    }
}
