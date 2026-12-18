package g2.campussystem.bookings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import g2.campussystem.shared.Priority;
import g2.campussystem.shared.TestFixtures;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

class CircularQueueTest {

    @Test
    void enqueueDequeueAndPeekAreFifo() {
        CircularQueue<String> queue = new CircularQueue<>(3);

        queue.enqueue("A");
        queue.enqueue("B");
        queue.enqueue("C");
        assertEquals(3, queue.size());
        assertFalse(queue.isEmpty());
        assertEquals("A", queue.peek());
        assertEquals("A", queue.dequeue());
        assertEquals("B", queue.dequeue());
        assertEquals("C", queue.dequeue());
        assertTrue(queue.isEmpty());
        assertEquals(0, queue.size());
    }

    @Test
    void emptyDequeueAndPeekThrow() {
        CircularQueue<String> queue = new CircularQueue<>();

        assertThrows(NoSuchElementException.class, queue::dequeue);
        assertThrows(NoSuchElementException.class, queue::peek);
        assertThrows(NullPointerException.class, () -> queue.enqueue(null));
    }

    @Test
    void wrapAroundKeepsOrderAcrossManyCycles() {
        CircularQueue<Integer> queue = new CircularQueue<>(4);
        List<Integer> expected = new ArrayList<>();
        int next = 0;

        for (int i = 0; i < 120; i++) {
            queue.enqueue(next);
            expected.add(next++);
            if (i % 3 == 2) {
                assertEquals(expected.remove(0), queue.dequeue());
            }
            assertEquals(expected.get(0), queue.peek());
        }
        assertEquals(expected, queue.snapshot());
        while (!queue.isEmpty()) {
            assertEquals(expected.remove(0), queue.dequeue());
        }
        assertTrue(expected.isEmpty());
    }

    @Test
    void growthDoublesCapacityAndPreservesFifoOrder() {
        CircularQueue<Integer> queue = new CircularQueue<>(2);
        for (int i = 0; i < 5; i++) {
            queue.enqueue(i);
        }

        assertEquals(List.of(0, 1, 2, 3, 4), queue.snapshot());
        for (int i = 0; i < 5; i++) {
            assertEquals(i, queue.dequeue());
        }

        // The queue wraps before it grows, so unread elements span the wrap point during expansion.
        queue.enqueue(10);
        queue.enqueue(11);
        assertEquals(10, queue.dequeue());
        queue.enqueue(12);
        queue.enqueue(13);
        queue.enqueue(14);
        queue.enqueue(15);
        assertEquals(List.of(11, 12, 13, 14, 15), queue.snapshot());
    }

    @Test
    void containsAndRemoveHandleHeadTailMiddleAndDuplicates() {
        CircularQueue<String> queue = new CircularQueue<>(4);
        for (String value : List.of("A", "B", "C", "D")) {
            queue.enqueue(value);
        }

        assertTrue(queue.contains("B"));
        assertFalse(queue.contains("Z"));
        assertFalse(queue.contains(null));

        assertTrue(queue.remove("A")); // Remove the head element.
        assertEquals(List.of("B", "C", "D"), queue.snapshot());
        assertTrue(queue.remove("D")); // Remove the tail element.
        assertEquals(List.of("B", "C"), queue.snapshot());
        queue.enqueue("B");
        assertTrue(queue.remove("B")); // After wrapping, remove only the first duplicate in the middle.
        assertEquals(List.of("C", "B"), queue.snapshot());
        assertTrue(queue.remove("B"));
        assertEquals(List.of("C"), queue.snapshot());
        assertFalse(queue.remove("missing"));

        queue.clear();
        assertTrue(queue.isEmpty());
        assertTrue(queue.snapshot().isEmpty());
    }

    @Test
    void clearOnWrappedQueueResetsIt() {
        CircularQueue<String> queue = new CircularQueue<>(3);
        queue.enqueue("A");
        queue.enqueue("B");
        assertEquals("A", queue.dequeue());
        queue.enqueue("C");
        queue.enqueue("D");

        queue.clear();
        assertTrue(queue.isEmpty());
        queue.enqueue("X");
        assertEquals("X", queue.peek());
        assertEquals("X", queue.dequeue());
    }

    @Test
    void requestQueueIsTypedFifoWaitingList() {
        RequestQueue queue = new RequestQueue();
        LocalDateTime now = LocalDateTime.of(2026, 9, 7, 9, 0);
        StudentRequest first = new StudentRequest(
                "S-1", TestFixtures.LAB_A, TestFixtures.timeSlot("TS-1"), Priority.LOW, now);
        StudentRequest second = new StudentRequest(
                "S-2", TestFixtures.LAB_A, TestFixtures.timeSlot("TS-1"), Priority.HIGH, now);

        queue.enqueue(first);
        queue.enqueue(second);

        assertEquals(2, queue.size());
        assertTrue(queue.contains(first));
        assertEquals(first, queue.peek());
        assertEquals(List.of(first, second), queue.snapshot());
        assertEquals(first, queue.dequeue());
        assertTrue(queue.remove(second));
        assertTrue(queue.isEmpty());
    }
}
