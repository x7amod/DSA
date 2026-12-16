package g2.campussystem.navigation;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Generic LIFO stack stored in an array that doubles when full.
 * Starts with room for 10 items and never runs out of space.
 *
 * Complexity: push O(1) amortized (O(n) only when the array grows),
 * pop, peek, size, isEmpty O(1), clear and toList O(n). Space O(n).
 *
 * @param <T> item type
 * @author Zahra Almosawi 202305120
 */
public final class Stack<T> {

    private static final int INITIAL_CAPACITY = 10;

    private Object[] items = new Object[INITIAL_CAPACITY];
    private int size;   // also the index of the next free slot

    /** Adds an item on top, doubling the array first if it is full. */
    public void push(T item) {
        Objects.requireNonNull(item, "item");
        if (size == items.length) {
            grow();
        }
        items[size] = item;
        size++;
    }

    /**
     * Removes and returns the top item.
     *
     * @throws NoSuchElementException if the stack is empty
     */
    @SuppressWarnings("unchecked")
    public T pop() {
        requireNotEmpty();
        size--;
        T item = (T) items[size];
        items[size] = null;   // let the old item be garbage collected
        return item;
    }

    /**
     * Returns the top item without removing it.
     *
     * @throws NoSuchElementException if the stack is empty
     */
    @SuppressWarnings("unchecked")
    public T peek() {
        requireNotEmpty();
        return (T) items[size - 1];
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    /** Removes every item. */
    public void clear() {
        for (int i = 0; i < size; i++) {
            items[i] = null;
        }
        size = 0;
    }

    /** The items from bottom (oldest) to top (newest), as a new list. */
    @SuppressWarnings("unchecked")
    public List<T> toList() {
        List<T> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add((T) items[i]);
        }
        return list;
    }

    /** Current array length, for tests. */
    int capacity() {
        return items.length;
    }

    private void grow() {
        Object[] bigger = new Object[items.length * 2];
        for (int i = 0; i < size; i++) {
            bigger[i] = items[i];
        }
        items = bigger;
    }

    private void requireNotEmpty() {
        if (size == 0) {
            throw new NoSuchElementException("Stack is empty");
        }
    }
}
