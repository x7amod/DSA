/*
 * Tests for the linear and binary search utilities used to locate resources by predicate,
 * name or capacity order.
 */
package g2.campussystem.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import g2.campussystem.shared.Resource;
import g2.campussystem.shared.ResourceType;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Exercises linear and binary search over resource lists, focusing on boundary positions,
 * duplicate keys, insertion points and empty inputs.
 *
 * @author Zainab Almahdi 202302211
 */

class ResourceSearchTest {

    @Test
    void linearIndexOfHandlesEmptyMissingAndMultipleMatches() {
        Resource labA = resource("R-1", "Lab", 20, ResourceType.LAB);
        Resource room = resource("R-2", "Room", 30, ResourceType.CLASSROOM);
        Resource labB = resource("R-3", "Lab", 40, ResourceType.LAB);
        List<Resource> resources = List.of(labA, room, labB);

        assertEquals(-1, LinearSearch.indexOf(List.of(), r -> true));
        assertEquals(-1, LinearSearch.indexOf(resources, r -> r.getCapacity() > 100));
        assertEquals(0, LinearSearch.indexOf(resources, r -> r.getType() == ResourceType.LAB));
        assertEquals(2, LinearSearch.indexOf(resources, r -> r.getCapacity() == 40));
    }

    @Test
    void linearFindAllReturnsEveryMatchInOrder() {
        Resource labA = resource("R-1", "Lab A", 20, ResourceType.LAB);
        Resource room = resource("R-2", "Room", 30, ResourceType.CLASSROOM);
        Resource labB = resource("R-3", "Lab B", 40, ResourceType.LAB);
        List<Resource> resources = List.of(labA, room, labB);

        assertEquals(
                List.of(labA, labB),
                LinearSearch.findAll(resources, r -> r.getType() == ResourceType.LAB));
        assertTrue(LinearSearch.findAll(resources, r -> r.getCapacity() > 100).isEmpty());
    }

    @Test
    void findFirstByNameReturnsFirstExactMatchOrEmpty() {
        Resource first = resource("R-1", "Lab", 20, ResourceType.LAB);
        Resource second = resource("R-2", "Lab", 30, ResourceType.LAB);
        List<Resource> resources = List.of(first, second);

        assertSame(first, LinearSearch.findFirstByName(resources, "Lab").orElseThrow());
        assertEquals(Optional.empty(), LinearSearch.findFirstByName(resources, "Missing"));
    }

    @Test
    void binaryIndexOfHandlesEmptySingleAndBoundaryElements() {
        Comparator<Resource> byCapacity = Comparator.comparingInt(Resource::getCapacity);
        Resource only = resource("R-1", "Only", 30, ResourceType.LAB);

        assertEquals(-1, BinarySearch.indexOf(List.of(), byCapacity, only));
        assertEquals(0, BinarySearch.indexOf(List.of(only), byCapacity, only));

        Resource smaller = resource("R-0", "Smaller", 10, ResourceType.LAB);
        Resource larger = resource("R-2", "Larger", 50, ResourceType.LAB);
        assertEquals(-1, BinarySearch.indexOf(List.of(only), byCapacity, smaller));
        assertEquals(-2, BinarySearch.indexOf(List.of(only), byCapacity, larger));
    }

    @Test
    void binaryIndexOfReturnsFirstDuplicateAndCorrectInsertionPoints() {
        Comparator<Resource> byCapacity = Comparator.comparingInt(Resource::getCapacity);
        Resource first = resource("R-1", "First", 20, ResourceType.LAB);
        Resource duplicateA = resource("R-2", "Duplicate A", 40, ResourceType.LAB);
        Resource duplicateB = resource("R-3", "Duplicate B", 40, ResourceType.LAB);
        Resource last = resource("R-4", "Last", 60, ResourceType.LAB);
        List<Resource> sorted = List.of(first, duplicateA, duplicateB, last);

        Resource key40 = resource("KEY-40", "Key", 40, ResourceType.LAB);
        Resource key10 = resource("KEY-10", "Key", 10, ResourceType.LAB);
        Resource key30 = resource("KEY-30", "Key", 30, ResourceType.LAB);
        Resource key80 = resource("KEY-80", "Key", 80, ResourceType.LAB);

        assertEquals(0, BinarySearch.indexOf(sorted, byCapacity, first));
        assertEquals(1, BinarySearch.indexOf(sorted, byCapacity, key40));
        assertEquals(3, BinarySearch.indexOf(sorted, byCapacity, last));
        assertEquals(-1, BinarySearch.indexOf(sorted, byCapacity, key10));
        assertEquals(-2, BinarySearch.indexOf(sorted, byCapacity, key30));
        assertEquals(-5, BinarySearch.indexOf(sorted, byCapacity, key80));
    }

    @Test
    void firstCapacityAtLeastReturnsFirstSuitableResourceOrEmpty() {
        Resource first = resource("R-1", "First", 20, ResourceType.LAB);
        Resource duplicateA = resource("R-2", "Duplicate A", 40, ResourceType.LAB);
        Resource duplicateB = resource("R-3", "Duplicate B", 40, ResourceType.LAB);
        Resource last = resource("R-4", "Last", 60, ResourceType.LAB);
        List<Resource> sorted = List.of(first, duplicateA, duplicateB, last);

        assertSame(first, BinarySearch.firstCapacityAtLeast(sorted, 10).orElseThrow());
        assertSame(duplicateA, BinarySearch.firstCapacityAtLeast(sorted, 40).orElseThrow());
        assertSame(last, BinarySearch.firstCapacityAtLeast(sorted, 60).orElseThrow());
        assertEquals(Optional.empty(), BinarySearch.firstCapacityAtLeast(sorted, 61));
        assertEquals(Optional.empty(), BinarySearch.firstCapacityAtLeast(List.of(), 10));
    }

    private static Resource resource(
            String id, String name, int capacity, ResourceType type) {
        return new Resource(id, name, type, capacity, "B-ENG");
    }
}
