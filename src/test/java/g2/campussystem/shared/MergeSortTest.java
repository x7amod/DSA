package g2.campussystem.shared;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class MergeSortTest {

    private static final Comparator<Integer> NATURAL = Comparator.naturalOrder();

    @Test
    void emptyArrayStaysEmpty() {
        Integer[] data = {};
        MergeSort.sort(data, NATURAL);
        assertEquals(0, data.length);
    }

    @Test
    void singleElementIsUnchanged() {
        Integer[] data = {7};
        MergeSort.sort(data, NATURAL);
        assertArrayEquals(new Integer[] {7}, data);
    }

    @Test
    void allEqualElementsKeepTheirIdentityOrder() {
        Item a = new Item(5, "a");
        Item b = new Item(5, "b");
        Item c = new Item(5, "c");
        Item[] data = {a, b, c};

        MergeSort.sort(data, Comparator.comparingInt(Item::key));

        assertSame(a, data[0]);
        assertSame(b, data[1]);
        assertSame(c, data[2]);
    }

    @Test
    void alreadySortedInputIsUnchanged() {
        Integer[] data = {1, 2, 3, 4, 5, 6, 7, 8};
        MergeSort.sort(data, NATURAL);
        assertArrayEquals(new Integer[] {1, 2, 3, 4, 5, 6, 7, 8}, data);
    }

    @Test
    void reverseSortedInputIsSorted() {
        Integer[] data = {9, 8, 7, 6, 5, 4, 3, 2, 1};
        MergeSort.sort(data, NATURAL);
        assertArrayEquals(new Integer[] {1, 2, 3, 4, 5, 6, 7, 8, 9}, data);
    }

    @Test
    void duplicatesAndNegativesAreSorted() {
        Integer[] data = {3, -1, 3, 0, -1, 2, 3};
        MergeSort.sort(data, NATURAL);
        assertArrayEquals(new Integer[] {-1, -1, 0, 2, 3, 3, 3}, data);
    }

    @Test
    void oddAndEvenLengthsAreSorted() {
        for (int length = 0; length <= 20; length++) {
            Integer[] data = new Integer[length];
            for (int i = 0; i < length; i++) {
                data[i] = (i * 7 + 3) % 11;
            }
            Integer[] expected = data.clone();
            Arrays.sort(expected); // Used only as a reference oracle; the implementation under test never calls this method.

            MergeSort.sort(data, NATURAL);

            assertArrayEquals(expected, data, "length " + length);
        }
    }

    @Test
    void matchesTheJdkOnRandomInput() {
        Random random = new Random(42);
        for (int round = 0; round < 50; round++) {
            Integer[] data = new Integer[random.nextInt(300)];
            for (int i = 0; i < data.length; i++) {
                data[i] = random.nextInt(50);
            }
            Integer[] expected = data.clone();
            Arrays.sort(expected);

            MergeSort.sort(data, NATURAL);

            assertArrayEquals(expected, data);
        }
    }

    @Test
    void isStable() {
        Random random = new Random(7);
        Item[] data = new Item[500];
        for (int i = 0; i < data.length; i++) {
            data[i] = new Item(random.nextInt(5), "#" + i); // Keys come from a small range to produce many duplicates.
        }

        MergeSort.sort(data, Comparator.comparingInt(Item::key));

        for (int i = 1; i < data.length; i++) {
            assertTrue(data[i - 1].key() <= data[i].key());
            if (data[i - 1].key() == data[i].key()) {
                int before = Integer.parseInt(data[i - 1].tag().substring(1));
                int after = Integer.parseInt(data[i].tag().substring(1));
                assertTrue(before < after, "equal keys must keep input order");
            }
        }
    }

    @Test
    void honoursACustomComparator() {
        Integer[] data = {3, 1, 2};
        MergeSort.sort(data, Collections.reverseOrder());
        assertArrayEquals(new Integer[] {3, 2, 1}, data);
    }

    @Test
    void handlesLargeInputWithoutDeepRecursion() {
        Integer[] data = new Integer[200_000];
        for (int i = 0; i < data.length; i++) {
            data[i] = data.length - i;
        }
        MergeSort.sort(data, NATURAL);
        for (int i = 1; i < data.length; i++) {
            assertTrue(data[i - 1] <= data[i]);
        }
    }

    @Test
    void sortedCopyReturnsNewListAndLeavesInputAlone() {
        List<Integer> input = new ArrayList<>(List.of(3, 1, 2));

        List<Integer> sorted = MergeSort.sortedCopy(input, NATURAL);

        assertEquals(List.of(1, 2, 3), sorted);
        assertEquals(List.of(3, 1, 2), input);
        assertNotSame(input, sorted);
    }

    @Test
    void sortedCopyHandlesEmptyAndImmutableInput() {
        assertTrue(MergeSort.sortedCopy(List.of(), NATURAL).isEmpty());
        assertEquals(List.of(1, 2), MergeSort.sortedCopy(List.of(2, 1), NATURAL));
    }

    @Test
    void rejectsNullArguments() {
        assertThrows(NullPointerException.class, () -> MergeSort.sort((Integer[]) null, NATURAL));
        assertThrows(NullPointerException.class, () -> MergeSort.sort(new Integer[0], null));
        assertThrows(NullPointerException.class, () -> MergeSort.sortedCopy(null, NATURAL));
        assertThrows(NullPointerException.class, () -> MergeSort.sortedCopy(List.of(1), null));
    }

    private record Item(int key, String tag) {
    }
}
