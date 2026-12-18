package g2.campussystem.bookings;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Implements a generic FIFO (first-in, first-out) queue using a circular array
 * that doubles in capacity when it becomes full. The head index advances around
 * the array, which avoids shifting elements on each removal.
 *
 * <p>Enqueue, dequeue and peek take O(1) amortised time; contains and remove
 * scan the queue in O(n) time. Space usage is O(n).</p>
 *
 * @param <T> the type of element stored in the queue
 */
public final class CircularQueue<T> {

    private static final int DEFAULT_CAPACITY = 8;

    private Object[] elements;
    private int head;
    private int size;

    public CircularQueue() {
        this(DEFAULT_CAPACITY);
    }

    public CircularQueue(int initialCapacity) {
        if (initialCapacity <= 0) {
            throw new IllegalArgumentException("initialCapacity must be positive");
        }
        elements = new Object[initialCapacity];
    }

    /**
     * Adds an element at the tail of the queue, doubling the array capacity when
     * the array is full. The element must be non-null.
     */
    public void enqueue(T element) {
        Objects.requireNonNull(element, "element");
        if (size == elements.length) {
            grow();
        }
        elements[(head + size) % elements.length] = element;
        size++;
    }

    /**
     * Removes and returns the element at the head of the queue. The slot is
     * cleared so the queue does not retain a reference to the removed element.
     *
     * @throws NoSuchElementException if the queue is empty
     */
    @SuppressWarnings("unchecked")
    public T dequeue() {
        if (size == 0) {
            throw new NoSuchElementException("Queue is empty");
        }
        T element = (T) elements[head];
        elements[head] = null;
        head = (head + 1) % elements.length;
        size--;
        return element;
    }

    /**
     * Returns the element at the head of the queue without removing it.
     *
     * @throws NoSuchElementException if the queue is empty
     */
    @SuppressWarnings("unchecked")
    public T peek() {
        if (size == 0) {
            throw new NoSuchElementException("Queue is empty");
        }
        return (T) elements[head];
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        for (int i = 0; i < size; i++) {
            elements[(head + i) % elements.length] = null;
        }
        head = 0;
        size = 0;
    }

    /**
     * Reports whether an element equal to the given value appears in the queue,
     * comparing elements in FIFO order without modifying the queue. A null
     * argument always returns false.
     */
    public boolean contains(T element) {
        if (element == null) {
            return false;
        }
        for (int i = 0; i < size; i++) {
            if (Objects.equals(elements[(head + i) % elements.length], element)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Removes the first element equal to the given value, searching from head to
     * tail and shifting later elements forward to close the gap. Returns true
     * when an element was removed and false otherwise; a null argument returns
     * false.
     */
    public boolean remove(T element) {
        if (element == null) {
            return false;
        }
        int capacity = elements.length;
        for (int i = 0; i < size; i++) {
            int physical = (head + i) % capacity;
            if (Objects.equals(elements[physical], element)) {
                for (int j = i; j < size - 1; j++) {
                    elements[(head + j) % capacity] = elements[(head + j + 1) % capacity];
                }
                elements[(head + size - 1) % capacity] = null;
                size--;
                return true;
            }
        }
        return false;
    }

    /**
     * Returns a newly allocated list containing the elements in FIFO order.
     * Later changes to the queue do not affect the returned list.
     */
    @SuppressWarnings("unchecked")
    public List<T> snapshot() {
        List<T> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            result.add((T) elements[(head + i) % elements.length]);
        }
        return result;
    }

    private void grow() {
        Object[] grown = new Object[elements.length * 2];
        for (int i = 0; i < size; i++) {
            grown[i] = elements[(head + i) % elements.length];
        }
        elements = grown;
        head = 0;
    }
}
