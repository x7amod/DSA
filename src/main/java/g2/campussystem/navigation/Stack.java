package g2.campussystem.navigation;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Implements a generic last-in, first-out (LIFO) stack backed by an array
 * that doubles in capacity whenever it becomes full. The stack begins with
 * room for 10 items and can continue growing as needed.
 *
 * Complexity: push is O(1) amortized and takes O(n) only when the array
 * grows; pop, peek, size, and isEmpty are O(1); clear and toList are O(n).
 * Space usage is O(n).
 *
 * @param <T> item type
 * @author Zahra Almosawi 202305120
 */
public final class Stack<T> {

    private static final int INITIAL_CAPACITY = 10;

    private Object[] items = new Object[INITIAL_CAPACITY];
    private int size;   // also serves as the index of the next free slot

    /** Pushes an item onto the top of the stack, doubling the array capacity first if it is full. */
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
        items[size] = null;   // clear the slot so the removed item can be garbage collected
        return item;
    }

    /**
     * Returns the top item without removing it from the stack.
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

    /** Removes all items from the stack. */
    public void clear() {
        for (int i = 0; i < size; i++) {
            items[i] = null;
        }
        size = 0;
    }

    /** Returns the items from bottom (oldest) to top (newest) as a new list. */
    @SuppressWarnings("unchecked")
    public List<T> toList() {
        List<T> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add((T) items[i]);
        }
        return list;
    }

    /** Returns the current array length, which is exposed for tests. */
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
