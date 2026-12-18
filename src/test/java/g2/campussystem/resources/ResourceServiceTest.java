/*
 * Tests for ResourceService covering index maintenance, exception contracts for duplicate or
 * missing identifiers, defensive copies, repository delegation and fixture integration.
 */
package g2.campussystem.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import g2.campussystem.shared.DuplicateIdException;
import g2.campussystem.shared.NotFoundException;
import g2.campussystem.shared.Resource;
import g2.campussystem.shared.ResourceType;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import g2.campussystem.shared.TestFixtures;

/**
 * Verifies that ResourceService keeps its lookup indexes consistent as resources are added,
 * updated and removed, and that failures surface through the expected exception types.
 *
 * @author Zainab Almahdi 202302211
 */

class ResourceServiceTest {

    @Test
    void addSearchUpdateAndRemoveKeepIndexesConsistent() {
        ResourceService service = new ResourceService();
        Resource lab = resource("R-1", "Lab Alpha", ResourceType.LAB, 30);
        Resource classroom = resource("R-2", "Lecture Room", ResourceType.CLASSROOM, 50);
        Resource studyRoom = resource("R-3", "Study Room", ResourceType.STUDY_ROOM, 20);

        service.addResource(lab);
        service.addResource(classroom);
        service.addResource(studyRoom);

        assertEquals(List.of("R-1"), ids(service.searchByName("lab a")));
        assertEquals(List.of("R-1", "R-2"), ids(service.searchByCapacityAtLeast(30)));
        assertEquals(List.of("R-1"), ids(service.resourcesByCategory("LAB")));
        assertEquals(
                List.of("CLASSROOM", "LAB", "STUDY_ROOM"),
                service.categoriesSorted());

        service.setAvailability("R-1", false);
        service.incrementPopularity("R-1");
        Resource updatedLab =
                resource("R-1", "Studio Alpha", ResourceType.STUDY_ROOM, 70);
        service.updateResource(updatedLab);

        Resource updated = service.getById("R-1").orElseThrow();
        assertEquals("Studio Alpha", updated.getName());
        assertEquals(70, updated.getCapacity());
        assertFalse(updated.isAvailable());
        assertEquals(1, updated.getBookingCount());

        assertTrue(service.searchByName("lab").isEmpty());
        assertEquals(List.of("R-1"), ids(service.searchByCapacityAtLeast(60)));
        assertTrue(service.resourcesByCategory("LAB").isEmpty());
        assertEquals(
                List.of("R-3", "R-1"),
                ids(service.resourcesByCategory("STUDY_ROOM")));
        assertEquals(
                List.of("CLASSROOM", "STUDY_ROOM"),
                service.categoriesSorted());

        service.removeResource("R-2");

        assertTrue(service.getById("R-2").isEmpty());
        assertFalse(service.contains("R-2"));
        assertTrue(service.resourcesByCategory("CLASSROOM").isEmpty());
        assertEquals(List.of("STUDY_ROOM"), service.categoriesSorted());
        assertEquals(List.of("R-3", "R-1"), ids(service.searchByCapacityAtLeast(0)));
    }

    @Test
    void duplicateAndMissingIdsUseRequiredExceptions() {
        ResourceService service = new ResourceService();
        service.addResource(resource("R-1", "Lab", ResourceType.LAB, 30));

        assertThrows(
                DuplicateIdException.class,
                () -> service.addResource(
                        resource("R-1", "Another Lab", ResourceType.LAB, 40)));
        assertThrows(
                NotFoundException.class,
                () -> service.updateResource(
                        resource("R-99", "Missing", ResourceType.LAB, 10)));
        assertThrows(NotFoundException.class, () -> service.removeResource("R-99"));

        assertEquals(1, service.getAll().size());
        assertTrue(service.contains("R-1"));
    }

    @Test
    void getAllReturnsDeepDefensiveCopies() {
        ResourceService service = new ResourceService();
        service.addResource(resource("R-1", "Lab", ResourceType.LAB, 30));

        List<Resource> copy = service.getAll();
        copy.clear();

        Resource copiedResource = service.getById("R-1").orElseThrow();
        copiedResource.setAvailable(false);
        copiedResource.incrementBookingCount();

        Resource stillStored = service.getById("R-1").orElseThrow();
        assertEquals(1, service.getAll().size());
        assertTrue(stillStored.isAvailable());
        assertEquals(0, stillStored.getBookingCount());
    }

    @Test
    void categoryLookupValidatesKnownTypesAndEmptySearchesWork() {
        ResourceService service = new ResourceService();

        assertTrue(service.searchByName("lab").isEmpty());
        assertTrue(service.searchByCapacityAtLeast(10).isEmpty());
        assertTrue(service.resourcesByCategory("LAB").isEmpty());
        assertThrows(
                IllegalArgumentException.class,
                () -> service.resourcesByCategory("UNKNOWN"));
    }
    
    @Test
    void bookingHooksThrowWhenResourceIsMissing() {
        ResourceService service = new ResourceService();

        assertThrows(
                NotFoundException.class,
                () -> service.setAvailability("R-404", false));
        assertThrows(
                NotFoundException.class,
                () -> service.incrementPopularity("R-404"));
    }

    @Test
    void repositoryMethodsDelegateToService() {
        ResourceService service = new ResourceService();
        ResourceRepository repository = service;

        repository.add(resource("R-1", "Lab", ResourceType.LAB, 30));

        assertTrue(repository.contains("R-1"));
        assertEquals("Lab", repository.findById("R-1").orElseThrow().getName());
        assertEquals(1, repository.findAll().size());

        repository.update(resource("R-1", "Updated Lab", ResourceType.LAB, 40));

        assertEquals(40, repository.findById("R-1").orElseThrow().getCapacity());

        repository.remove("R-1");

        assertFalse(repository.contains("R-1"));
        assertTrue(repository.findById("R-1").isEmpty());
        assertTrue(repository.findAll().isEmpty());

        assertFalse(repository.contains("R-404"));
        assertThrows(
                NotFoundException.class,
                () -> repository.update(
                        resource("R-404", "Missing", ResourceType.LAB, 10)));
        assertThrows(NotFoundException.class, () -> repository.remove("R-404"));
    }
    
    @Test
    void indexesSharedTestFixtures() {
        ResourceService service = new ResourceService();

        for (Resource resource : TestFixtures.resources()) {
            service.addResource(resource);
        }

        assertEquals(4, service.getAll().size());
        assertEquals(2, service.resourcesByCategory("LAB").size());
        assertEquals(
                List.of("CLASSROOM", "LAB", "STUDY_ROOM"),
                service.categoriesSorted());
        assertEquals(2, service.searchByName("lab").size());
    }

    private static Resource resource(
            String id, String name, ResourceType type, int capacity) {
        return new Resource(id, name, type, capacity, "B-ENG");
    }

    private static List<String> ids(List<Resource> resources) {
        List<String> result = new ArrayList<>();
        for (Resource resource : resources) {
            result.add(resource.getId());
        }
        return result;
    }
}
