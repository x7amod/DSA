package g2.campussystem.bookings;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Array-backed binary min-heap of {@link StudentRequest} values. Ordering is
 * highest priority first ({@code HIGH} before {@code NORMAL} before {@code LOW}),
 * then earliest request time, then student, resource and time-slot ids so ties
 * are deterministic. Because {@link StudentRequest} has no separate booking id,
 * the student id is the first id used to break a tie.
 *
 * <p>{@code offer}, {@code poll} and arbitrary removal take O(log n) time;
 * {@code peek} is O(1); heapifying an existing list is O(n). Space is O(n).</p>
 */
public final class BookingPriorityQueue {

    private static final int DEFAULT_CAPACITY = 10;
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

    private StudentRequest[] heap;
    private int size;

    public BookingPriorityQueue() {
        heap = new StudentRequest[DEFAULT_CAPACITY];
    }

    /** Copies {@code requests}, then builds the heap bottom-up in O(n) time. */
    public BookingPriorityQueue(List<StudentRequest> requests) {
        Objects.requireNonNull(requests, "requests");
        heap = new StudentRequest[Math.max(DEFAULT_CAPACITY, requests.size())];
        for (int i = 0; i < requests.size(); i++) {
            heap[i] = Objects.requireNonNull(requests.get(i), "request");
        }
        size = requests.size();
        for (int i = size / 2 - 1; i >= 0; i--) {
            siftDown(heap, i, size);
        }
    }

    /** Inserts a request and restores the heap property. */
    public void offer(StudentRequest request) {
        Objects.requireNonNull(request, "request");
        if (size == heap.length) {
            heap = Arrays.copyOf(heap, heap.length * 2);
        }
        heap[size] = request;
        siftUp(heap, size);
        size++;
    }

    /**
     * Removes and returns the highest-priority request.
     *
     * @throws NoSuchElementException if the queue is empty
     */
    public StudentRequest poll() {
        if (size == 0) {
            throw new NoSuchElementException("Priority queue is empty");
        }
        StudentRequest top = heap[0];
        size--;
        if (size > 0) {
            heap[0] = heap[size];
            heap[size] = null;
            siftDown(heap, 0, size);
        } else {
            heap[0] = null;
        }
        return top;
    }

    /**
     * Returns the highest-priority request without removing it.
     *
     * @throws NoSuchElementException if the queue is empty
     */
    public StudentRequest peek() {
        if (size == 0) {
            throw new NoSuchElementException("Priority queue is empty");
        }
        return heap[0];
    }

    /** Removes one equal request, if present, and restores the heap property. */
    public boolean remove(StudentRequest request) {
        Objects.requireNonNull(request, "request");
        for (int i = 0; i < size; i++) {
            if (heap[i].equals(request)) {
                removeAt(i);
                return true;
            }
        }
        return false;
    }

    /** Removes the first queued request for {@code studentId}, if present. */
    public boolean remove(String studentId) {
        Objects.requireNonNull(studentId, "studentId");
        for (int i = 0; i < size; i++) {
            if (heap[i].getStudentId().equals(studentId)) {
                removeAt(i);
                return true;
            }
        }
        return false;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        Arrays.fill(heap, 0, size, null);
        size = 0;
    }

    /** Returns the queued requests in priority order without modifying the heap. */
    public List<StudentRequest> snapshot() {
        List<StudentRequest> ordered = new ArrayList<>(size);
        StudentRequest[] copy = Arrays.copyOf(heap, size);
        int remaining = size;
        while (remaining > 0) {
            ordered.add(copy[0]);
            remaining--;
            if (remaining > 0) {
                copy[0] = copy[remaining];
                siftDown(copy, 0, remaining);
            }
        }
        return ordered;
    }

    private StudentRequest removeAt(int index) {
        StudentRequest removed = heap[index];
        size--;
        if (index < size) {
            heap[index] = heap[size];
            heap[size] = null;
            if (index > 0
                    && ORDER.compare(heap[index], heap[(index - 1) / 2]) < 0) {
                siftUp(heap, index);
            } else {
                siftDown(heap, index, size);
            }
        } else {
            heap[size] = null;
        }
        return removed;
    }

    private static void siftUp(StudentRequest[] array, int index) {
        while (index > 0) {
            int parent = (index - 1) / 2;
            if (ORDER.compare(array[index], array[parent]) >= 0) {
                break;
            }
            StudentRequest temp = array[index];
            array[index] = array[parent];
            array[parent] = temp;
            index = parent;
        }
    }

    private static void siftDown(StudentRequest[] array, int index, int count) {
        while (true) {
            int left = index * 2 + 1;
            if (left >= count) {
                break;
            }
            int smallest = left;
            int right = left + 1;
            if (right < count && ORDER.compare(array[right], array[left]) < 0) {
                smallest = right;
            }
            if (ORDER.compare(array[index], array[smallest]) <= 0) {
                break;
            }
            StudentRequest temp = array[index];
            array[index] = array[smallest];
            array[smallest] = temp;
            index = smallest;
        }
    }

    /** Package-private check used by tests to assert the heap property. */
    boolean isHeapOrdered() {
        for (int i = 1; i < size; i++) {
            if (ORDER.compare(heap[i], heap[(i - 1) / 2]) < 0) {
                return false;
            }
        }
        return true;
    }
}
