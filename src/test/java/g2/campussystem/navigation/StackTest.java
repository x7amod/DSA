package g2.campussystem.navigation;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

/**
 * Tests the behavior of Stack, including last-in-first-out removal, capacity
 * growth, clearing and validation of null input.
 *
 * @author Zahra Almosawi 202305120
 */
class StackTest {

    @Test
    void newStackIsEmpty() {
        Stack<String> stack = new Stack<>();

        assertTrue(stack.isEmpty());
        assertEquals(0, stack.size());
        assertEquals(10, stack.capacity());
        assertTrue(stack.toList().isEmpty());
    }

    @Test
    void popReturnsItemsLastInFirstOut() {
        Stack<String> stack = new Stack<>();
        stack.push("A");
        stack.push("B");
        stack.push("C");

        assertEquals("C", stack.pop());
        assertEquals("B", stack.pop());
        assertEquals("A", stack.pop());
        assertTrue(stack.isEmpty());
    }

    @Test
    void peekShowsTheTopWithoutRemovingIt() {
        Stack<Integer> stack = new Stack<>();
        stack.push(1);
        stack.push(2);

        assertEquals(2, stack.peek());
        assertEquals(2, stack.peek());
        assertEquals(2, stack.size());
    }

    @Test
    void sizeAndIsEmptyFollowPushAndPop() {
        Stack<String> stack = new Stack<>();
        stack.push("A");
        stack.push("B");
        assertEquals(2, stack.size());
        assertFalse(stack.isEmpty());

        stack.pop();
        assertEquals(1, stack.size());
    }

    @Test
    void popAndPeekOnAnEmptyStackThrow() {
        Stack<String> stack = new Stack<>();

        assertThrows(NoSuchElementException.class, stack::pop);
        assertThrows(NoSuchElementException.class, stack::peek);
    }

    @Test
    void emptyingTheStackThenPoppingThrows() {
        Stack<String> stack = new Stack<>();
        stack.push("A");
        stack.pop();

        assertThrows(NoSuchElementException.class, stack::pop);
    }

    @Test
    void growsPastTheInitialCapacityAndKeepsLifoOrder() {
        Stack<Integer> stack = new Stack<>();
        for (int i = 1; i <= 25; i++) {
            stack.push(i);
        }

        assertEquals(25, stack.size());
        assertEquals(40, stack.capacity());   // The capacity doubles from 10 to 20 and then to 40.
        for (int i = 25; i >= 1; i--) {
            assertEquals(i, stack.pop());
        }
        assertTrue(stack.isEmpty());
    }

    @Test
    void growsExactlyWhenTheEleventhItemIsPushed() {
        Stack<Integer> stack = new Stack<>();
        for (int i = 0; i < 10; i++) {
            stack.push(i);
        }
        assertEquals(10, stack.capacity());

        stack.push(10);
        assertEquals(20, stack.capacity());
        assertEquals(10, stack.peek());
    }

    @Test
    void clearEmptiesTheStackAndItCanBeReused() {
        Stack<String> stack = new Stack<>();
        stack.push("A");
        stack.push("B");

        stack.clear();
        assertTrue(stack.isEmpty());
        assertThrows(NoSuchElementException.class, stack::peek);

        stack.push("C");
        assertEquals("C", stack.peek());
        assertEquals(1, stack.size());
    }

    @Test
    void toListIsOldestFirstAndIsACopy() {
        Stack<String> stack = new Stack<>();
        stack.push("A");
        stack.push("B");
        stack.push("C");

        List<String> list = stack.toList();
        assertEquals(List.of("A", "B", "C"), list);

        list.clear();
        assertEquals(3, stack.size());
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class, () -> new Stack<String>().push(null));
    }
}
