package g2.campussystem.bookings;

import java.util.List;

/**
 * Represents a FIFO waiting list of StudentRequest values, delegating storage
 * and ordering to a CircularQueue. Requests leave the queue in the same order
 * in which they were added.
 */
public final class RequestQueue {

    private final CircularQueue<StudentRequest> requests = new CircularQueue<>();

    public void enqueue(StudentRequest request) {
        requests.enqueue(request);
    }

    public StudentRequest dequeue() {
        return requests.dequeue();
    }

    public StudentRequest peek() {
        return requests.peek();
    }

    public int size() {
        return requests.size();
    }

    public boolean isEmpty() {
        return requests.isEmpty();
    }

    public void clear() {
        requests.clear();
    }

    public boolean contains(StudentRequest request) {
        return requests.contains(request);
    }

    public boolean remove(StudentRequest request) {
        return requests.remove(request);
    }

    /** Returns a new list containing the requests in FIFO order without modifying the queue. */
    public List<StudentRequest> snapshot() {
        return requests.snapshot();
    }
}
