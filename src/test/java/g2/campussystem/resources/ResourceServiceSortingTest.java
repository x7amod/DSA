package g2.campussystem.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import g2.campussystem.shared.Resource;
import g2.campussystem.shared.ResourceType;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Integration tests verifying that sorting is wired through ResourceService and preserves service state. */
class ResourceServiceSortingTest {

    private ResourceService service;

    @BeforeEach
    void setUp() {
        service = new ResourceService();
        service.addResource(new Resource("R-1", "Lab A", ResourceType.LAB, 30, "B-ENG"));
        service.addResource(new Resource("R-2", "Hall", ResourceType.CLASSROOM, 120, "B-SCI"));
        service.addResource(new Resource("R-3", "Nook", ResourceType.STUDY_ROOM, 4, "B-LIB"));
        service.addResource(new Resource("R-4", "Lab B", ResourceType.LAB, 30, "B-ENG"));
    }

    private static List<String> ids(List<Resource> resources) {
        List<String> ids = new ArrayList<>();
        for (Resource resource : resources) {
            ids.add(resource.getId());
        }
        return ids;
    }

    @Test
    void capacityKeyListsSmallestFirst() {
        List<Resource> sorted = service.getResourcesSortedBy(SortKey.CAPACITY);

        assertEquals(4, sorted.size());
        assertEquals("R-3", sorted.get(0).getId());
        assertEquals("R-2", sorted.get(3).getId());
        // The two 30-seat labs share the same capacity and therefore appear next to each other in the middle.
        assertEquals(30, sorted.get(1).getCapacity());
        assertEquals(30, sorted.get(2).getCapacity());
    }

    @Test
    void availabilityKeyListsAvailableResourcesFirst() {
        service.setAvailability("R-1", false);
        service.setAvailability("R-3", false);

        List<Resource> sorted = service.getResourcesSortedBy(SortKey.AVAILABILITY);

        assertTrue(sorted.get(0).isAvailable());
        assertTrue(sorted.get(1).isAvailable());
        assertTrue(!sorted.get(2).isAvailable());
        assertTrue(!sorted.get(3).isAvailable());
    }

    @Test
    void popularityKeyListsMostBookedFirst() {
        service.incrementPopularity("R-3");
        service.incrementPopularity("R-3");
        service.incrementPopularity("R-3");
        service.incrementPopularity("R-2");

        List<Resource> sorted = service.getResourcesSortedBy(SortKey.POPULARITY);

        assertEquals("R-3", sorted.get(0).getId());
        assertEquals(3, sorted.get(0).getBookingCount());
        assertEquals("R-2", sorted.get(1).getId());
        assertEquals(0, sorted.get(3).getBookingCount());
    }

    @Test
    void resultIsANewListAndServiceStateIsUntouched() {
        List<String> before = ids(service.getAll());

        List<Resource> first = service.getResourcesSortedBy(SortKey.CAPACITY);
        first.clear();
        first.add(new Resource("X", "X", ResourceType.LAB, 1, "B"));

        List<Resource> second = service.getResourcesSortedBy(SortKey.CAPACITY);

        assertNotSame(first, second);
        assertEquals(4, second.size());
        assertEquals(before.size(), service.getAll().size());
        assertTrue(service.getById("X").isEmpty());
    }

    @Test
    void returnedResourcesAreCopiesSoMutatingThemDoesNotChangeTheService() {
        Resource copy = service.getResourcesSortedBy(SortKey.CAPACITY).get(0);
        copy.setAvailable(false);
        copy.setBookingCount(99);

        Resource stored = service.getById(copy.getId()).orElseThrow();
        assertTrue(stored.isAvailable());
        assertEquals(0, stored.getBookingCount());
    }

    @Test
    void emptyServiceGivesEmptyListForEveryKey() {
        ResourceService empty = new ResourceService();
        for (SortKey key : SortKey.values()) {
            assertTrue(empty.getResourcesSortedBy(key).isEmpty());
        }
    }

    @Test
    void singleResourceIsReturnedForEveryKey() {
        ResourceService one = new ResourceService();
        one.addResource(new Resource("R-9", "Solo", ResourceType.LAB, 10, "B-1"));
        for (SortKey key : SortKey.values()) {
            assertEquals(List.of("R-9"), ids(one.getResourcesSortedBy(key)));
        }
    }

    @Test
    void nullKeyIsRejected() {
        assertThrows(NullPointerException.class, () -> service.getResourcesSortedBy(null));
    }

    @Test
    void capacitySearchStillWorksAfterSwitchingToTheSharedSort() {
        List<Resource> atLeast30 = service.searchByCapacityAtLeast(30);

        assertEquals(3, atLeast30.size());
        for (Resource resource : atLeast30) {
            assertTrue(resource.getCapacity() >= 30);
        }
        assertTrue(service.searchByCapacityAtLeast(500).isEmpty());
    }
}
