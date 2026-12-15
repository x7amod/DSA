package g2.campussystem.bookings;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Generic FIFO queue stored in a circular array that doubles when full.
 *
 * <p>{@code enqueue}, {@code dequeue} and {@code peek} take O(1) amortised time;
 * {@code contains} and {@code remove} scan the queue in O(n) time. Space is
 * O(n).</p>
 *
 * @param <T> element type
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

    /** Adds an element at the tail, growing the array when it is full. */
    public void enqueue(T element) {
        Objects.requireNonNull(element, "element");
        if (size == elements.length) {
            grow();
        }
        elements[(head + size) % elements.length] = element;
        size++;
    }

    /**
     * Removes and returns the head element.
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
     * Returns the head element without removing it.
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

    /** Checks equality in FIFO order without changing the queue. */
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

    /** Removes the first equal element encountered from head to tail. */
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

    /** Returns a new list with the elements in FIFO order. */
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
