/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package g2.campussystem.resources;

import g2.campussystem.shared.Resource;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 *
 * @author Zainab Almahdi 202302211 
 */
/**
 * Binary search operations over sorted resources.
 *
 * The input list must be sorted according to the comparator being used.
 * Each search takes O(log n) time, where n is the list size.
 * If sorting is required first, the total time is O(n log n).
 */
public final class BinarySearch {

    private BinarySearch() {
    }

    /**
     * Returns the first index whose resource compares equal to key.
     * If there is no match, returns -(insertionPoint) - 1.
     */
    public static int indexOf(
            List<Resource> sortedResources,
            Comparator<Resource> comparator,
            Resource key) {
        Objects.requireNonNull(sortedResources, "sortedResources");
        Objects.requireNonNull(comparator, "comparator");
        Objects.requireNonNull(key, "key");

        int low = 0;
        int high = sortedResources.size() - 1;
        int firstMatch = -1;

        while (low <= high) {
            int middle = low + (high - low) / 2;
            int comparison = comparator.compare(sortedResources.get(middle), key);

            if (comparison < 0) {
                low = middle + 1;
            } else if (comparison > 0) {
                high = middle - 1;
            } else {
                firstMatch = middle;
                high = middle - 1;
            }
        }

        if (firstMatch >= 0) {
            return firstMatch;
        }

        return -(low) - 1;
    }

    /**
     * Returns the first resource with capacity at least {@code minimumCapacity}.
     * The list must be sorted by capacity in ascending order.
     */
    public static Optional<Resource> firstCapacityAtLeast(
            List<Resource> sortedByCapacity, int minimumCapacity) {
        Objects.requireNonNull(sortedByCapacity, "sortedByCapacity");

        int low = 0;
        int high = sortedByCapacity.size();

        while (low < high) {
            int middle = low + (high - low) / 2;

            if (sortedByCapacity.get(middle).getCapacity() < minimumCapacity) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }

        if (low == sortedByCapacity.size()) {
            return Optional.empty();
        }

        return Optional.of(sortedByCapacity.get(low));
    }
}