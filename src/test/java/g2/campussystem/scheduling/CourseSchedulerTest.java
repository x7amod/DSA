package g2.campussystem.scheduling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import g2.campussystem.resources.ResourceService;
import g2.campussystem.shared.DuplicateIdException;
import g2.campussystem.shared.InvalidOperationException;
import g2.campussystem.shared.NotFoundException;
import g2.campussystem.shared.Resource;
import g2.campussystem.shared.ResourceType;
import g2.campussystem.shared.TestFixtures;
import g2.campussystem.shared.TimeSlot;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CourseSchedulerTest {

    private CourseScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new CourseScheduler();
        for (Course course : TestFixtures.courses()) {
            scheduler.addCourse(course);
        }
        for (TimeSlot slot : TestFixtures.timeSlots()) {
            scheduler.addSlot(slot);
        }
        scheduler.addStudent(new Student("S1", "Sara"));
        scheduler.addStudent(new Student("S2", "Omar"));
    }

    private static List<String> courseIds(List<Course> courses) {
        List<String> ids = new ArrayList<>();
        for (Course course : courses) {
            ids.add(course.getId());
        }
        return ids;
    }

    // Course storage

    @Test
    void coursesAreStoredLookedUpAndListedById() {
        assertEquals("Algorithms", scheduler.getCourse("CS102").getName());
        assertEquals(List.of("CS101", "CS102", "MATH201"), courseIds(scheduler.listCourses()));
    }

    @Test
    void duplicateAndUnknownCoursesAreExplicitErrors() {
        assertThrows(DuplicateIdException.class,
                () -> scheduler.addCourse(TestFixtures.course("CS101")));
        assertThrows(NotFoundException.class, () -> scheduler.getCourse("NOPE"));
        assertThrows(DuplicateIdException.class, () -> scheduler.addStudent(new Student("S1", "X")));
        assertThrows(DuplicateIdException.class,
                () -> scheduler.addSlot(TestFixtures.timeSlot("TS-1")));
    }

    @Test
    void listCoursesReturnsACopy() {
        List<Course> listed = scheduler.listCourses();
        listed.clear();
        assertEquals(3, scheduler.listCourses().size());
    }

    // Enrollment

    @Test
    void enrollAddsTheStudent() {
        scheduler.enroll("S1", "CS101");
        scheduler.enroll("S2", "CS101");

        assertEquals(List.of("S1", "S2"), scheduler.enrolledStudents("CS101"));
        assertEquals(2, scheduler.enrollments().size());
    }

    @Test
    void duplicateEnrollmentIsRejectedAndStateIsUnchanged() {
        scheduler.enroll("S1", "CS101");

        assertFalse(scheduler.canEnroll("S1", "CS101"));
        InvalidOperationException error = assertThrows(InvalidOperationException.class,
                () -> scheduler.enroll("S1", "CS101"));
        assertTrue(error.getMessage().contains("already enrolled"));
        assertEquals(List.of("S1"), scheduler.enrolledStudents("CS101"));
    }

    @Test
    void capacityLimitIsEnforced() {
        scheduler.addCourse(new Course("TINY", "Tiny seminar", 1));
        scheduler.enroll("S1", "TINY");

        assertFalse(scheduler.canEnroll("S2", "TINY"));
        InvalidOperationException error = assertThrows(InvalidOperationException.class,
                () -> scheduler.enroll("S2", "TINY"));
        assertTrue(error.getMessage().contains("full"));
        assertEquals(List.of("S1"), scheduler.enrolledStudents("TINY"));
    }

    @Test
    void canEnrollNeverMutatesState() {
        scheduler.enroll("S1", "CS101");
        List<Enrollment> before = scheduler.enrollments();

        assertTrue(scheduler.canEnroll("S2", "CS101"));
        assertFalse(scheduler.canEnroll("S1", "CS101"));
        assertTrue(scheduler.canEnroll("S2", "CS101")); // Repeated calls to canEnroll must remain side-effect free.

        assertEquals(before, scheduler.enrollments());
        assertEquals(List.of("S1"), scheduler.enrolledStudents("CS101"));
    }

    @Test
    void unknownStudentOrCourseIsAnExplicitError() {
        assertThrows(NotFoundException.class, () -> scheduler.canEnroll("GHOST", "CS101"));
        assertThrows(NotFoundException.class, () -> scheduler.canEnroll("S1", "NOPE"));
        assertThrows(NotFoundException.class, () -> scheduler.enroll("GHOST", "CS101"));
        assertThrows(NotFoundException.class, () -> scheduler.enroll("S1", "NOPE"));
        assertThrows(NotFoundException.class, () -> scheduler.enrolledStudents("NOPE"));
    }

    // Scheduling

    @Test
    void conflictingAssignmentIsRejectedAndThePreviousTimetableIsPreserved() {
        scheduler.assignSlot("CS101", "TS-1");
        Map<TimeSlot, List<Course>> before = scheduler.timetable();

        InvalidOperationException error = assertThrows(InvalidOperationException.class,
                () -> scheduler.assignSlot("CS102", "TS-2")); // TS-2 overlaps TS-1, so the assignment must be rejected.
        assertTrue(error.getMessage().contains("TIME_OVERLAP"));

        assertEquals(before, scheduler.timetable());
        assertEquals(1, scheduler.timetable().size());
        assertTrue(scheduler.conflicts().isEmpty());
    }

    @Test
    void nonConflictingAssignmentIsAcceptedAndVisibleInTheTimetable() {
        scheduler.assignSlot("CS101", "TS-1");
        scheduler.scheduleCourse("CS102", "TS-3");

        Map<TimeSlot, List<Course>> timetable = scheduler.timetable();

        assertEquals(List.of(TestFixtures.timeSlot("TS-1"), TestFixtures.timeSlot("TS-3")),
                new ArrayList<>(timetable.keySet()));
        assertEquals(List.of("CS101"), courseIds(timetable.get(TestFixtures.timeSlot("TS-1"))));
        assertEquals(List.of("CS102"), courseIds(timetable.get(TestFixtures.timeSlot("TS-3"))));
    }

    @Test
    void timetableListsSlotsInTimeOrderNotInsertionOrder() {
        scheduler.assignSlot("MATH201", "TS-4");
        scheduler.assignSlot("CS102", "TS-3");
        scheduler.assignSlot("CS101", "TS-1");

        List<String> slotIds = new ArrayList<>();
        for (TimeSlot slot : scheduler.timetable().keySet()) {
            slotIds.add(slot.getId());
        }
        assertEquals(List.of("TS-1", "TS-3", "TS-4"), slotIds);
    }

    @Test
    void timetableIsASnapshot() {
        scheduler.assignSlot("CS101", "TS-1");
        Map<TimeSlot, List<Course>> snapshot = scheduler.timetable();

        scheduler.assignSlot("CS102", "TS-3");

        assertEquals(1, snapshot.size());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.put(null, null));
    }

    @Test
    void movingACourseToAnotherSlotWorksAndFailedMovesKeepTheOldSlot() {
        scheduler.assignSlot("CS101", "TS-1");
        scheduler.assignSlot("CS102", "TS-3");

        scheduler.assignSlot("CS101", "TS-1"); // Reassigning a course to its current slot is allowed.
        assertThrows(InvalidOperationException.class,
                () -> scheduler.assignSlot("CS101", "TS-3")); // The move is rejected because TS-3 would clash with CS102.

        assertEquals(List.of("CS101"),
                courseIds(scheduler.timetable().get(TestFixtures.timeSlot("TS-1"))));

        scheduler.assignSlot("CS101", "TS-4");
        assertFalse(scheduler.timetable().containsKey(TestFixtures.timeSlot("TS-1")));
    }

    @Test
    void backToBackSlotsAreAccepted() {
        LocalDateTime day = LocalDateTime.of(2026, 9, 7, 0, 0);
        scheduler.addSlot(new TimeSlot("TS-X", day.withHour(10).withMinute(30),
                day.withHour(12)));

        scheduler.assignSlot("CS101", "TS-1"); // TS-1 ends at 10:30.
        scheduler.assignSlot("CS102", "TS-X"); // TS-X starts at 10:30, so the two slots are back to back.

        assertEquals(2, scheduler.timetable().size());
        assertTrue(scheduler.conflicts().isEmpty());
    }

    @Test
    void previewShowsWhatWouldClashWithoutChangingAnything() {
        scheduler.enroll("S1", "CS101");
        scheduler.enroll("S1", "CS102");
        scheduler.assignSlot("CS101", "TS-1");
        Map<TimeSlot, List<Course>> before = scheduler.timetable();

        List<Conflict> preview = scheduler.previewConflicts("CS102", "TS-2");

        assertEquals(List.of(ConflictReason.TIME_OVERLAP, ConflictReason.STUDENT_OVERLAP),
                List.of(preview.get(0).reason(), preview.get(1).reason()));
        assertEquals("S1", preview.get(1).detail());
        assertTrue(scheduler.previewConflicts("CS102", "TS-3").isEmpty());
        assertEquals(before, scheduler.timetable());
    }

    @Test
    void unknownCourseOrSlotIsAnExplicitError() {
        assertThrows(NotFoundException.class, () -> scheduler.assignSlot("NOPE", "TS-1"));
        assertThrows(NotFoundException.class, () -> scheduler.assignSlot("CS101", "TS-99"));
        assertThrows(NotFoundException.class, () -> scheduler.scheduleCourse("CS101", "TS-99"));
        assertThrows(NotFoundException.class, () -> scheduler.previewConflicts("CS101", "TS-99"));
    }

    // Room assignment

    private CourseScheduler schedulerWithRooms(ResourceService rooms) {
        CourseScheduler withRooms = new CourseScheduler(rooms);
        for (Course course : TestFixtures.courses()) {
            withRooms.addCourse(course);
        }
        for (TimeSlot slot : TestFixtures.timeSlots()) {
            withRooms.addSlot(slot);
        }
        return withRooms;
    }

    @Test
    void roomAssignmentCheckExistenceAndCapacityAgainstTheResourceService() {
        ResourceService rooms = new ResourceService();
        rooms.addResource(new Resource("R-BIG", "Lecture Hall", ResourceType.CLASSROOM, 100, "B-1"));
        rooms.addResource(new Resource("R-SMALL", "Study nook", ResourceType.STUDY_ROOM, 6, "B-1"));
        CourseScheduler withRooms = schedulerWithRooms(rooms);

        withRooms.assignRoom("CS101", "R-BIG"); // CS101 needs 60 seats, and the lecture hall has a capacity of 100.

        InvalidOperationException tooSmall = assertThrows(InvalidOperationException.class,
                () -> withRooms.assignRoom("CS102", "R-SMALL"));
        assertTrue(tooSmall.getMessage().contains("seats"));
        assertThrows(NotFoundException.class, () -> withRooms.assignRoom("CS102", "R-NONE"));
        assertThrows(NotFoundException.class, () -> withRooms.assignRoom("NOPE", "R-BIG"));
    }

    @Test
    void assigningARoomWithoutAResourceRepositoryIsRejected() {
        assertThrows(InvalidOperationException.class,
                () -> scheduler.assignRoom("CS101", "R-1"));
    }

    @Test
    void sharedRoomShowsUpAsARoomConflictAndBlocksOverlappingSlots() {
        ResourceService rooms = new ResourceService();
        rooms.addResource(new Resource("R-BIG", "Lecture Hall", ResourceType.CLASSROOM, 100, "B-1"));
        CourseScheduler withRooms = schedulerWithRooms(rooms);

        withRooms.assignSlot("CS101", "TS-1");
        withRooms.assignRoom("CS101", "R-BIG");
        withRooms.assignRoom("CS102", "R-BIG"); // CS102 has no slot yet, so assigning the room does not immediately create a clash.

        List<Conflict> preview = withRooms.previewConflicts("CS102", "TS-2");
        assertTrue(preview.stream().anyMatch(c -> c.reason() == ConflictReason.ROOM_OVERLAP));
        assertThrows(InvalidOperationException.class, () -> withRooms.assignSlot("CS102", "TS-2"));

        withRooms.assignSlot("CS102", "TS-3"); // Once CS102 moves to a non-overlapping slot, the shared room is no longer a conflict.
        assertTrue(withRooms.conflicts().isEmpty());
    }

    @Test
    void theSameRoomAtDifferentTimesIsAllowed() {
        ResourceService rooms = new ResourceService();
        rooms.addResource(new Resource("R-BIG", "Lecture Hall", ResourceType.CLASSROOM, 100, "B-1"));
        CourseScheduler withRooms = schedulerWithRooms(rooms);

        withRooms.assignSlot("CS101", "TS-1");
        withRooms.assignRoom("CS101", "R-BIG");
        withRooms.assignSlot("CS102", "TS-3");

        // The same room at different times (TS-1 and TS-3) does not create a conflict.
        withRooms.assignRoom("CS102", "R-BIG");
        assertTrue(withRooms.conflicts().isEmpty());
    }

    // CourseRepository contract

    @Test
    void worksThroughTheSharedCourseRepositoryInterface() {
        CourseRepository repository = new CourseScheduler();
        repository.add(new Course("X1", "Extra", 10));

        assertTrue(repository.contains("X1"));
        assertSame("Extra", repository.findById("X1").orElseThrow().getName());
        assertEquals(1, repository.findAll().size());
        assertThrows(DuplicateIdException.class, () -> repository.add(new Course("X1", "Dup", 5)));

        repository.update(new Course("X1", "Renamed", 12));
        assertEquals("Renamed", repository.findById("X1").orElseThrow().getName());

        repository.remove("X1");
        assertFalse(repository.contains("X1"));
        assertTrue(repository.findById("X1").isEmpty());
        assertThrows(NotFoundException.class, () -> repository.remove("X1"));
        assertThrows(NotFoundException.class, () -> repository.update(new Course("X1", "Gone", 1)));
    }

    @Test
    void updateCannotShrinkCapacityBelowTheEnrolledCount() {
        scheduler.enroll("S1", "CS101");
        scheduler.enroll("S2", "CS101");

        assertThrows(InvalidOperationException.class,
                () -> scheduler.update(new Course("CS101", "Data Structures", 1)));
        assertEquals(60, scheduler.getCourse("CS101").getCapacity());

        scheduler.update(new Course("CS101", "Data Structures", 2));
        assertEquals(2, scheduler.getCourse("CS101").getCapacity());
    }

    @Test
    void removingACourseClearsItsEnrollmentsAndSlot() {
        scheduler.enroll("S1", "CS101");
        scheduler.assignSlot("CS101", "TS-1");

        scheduler.remove("CS101");

        assertTrue(scheduler.enrollments().isEmpty());
        assertTrue(scheduler.timetable().isEmpty());
        scheduler.assignSlot("CS102", "TS-2"); // Removing the course also frees its slot for later assignments.
    }

    // End-to-end scenario

    @Test
    void threeCoursesOneConflictingPairRejectedScheduleAlternativeSlotAccepted() {
        scheduler.enroll("S1", "CS101");
        scheduler.enroll("S1", "CS102");
        scheduler.enroll("S2", "MATH201");

        // The detector reports the conflicting pair when CS101 is placed in TS-1 and CS102 in TS-2.
        List<Conflict> pair = ConflictDetector.detect(
                scheduler.listCourses(), scheduler.enrollments(),
                Map.of("CS101", TestFixtures.timeSlot("TS-1"),
                        "CS102", TestFixtures.timeSlot("TS-2")));
        assertEquals(List.of(ConflictReason.TIME_OVERLAP, ConflictReason.STUDENT_OVERLAP),
                List.of(pair.get(0).reason(), pair.get(1).reason()));
        assertEquals(List.of(List.of("CS101", "CS102")),
                ConflictDetector.clusters(scheduler.listCourses(), pair));

        // The scheduler accepts the first course, rejects the conflicting second placement, and accepts the alternative slot.
        scheduler.assignSlot("CS101", "TS-1");
        assertThrows(InvalidOperationException.class, () -> scheduler.assignSlot("CS102", "TS-2"));
        assertEquals(1, scheduler.timetable().size());

        scheduler.assignSlot("CS102", "TS-3");
        scheduler.assignSlot("MATH201", "TS-4");

        assertEquals(3, scheduler.timetable().size());
        assertTrue(scheduler.conflicts().isEmpty());
    }

    @Test
    void nothingIsPrinted() {
        PrintStream original = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured));
        try {
            scheduler.enroll("S1", "CS101");
            scheduler.assignSlot("CS101", "TS-1");
            scheduler.canEnroll("S2", "CS101");
            try {
                scheduler.assignSlot("CS102", "TS-2");
            } catch (InvalidOperationException expected) {
                // The rejection is reported only through the exception; nothing is printed.
            }
            scheduler.conflicts();
            scheduler.timetable();
        } finally {
            System.setOut(original);
        }
        assertEquals("", captured.toString());
    }
}
