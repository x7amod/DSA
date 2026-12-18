package g2.campussystem.shared;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Implements a generic top-down merge sort for this project. Sorting is
 * performed explicitly here rather than through Arrays.sort,
 * Collections.sort, List.sort or streams, which keeps the
 * algorithm visible in the codebase.
 *
 * <p>Merge sort was chosen over quick sort because it is stable: elements that
 * compare equal retain their original relative order. This property keeps
 * resource listings predictable, for example two rooms with the same capacity
 * will not exchange places between sorts. Merge sort also avoids the O(n^2)
 * worst case associated with quick sort.
 *
 * <p><b>Complexity</b> (where n is the number of elements):
 * <ul>
 *   <li>Time: O(n log n) in the best, average and worst case.</li>
 *   <li>Space: O(n) for the scratch buffer.</li>
 *   <li>Recursion depth: ceil(log2 n), which keeps stack usage shallow even
 *       for large inputs.</li>
 *   <li>Comparisons: at most n * ceil(log2 n); an already sorted input needs
 *       only about n comparisons because each merge is skipped when the two
 *       halves are already in order.</li>
 * </ul>
 */
public final class MergeSort {

    private MergeSort() {
    }

    /**
     * Sorts data in place in ascending order according to the supplied
     * comparator. The sort is stable, so elements that compare equal
     * keep their relative order. Both arguments must be non-null.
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
     * Returns a new list containing the elements of input in sorted
     * order; input itself is never modified. The sort is stable and takes
     * O(n log n) time with O(n) extra space. Both arguments must be non-null.
     */
    public static <T> List<T> sortedCopy(List<T> input, Comparator<? super T> comparator) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(comparator, "comparator");

        @SuppressWarnings("unchecked")
        T[] array = (T[]) input.toArray();
        sort(array, comparator);
        return new ArrayList<>(Arrays.asList(array));
    }

    /**
     * Recursively sorts the subrange from low (inclusive) to
     * high (exclusive), using buffer as temporary storage during
     * merges.
     */
    private static <T> void sort(T[] data, T[] buffer, int low, int high,
            Comparator<? super T> comparator) {
        if (high - low < 2) {
            return;
        }

        int middle = low + (high - low) / 2;
        sort(data, buffer, low, middle, comparator);
        sort(data, buffer, middle, high, comparator);

        // Both halves are sorted, so the merge can be skipped when their
        // boundary elements are already in order.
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
            // Copy from the right half only when its element is strictly
            // smaller; equal elements come from the left first, which keeps
            // the sort stable.
            if (comparator.compare(buffer[right], buffer[left]) < 0) {
                data[out++] = buffer[right++];
            } else {
                data[out++] = buffer[left++];
            }
        }

        while (left < middle) {
            data[out++] = buffer[left++];
        }
        // Any right-hand elements still remaining are already in their final
        // positions because the data was copied in order.
    }
}
