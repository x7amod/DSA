package g2.campussystem.scheduling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import g2.campussystem.shared.TestFixtures;
import g2.campussystem.shared.TimeSlot;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConflictDetectorTest {

    private static final LocalDateTime DAY = LocalDateTime.of(2026, 9, 7, 0, 0);

    private static TimeSlot slot(String id, int startHour, int startMinute, int endHour, int endMinute) {
        return new TimeSlot(id, DAY.withHour(startHour).withMinute(startMinute),
                DAY.withHour(endHour).withMinute(endMinute));
    }

    private static Course course(String id) {
        return new Course(id, "Course " + id, 30);
    }

    private static List<Course> courses(String... ids) {
        List<Course> list = new ArrayList<>();
        for (String id : ids) {
            list.add(course(id));
        }
        return list;
    }

    private static Map<String, TimeSlot> slots(Object... pairs) {
        Map<String, TimeSlot> map = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], (TimeSlot) pairs[i + 1]);
        }
        return map;
    }

    private static List<ConflictReason> reasons(List<Conflict> conflicts) {
        List<ConflictReason> reasons = new ArrayList<>();
        for (Conflict conflict : conflicts) {
            reasons.add(conflict.reason());
        }
        return reasons;
    }

    // ------------------------------------------------------------ time overlap

    @Test
    void partialOverlapIsATimeConflict() {
        // Fixture slots: TS-1 09:00-10:30 and TS-2 10:00-11:30 overlap.
        List<Conflict> conflicts = ConflictDetector.detect(
                TestFixtures.courses(), List.of(),
                slots(TestFixtures.CS101, TestFixtures.timeSlot("TS-1"),
                        TestFixtures.CS102, TestFixtures.timeSlot("TS-2")));

        assertEquals(1, conflicts.size());
        Conflict conflict = conflicts.get(0);
        assertEquals("CS101", conflict.courseA());
        assertEquals("CS102", conflict.courseB());
        assertEquals(ConflictReason.TIME_OVERLAP, conflict.reason());
        assertEquals("TS-1 overlaps TS-2", conflict.detail());
    }

    @Test
    void containmentIsATimeConflict() {
        TimeSlot outer = slot("OUT", 9, 0, 12, 0);
        TimeSlot inner = slot("IN", 10, 0, 11, 0);

        List<Conflict> conflicts = ConflictDetector.detect(
                courses("A", "B"), List.of(), slots("A", inner, "B", outer));

        assertEquals(List.of(ConflictReason.TIME_OVERLAP), reasons(conflicts));
        assertEquals("IN overlaps OUT", conflicts.get(0).detail());
    }

    @Test
    void backToBackSlotsAreNotAConflict() {
        TimeSlot first = slot("S1", 9, 0, 10, 30);
        TimeSlot second = slot("S2", 10, 30, 12, 0);

        assertFalse(ConflictDetector.overlaps(first, second));
        assertTrue(ConflictDetector.detect(
                courses("A", "B"), List.of(), slots("A", first, "B", second)).isEmpty());
    }

    @Test
    void identicalSlotsOverlap() {
        TimeSlot same = slot("S", 9, 0, 10, 0);
        assertTrue(ConflictDetector.overlaps(same, same));
    }

    // ------------------------------------------------------------------ student

    @Test
    void sameStudentInBothOverlappingCoursesIsReportedWithTheStudentId() {
        List<Enrollment> enrollments = List.of(
                new Enrollment("S2", "CS101"), new Enrollment("S2", "CS102"),
                new Enrollment("S1", "CS101"), new Enrollment("S1", "CS102"));

        List<Conflict> conflicts = ConflictDetector.detect(
                TestFixtures.courses(), enrollments,
                slots("CS101", TestFixtures.timeSlot("TS-1"),
                        "CS102", TestFixtures.timeSlot("TS-2")));

        assertEquals(List.of(ConflictReason.TIME_OVERLAP, ConflictReason.STUDENT_OVERLAP),
                reasons(conflicts));
        assertEquals("S1, S2", conflicts.get(1).detail());
    }

    @Test
    void sharedStudentWithDisjointSlotsIsNotAConflict() {
        List<Enrollment> enrollments = List.of(
                new Enrollment("S1", "CS101"), new Enrollment("S1", "CS102"));

        assertTrue(ConflictDetector.detect(
                TestFixtures.courses(), enrollments,
                slots("CS101", TestFixtures.timeSlot("TS-1"),
                        "CS102", TestFixtures.timeSlot("TS-3"))).isEmpty());
    }

    @Test
    void duplicateEnrollmentInTheSameCourseIsNotAConflict() {
        List<Enrollment> enrollments = List.of(
                new Enrollment("S1", "CS101"), new Enrollment("S1", "CS101"));

        // Disjoint slots: nothing to report at all.
        assertTrue(ConflictDetector.detect(
                TestFixtures.courses(), enrollments,
                slots("CS101", TestFixtures.timeSlot("TS-1"),
                        "CS102", TestFixtures.timeSlot("TS-3"))).isEmpty());

        // Overlapping slots: only the time overlap; the student is in just one course.
        List<Conflict> overlapping = ConflictDetector.detect(
                TestFixtures.courses(), enrollments,
                slots("CS101", TestFixtures.timeSlot("TS-1"),
                        "CS102", TestFixtures.timeSlot("TS-2")));
        assertEquals(List.of(ConflictReason.TIME_OVERLAP), reasons(overlapping));
    }

    @Test
    void enrollmentsForUnknownCoursesAreIgnored() {
        List<Enrollment> enrollments = List.of(new Enrollment("S1", "NOPE"));
        assertTrue(ConflictDetector.detect(
                courses("A"), enrollments, slots("A", slot("S", 9, 0, 10, 0))).isEmpty());
    }

    // --------------------------------------------------------------------- room

    @Test
    void sameRoomInOverlappingSlotsIsARoomConflict() {
        Map<String, String> rooms = Map.of("A", "R-101", "B", "R-101");

        List<Conflict> conflicts = ConflictDetector.detect(
                courses("A", "B"), List.of(),
                slots("A", slot("S1", 9, 0, 10, 30), "B", slot("S2", 10, 0, 11, 0)), rooms);

        assertEquals(List.of(ConflictReason.TIME_OVERLAP, ConflictReason.ROOM_OVERLAP),
                reasons(conflicts));
        assertEquals("R-101", conflicts.get(1).detail());
    }

    @Test
    void differentRoomsOrDisjointSlotsAreNotRoomConflicts() {
        TimeSlot early = slot("S1", 9, 0, 10, 0);
        TimeSlot late = slot("S2", 11, 0, 12, 0);

        assertTrue(ConflictDetector.detect(courses("A", "B"), List.of(),
                slots("A", early, "B", late), Map.of("A", "R-1", "B", "R-1")).isEmpty());

        List<Conflict> differentRooms = ConflictDetector.detect(courses("A", "B"), List.of(),
                slots("A", early, "B", early), Map.of("A", "R-1", "B", "R-2"));
        assertEquals(List.of(ConflictReason.TIME_OVERLAP), reasons(differentRooms));
    }

    // -------------------------------------------------------------- no conflict

    @Test
    void nonConflictingTimetableReturnsAnEmptyList() {
        List<Conflict> conflicts = ConflictDetector.detect(
                TestFixtures.courses(), List.of(),
                slots("CS101", TestFixtures.timeSlot("TS-1"),
                        "CS102", TestFixtures.timeSlot("TS-3"),
                        "MATH201", TestFixtures.timeSlot("TS-4")));
        assertTrue(conflicts.isEmpty());
    }

    @Test
    void emptyInputsAndUnscheduledCoursesProduceNoConflicts() {
        assertTrue(ConflictDetector.detect(List.of(), List.of(), Map.of()).isEmpty());
        assertTrue(ConflictDetector.detect(
                TestFixtures.courses(), List.of(), Map.of()).isEmpty());
    }

    // ------------------------------------------------------------- determinism

    @Test
    void outputIsSortedByCourseIdRegardlessOfInputOrder() {
        TimeSlot busy = slot("S", 9, 0, 10, 0);
        Map<String, TimeSlot> assignment = slots("C", busy, "A", busy, "B", busy);

        List<Course> forward = courses("A", "B", "C");
        List<Course> backward = new ArrayList<>(forward);
        Collections.reverse(backward);

        List<Conflict> fromForward = ConflictDetector.detect(forward, List.of(), assignment);
        List<Conflict> fromBackward = ConflictDetector.detect(backward, List.of(), assignment);

        assertEquals(fromForward, fromBackward);
        assertEquals(3, fromForward.size());
        assertEquals("A", fromForward.get(0).courseA());
        assertEquals("B", fromForward.get(0).courseB());
        assertEquals("A", fromForward.get(1).courseA());
        assertEquals("C", fromForward.get(1).courseB());
        assertEquals("B", fromForward.get(2).courseA());
        assertEquals("C", fromForward.get(2).courseB());
    }

    @Test
    void conflictPairIsNormalisedAndRejectsSelfConflict() {
        Conflict swapped = new Conflict("Z", "A", ConflictReason.TIME_OVERLAP, "x");
        assertEquals("A", swapped.courseA());
        assertEquals("Z", swapped.courseB());
        assertTrue(swapped.involves("Z"));
        assertThrows(IllegalArgumentException.class,
                () -> new Conflict("A", "A", ConflictReason.TIME_OVERLAP, ""));
    }

    // ----------------------------------------------------------------- clusters

    @Test
    void conflictsAreGroupedIntoClustersWithDfsComponents() {
        // A-B overlap, B-C overlap (so A, B, C form one cluster); E-F overlap; D is alone.
        Map<String, TimeSlot> assignment = slots(
                "A", slot("S1", 9, 0, 10, 0),
                "B", slot("S2", 9, 30, 10, 30),
                "C", slot("S3", 10, 15, 11, 0),
                "D", slot("S4", 13, 0, 14, 0),
                "E", slot("S5", 15, 0, 16, 0),
                "F", slot("S6", 15, 30, 16, 30));
        List<Course> all = courses("F", "E", "D", "C", "B", "A");

        List<Conflict> conflicts = ConflictDetector.detect(all, List.of(), assignment);
        List<List<String>> clusters = ConflictDetector.clusters(all, conflicts);

        assertEquals(List.of(List.of("A", "B", "C"), List.of("E", "F")), clusters);
    }

    @Test
    void noConflictsMeansNoClusters() {
        assertTrue(ConflictDetector.clusters(courses("A", "B"), List.of()).isEmpty());
    }

    @Test
    void conflictGraphHasOneVertexPerCourseAndSymmetricEdges() {
        List<Course> all = courses("B", "A", "C");
        List<Conflict> conflicts = List.of(
                new Conflict("A", "B", ConflictReason.TIME_OVERLAP, ""),
                new Conflict("A", "B", ConflictReason.STUDENT_OVERLAP, "S1"));

        CourseConflictGraph graph = ConflictDetector.buildGraph(all, conflicts);

        assertEquals(List.of("A", "B", "C"), graph.vertices());
        assertTrue(graph.hasEdge("A", "B"));
        assertTrue(graph.hasEdge("B", "A"));
        assertEquals(2, graph.edgeCount()); // two reasons, still one undirected edge
    }
}
