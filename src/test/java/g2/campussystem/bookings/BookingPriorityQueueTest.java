package g2.campussystem.bookings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import g2.campussystem.shared.Priority;
import g2.campussystem.shared.TestFixtures;
import g2.campussystem.shared.TimeSlot;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;
import org.junit.jupiter.api.Test;

class BookingPriorityQueueTest {

    private static final LocalDateTime BASE = LocalDateTime.of(2026, 9, 7, 8, 0);
    private static final Comparator<StudentRequest> ORDER = (a, b) -> {
        int result = Integer.compare(a.getPriority().ordinal(), b.getPriority().ordinal());
        if (result != 0) {
            return result;
        }
        result = a.getRequestTime().compareTo(b.getRequestTime());
        if (result != 0) {
            return result;
        }
        result = a.getStudentId().compareTo(b.getStudentId());
        if (result != 0) {
            return result;
        }
        result = a.getResourceId().compareTo(b.getResourceId());
        if (result != 0) {
            return result;
        }
        return a.getTimeSlot().getId().compareTo(b.getTimeSlot().getId());
    };

    private static StudentRequest request(String studentId, Priority priority, int minute) {
        return request(studentId, TestFixtures.LAB_A, "TS-1", priority, minute);
    }

    private static StudentRequest request(String studentId, String resourceId, String slotId,
                                          Priority priority, int minute) {
        TimeSlot slot = TestFixtures.timeSlot(slotId);
        return new StudentRequest(studentId, resourceId, slot, priority,
                BASE.plusMinutes(minute));
    }

    private static void assertHeap(BookingPriorityQueue queue) {
        assertTrue(queue.isHeapOrdered(), "heap property must hold");
    }

    @Test
    void emptyPollAndPeekThrow() {
        BookingPriorityQueue queue = new BookingPriorityQueue();

        assertTrue(queue.isEmpty());
        assertThrows(NoSuchElementException.class, queue::poll);
        assertThrows(NoSuchElementException.class, queue::peek);
        assertHeap(queue);
    }

    @Test
    void singleElementPeekPollAndClear() {
        BookingPriorityQueue queue = new BookingPriorityQueue();
        StudentRequest only = request("S-1", Priority.NORMAL, 0);

        queue.offer(only);
        assertHeap(queue);
        assertEquals(1, queue.size());
        assertEquals(only, queue.peek());
        assertEquals(only, queue.poll());
        assertHeap(queue);
        assertTrue(queue.isEmpty());

        queue.offer(only);
        queue.clear();
        assertHeap(queue);
        assertTrue(queue.isEmpty());
        assertEquals(0, queue.size());
    }

    @Test
    void offersAndPollsInPriorityThenTimeThenIdOrder() {
        BookingPriorityQueue queue = new BookingPriorityQueue();
        StudentRequest lowEarly = request("S-2", Priority.LOW, 0);
        StudentRequest highLate = request("S-1", Priority.HIGH, 5);
        StudentRequest normalEarly = request("S-3", Priority.NORMAL, 1);
        StudentRequest normalSameTimeB = request("S-4", Priority.NORMAL, 2);
        StudentRequest normalSameTimeA = request("S-1", Priority.NORMAL, 2);

        for (StudentRequest r : List.of(lowEarly, highLate, normalEarly,
                normalSameTimeB, normalSameTimeA)) {
            queue.offer(r);
            assertHeap(queue);
        }

        assertEquals(List.of(highLate, normalEarly, normalSameTimeA,
                normalSameTimeB, lowEarly), queue.snapshot());
        assertEquals(highLate, queue.poll());
        assertHeap(queue);
        assertEquals(normalEarly, queue.poll());
        assertHeap(queue);
        assertEquals(normalSameTimeA, queue.poll());
        assertHeap(queue);
        assertEquals(normalSameTimeB, queue.poll());
        assertHeap(queue);
        assertEquals(lowEarly, queue.poll());
        assertHeap(queue);
        assertTrue(queue.isEmpty());
    }

    @Test
    void hundredRandomisedInsertsComeOutInSortedOrder() {
        Random random = new Random(42);
        Priority[] priorities = Priority.values();
        List<StudentRequest> inserted = new ArrayList<>();
        BookingPriorityQueue queue = new BookingPriorityQueue();

        for (int i = 0; i < 100; i++) {
            StudentRequest r = request("S-" + i,
                    priorities[random.nextInt(priorities.length)],
                    random.nextInt(50));
            inserted.add(r);
            queue.offer(r);
            assertHeap(queue);
        }

        List<StudentRequest> expected = new ArrayList<>(inserted);
        expected.sort(ORDER);
        List<StudentRequest> polled = new ArrayList<>();
        while (!queue.isEmpty()) {
            polled.add(queue.poll());
            assertHeap(queue);
        }
        assertEquals(expected, polled);
    }

