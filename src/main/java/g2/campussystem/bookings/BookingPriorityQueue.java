package g2.campussystem.bookings;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Stores StudentRequest values in an array-backed binary min-heap, a tree-shaped
 * array in which each parent ranks ahead of its children. Requests are ordered
 * by highest priority first (HIGH before NORMAL before LOW), then by earliest
 * request time, and finally by student, resource and time-slot identifiers so
 * that ties are resolved deterministically. Since StudentRequest carries no
 * separate booking identifier, the student identifier is the first tie-breaker
 * used here.
 *
 * <p>Insertion (offer), polling (poll) and arbitrary removal
 * take O(log n) time. Inspecting the top element (peek) is O(1),
 * building a heap from an existing list is O(n), and total space usage is
 * O(n).</p>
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

    /** Copies requests into the heap array, then builds the heap bottom-up in O(n) time. */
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

    /**
     * Inserts a request at the next free position and restores the heap ordering
     * by moving it upward as needed. The request must be non-null.
     */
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
     * Removes and returns the highest-priority request. The last element in the
     * heap array is moved to the root and sifted down to restore the heap
     * ordering.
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
     * Returns the highest-priority request without removing it from the queue.
     *
     * @throws NoSuchElementException if the queue is empty
     */
    public StudentRequest peek() {
        if (size == 0) {
            throw new NoSuchElementException("Priority queue is empty");
        }
        return heap[0];
    }

    /**
     * Removes one request equal to the supplied value, if such a request is
     * present, and restores the heap ordering. Returns true when a match was
     * removed and false otherwise. The argument must be non-null.
     */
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

    /**
     * Removes the first queued request that belongs to the given student
     * identifier, if one is present. Returns true when a request was removed and
     * false otherwise. The argument must be non-null.
     */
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

    /**
     * Returns the queued requests in priority order without modifying the heap.
     * The method copies the heap first and then repeatedly extracts the smallest
     * element from the copy, so it takes O(n log n) time and leaves the original
     * heap unchanged.
     */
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

    /**
     * Verifies that every child ranks at or after its parent. This
     * package-private check is used by tests to assert the heap property.
     */
    boolean isHeapOrdered() {
        for (int i = 1; i < size; i++) {
            if (ORDER.compare(heap[i], heap[(i - 1) / 2]) < 0) {
                return false;
            }
        }
        return true;
    }
}
