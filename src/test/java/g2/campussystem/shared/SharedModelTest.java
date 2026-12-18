package g2.campussystem.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Tests the shared model to confirm it compiles and that its validation guards and fixture lookups behave correctly. */
class SharedModelTest {

    @Test
    void fixturesDescribeOneConsistentCampus() {
        Set<String> buildingIds = TestFixtures.buildings().stream()
                .map(Building::getId)
                .collect(Collectors.toSet());

        assertEquals(4, buildingIds.size());
        assertTrue(TestFixtures.resources().stream()
                .allMatch(resource -> buildingIds.contains(resource.getBuildingId())));
        assertTrue(TestFixtures.courses().stream().allMatch(course -> course.getCapacity() > 0));
        assertEquals(4, TestFixtures.timeSlots().size());
    }

    @Test
    void newResourceIsAvailable() {
        Resource resource = new Resource("R-999", "Lab Z", ResourceType.LAB, 10, "B-ENG");

        assertTrue(resource.isAvailable());
        assertEquals(0, resource.getBookingCount());

        resource.incrementBookingCount();
        assertEquals(1, resource.getBookingCount());
    }

    @Test
    void resourceRejectsInvalidCapacity() {
        assertThrows(IllegalArgumentException.class,
                () -> new Resource("R-999", "Lab Z", ResourceType.LAB, 0, "B-ENG"));
    }

    @Test
    void timeSlotRejectsBackwardsRange() {
        LocalDateTime start = LocalDateTime.of(2026, 9, 7, 10, 0);

        assertThrows(IllegalArgumentException.class,
                () -> new TimeSlot("TS-X", start, start.minusMinutes(30)));
    }

    @Test
    void unknownFixtureIdRaisesNotFoundException() {
        assertThrows(NotFoundException.class, () -> TestFixtures.resource("R-000"));
    }

    @Test
    void sharedExceptionsDescribeTheFailure() {
        assertTrue(new DuplicateIdException("R-101").getMessage().contains("R-101"));
        assertTrue(new NotFoundException("resource", "R-000").getMessage().contains("R-000"));
        assertTrue(new InvalidOperationException("double booked").getMessage().contains("double booked"));
    }
}
