package g2.campussystem.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import g2.campussystem.shared.Resource;
import g2.campussystem.shared.ResourceType;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ResourceComparatorsTest {

    private static Resource room(String id, int capacity) {
        return new Resource(id, "Room " + id, ResourceType.CLASSROOM, capacity, "B-1");
    }

    private static Resource room(String id, int capacity, boolean available, int bookings) {
        Resource resource = room(id, capacity);
        resource.setAvailable(available);
        resource.setBookingCount(bookings);
        return resource;
    }

    private static List<String> ids(List<Resource> resources) {
        List<String> ids = new ArrayList<>();
        for (Resource resource : resources) {
            ids.add(resource.getId());
        }
        return ids;
    }

    @Test
    void capacityAscendingOrdersSmallestFirst() {
        List<Resource> sorted = ResourceComparators.sortResources(
                List.of(room("A", 40), room("B", 10), room("C", 25)),
                ResourceComparators.byCapacityAsc());
        assertEquals(List.of("B", "C", "A"), ids(sorted));
    }

    @Test
    void equalCapacitiesKeepInputOrder() {
        List<Resource> sorted = ResourceComparators.sortResources(
                List.of(room("A", 20), room("B", 10), room("C", 20), room("D", 10)),
                ResourceComparators.byCapacityAsc());
        assertEquals(List.of("B", "D", "A", "C"), ids(sorted));
    }

    @Test
    void availabilityPutsAvailableFirstAndKeepsTiesStable() {
        List<Resource> sorted = ResourceComparators.sortResources(
                List.of(room("A", 10, false, 0), room("B", 10, true, 0),
                        room("C", 10, false, 0), room("D", 10, true, 0)),
                ResourceComparators.byAvailability());
        assertEquals(List.of("B", "D", "A", "C"), ids(sorted));
    }

    @Test
    void popularityPutsMostBookedFirst() {
        List<Resource> sorted = ResourceComparators.sortResources(
                List.of(room("A", 10, true, 2), room("B", 10, true, 9),
                        room("C", 10, true, 2), room("D", 10, true, 5)),
                ResourceComparators.byPopularityDesc());
        assertEquals(List.of("B", "D", "A", "C"), ids(sorted));
    }

    @Test
    void forKeyMapsEveryKeyToItsComparator() {
        Resource small = room("S", 5, false, 1);
        Resource big = room("B", 50, true, 9);

        assertTrue(ResourceComparators.forKey(SortKey.CAPACITY).compare(small, big) < 0);
        assertTrue(ResourceComparators.forKey(SortKey.AVAILABILITY).compare(big, small) < 0);
        assertTrue(ResourceComparators.forKey(SortKey.POPULARITY).compare(big, small) < 0);
        assertThrows(NullPointerException.class, () -> ResourceComparators.forKey(null));
    }

    @Test
    void sortResourcesReturnsNewListAndLeavesInputUntouched() {
        List<Resource> input = new ArrayList<>(List.of(room("A", 30), room("B", 10)));

        List<Resource> sorted = ResourceComparators.sortResources(
                input, ResourceComparators.byCapacityAsc());

        assertNotSame(input, sorted);
        assertEquals(List.of("A", "B"), ids(input));
        assertEquals(List.of("B", "A"), ids(sorted));
    }

    @Test
    void emptyAndSingleElementListsAreHandled() {
        assertTrue(ResourceComparators.sortResources(
                List.of(), ResourceComparators.byCapacityAsc()).isEmpty());

        List<Resource> single = ResourceComparators.sortResources(
                List.of(room("A", 5)), ResourceComparators.byPopularityDesc());
        assertEquals(List.of("A"), ids(single));
    }

    @Test
    void extremeCapacitiesDoNotOverflowTheComparison() {
        List<Resource> sorted = ResourceComparators.sortResources(
                List.of(room("A", Integer.MAX_VALUE), room("B", 1)),
                ResourceComparators.byCapacityAsc());
        assertEquals(List.of("B", "A"), ids(sorted));
    }

    @Test
    void rejectsNullArguments() {
        assertThrows(NullPointerException.class, () -> ResourceComparators.sortResources(
                null, ResourceComparators.byCapacityAsc()));
        assertThrows(NullPointerException.class, () -> ResourceComparators.sortResources(
                List.of(), null));
    }
}