    @Test
    void allEqualPrioritiesAndDuplicateRequestsAreHandled() {
        BookingPriorityQueue queue = new BookingPriorityQueue();
        StudentRequest first = request("S-1", Priority.HIGH, 0);
        StudentRequest same = request("S-1", Priority.HIGH, 0);
        StudentRequest later = request("S-2", Priority.HIGH, 1);

        queue.offer(first);
        queue.offer(later);
        queue.offer(same);
        assertHeap(queue);

        assertEquals(List.of(first, same, later), queue.snapshot());
        assertEquals(first, queue.poll());
        assertHeap(queue);
        assertEquals(same, queue.poll());
        assertHeap(queue);
        assertEquals(later, queue.poll());
        assertHeap(queue);
    }

    @Test
    void heapifyFromListMatchesOffersAndLeavesInputUnchanged() {
        List<StudentRequest> input = new ArrayList<>(List.of(
                request("S-3", Priority.LOW, 4),
                request("S-1", Priority.HIGH, 2),
                request("S-2", Priority.NORMAL, 1),
                request("S-4", Priority.HIGH, 1)));
        List<StudentRequest> copy = new ArrayList<>(input);

        BookingPriorityQueue queue = new BookingPriorityQueue(input);
        assertHeap(queue);
        assertEquals(copy, input);

        BookingPriorityQueue byOffers = new BookingPriorityQueue();
        for (StudentRequest r : input) {
            byOffers.offer(r);
        }
        assertEquals(byOffers.snapshot(), queue.snapshot());
        assertEquals(input.get(3), queue.peek());

        BookingPriorityQueue empty = new BookingPriorityQueue(List.of());
        assertTrue(empty.isEmpty());
        assertHeap(empty);
    }

    @Test
    void removeArbitraryElementsRestoresHeapProperty() {
        BookingPriorityQueue queue = new BookingPriorityQueue();
        List<StudentRequest> requests = List.of(
                request("S-1", Priority.LOW, 6),
                request("S-2", Priority.HIGH, 3),
                request("S-3", Priority.NORMAL, 2),
                request("S-4", Priority.LOW, 1),
                request("S-5", Priority.HIGH, 0),
                request("S-6", Priority.NORMAL, 5));
        for (StudentRequest r : requests) {
            queue.offer(r);
            assertHeap(queue);
        }

        // Removals target an internal node, a leaf and the root, followed by a missing element.
        assertTrue(queue.remove(requests.get(2)));
        assertHeap(queue);
        assertEquals(5, queue.size());
        assertFalse(queue.snapshot().contains(requests.get(2)));

        assertTrue(queue.remove(requests.get(5)));
        assertHeap(queue);

        assertTrue(queue.remove(requests.get(4)));
        assertHeap(queue);

        assertFalse(queue.remove(request("S-99", Priority.LOW, 99)));
        assertHeap(queue);
        assertEquals(3, queue.size());
    }

    @Test
    void removeByStudentIdFindsAndKeepsHeapValid() {
        BookingPriorityQueue queue = new BookingPriorityQueue();
        queue.offer(request("S-1", Priority.LOW, 1));
        queue.offer(request("S-2", Priority.HIGH, 2));
        queue.offer(request("S-3", Priority.NORMAL, 3));
        assertHeap(queue);

        assertTrue(queue.remove("S-2"));
        assertHeap(queue);
        assertFalse(queue.remove("S-404"));
        assertEquals(List.of("S-3", "S-1"),
                queue.snapshot().stream().map(StudentRequest::getStudentId).toList());
    }

    @Test
    void offeringPastInitialCapacityGrowsTheHeap() {
        BookingPriorityQueue queue = new BookingPriorityQueue();
        for (int i = 25; i >= 1; i--) {
            queue.offer(request("S-" + i, Priority.NORMAL, i));
            assertHeap(queue);
        }
        assertEquals(25, queue.size());
        assertEquals("S-1", queue.peek().getStudentId());
        while (!queue.isEmpty()) {
            queue.poll();
            assertHeap(queue);
        }
    }
}
