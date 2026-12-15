package g2.campussystem.shared;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Generic top-down merge sort written for this project (no {@code Arrays.sort},
 * {@code Collections.sort}, {@code List.sort} or streams are used for sorting).
 *
 * <p><b>Choice:</b> merge sort was chosen over quick sort because it is
 * <b>stable</b>: elements that compare equal keep their original relative order,
 * so resource listings stay predictable (e.g. two rooms with the same capacity
 * are never shuffled).
 *
 * <p><b>Complexity</b> (n = number of elements):
 * <ul>
 *   <li>Time: O(n log n) in the best, average <em>and worst</em> case. Unlike
 *       quick sort there is no O(n^2) worst case.</li>
 *   <li>Space: O(n) for the scratch buffer.</li>
 *   <li>Recursion depth: ceil(log2 n), so deep inputs cannot overflow the stack.</li>
 *   <li>Comparisons: at most n * ceil(log2 n); an already sorted input needs only
 *       about n comparisons because each merge is skipped when the two halves are
 *       already in order.</li>
 * </ul>
 */
public final class MergeSort {

    private MergeSort() {
    }

    /**
     * Sorts {@code data} in place, in ascending order according to
     * {@code comparator}. The sort is stable.
     */
    public static <T> void sort(T[] data, Comparator<? super T> comparator) {
        Objects.requireNonNull(data, "data");
        Objects.requireNonNull(comparator, "comparator");
        if (data.length < 2) {
            return;
        }
        T[] buffer = data.clone();
        sort(data, buffer, 0, data.length, comparator);
    }

    /**
     * Returns a new sorted list; {@code input} is never modified. The sort is
     * stable. O(n log n) time, O(n) extra space.
     */
    public static <T> List<T> sortedCopy(List<T> input, Comparator<? super T> comparator) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(comparator, "comparator");

        @SuppressWarnings("unchecked")
        T[] array = (T[]) input.toArray();
        sort(array, comparator);
        return new ArrayList<>(Arrays.asList(array));
    }

    /** Sorts data[low, high) using buffer as scratch space. */
    private static <T> void sort(T[] data, T[] buffer, int low, int high,
            Comparator<? super T> comparator) {
        if (high - low < 2) {
            return;
        }

        int middle = low + (high - low) / 2;
        sort(data, buffer, low, middle, comparator);
        sort(data, buffer, middle, high, comparator);

        // Both halves are sorted; skip the merge if they are already in order.
        if (comparator.compare(data[middle - 1], data[middle]) <= 0) {
            return;
        }
        merge(data, buffer, low, middle, high, comparator);
    }

    private static <T> void merge(T[] data, T[] buffer, int low, int middle, int high,
            Comparator<? super T> comparator) {
        System.arraycopy(data, low, buffer, low, high - low);

        int left = low;
        int right = middle;
        int out = low;

        while (left < middle && right < high) {
            // Take from the right only when strictly smaller: this keeps equal
            // elements in their original order (stability).
            if (comparator.compare(buffer[right], buffer[left]) < 0) {
                data[out++] = buffer[right++];
            } else {
                data[out++] = buffer[left++];
            }
        }

        while (left < middle) {
            data[out++] = buffer[left++];
        }
        // Any remaining right-hand elements are already in their final place.
    }
}
