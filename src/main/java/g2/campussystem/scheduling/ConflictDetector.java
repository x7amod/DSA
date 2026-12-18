package g2.campussystem.scheduling;

import g2.campussystem.shared.MergeSort;
import g2.campussystem.shared.TimeSlot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Finds timetable conflicts between courses.
 *
 * <h2>Rules</h2>
 * Two scheduled courses conflict when their time slots overlap. Partial overlap
 * and containment both count, whereas back-to-back slots do not: a slot that
 * ends at 10:30 and one that starts at 10:30 share only an instant. Formally,
 * the overlap test is a.start < b.end && b.start < a.end.
 *
 * <p>Each conflicting pair is explained by one or more ConflictReason values:
 * <ul>
 *   <li>TIME_OVERLAP: the slots overlap (always present);</li>
 *   <li>STUDENT_OVERLAP: the slots overlap and at least one student is
 *       enrolled in both courses;</li>
 *   <li>ROOM_OVERLAP: the slots overlap and both courses use the same
 *       room (only when rooms are supplied).</li>
 * </ul>
 * A student enrolled twice in the <em>same</em> course is not a conflict, and
 * courses without a slot cannot conflict.
 *
 * <h2>Complexity</h2>
 * With n scheduled courses and K overlapping pairs, sorting by start time takes
 * O(n log n) using the project's own merge sort, and a sweep over the sorted
 * list visits each overlapping pair exactly once, so building the conflicts
 * takes O(n log n + K). Checking shared students costs O(min(s1, s2)) per
 * overlapping pair, where s1 and s2 are the enrollment set sizes of the two
 * courses. Grouping the conflicts into clusters is a depth-first search over
 * the conflict graph and takes O(V + E). Space usage is O(n + K).
 *
 * <p>Results are deterministic: conflicts are sorted by the first course id,
 * then the second course id, then the reason.
 */
public final class ConflictDetector {

    private static final Comparator<Conflict> CONFLICT_ORDER = (a, b) -> {
        int byFirst = a.courseA().compareTo(b.courseA());
        if (byFirst != 0) {
            return byFirst;
        }
        int bySecond = a.courseB().compareTo(b.courseB());
        if (bySecond != 0) {
            return bySecond;
        }
        return a.reason().compareTo(b.reason());
    };

    private ConflictDetector() {
    }

    /**
     * Detects timetable conflicts when rooms are not modelled.
     *
     * @param courses      the courses to check
     * @param enrollments  student enrollments; duplicate entries are ignored, and
     *                     entries for courses not in courses are skipped
     * @param slotByCourse the slot assigned to each course id; courses without
     *                     an entry are treated as unscheduled
     */
    public static List<Conflict> detect(List<Course> courses, List<Enrollment> enrollments,
            Map<String, TimeSlot> slotByCourse) {
        return detect(courses, enrollments, slotByCourse, Map.of());
    }

    /**
     * Detects conflicts and also reports ROOM_OVERLAP for pairs of courses that
     * share a room id in roomByCourse. Rooms are optional, so passing an empty
     * map disables room checks.
     */
    public static List<Conflict> detect(List<Course> courses, List<Enrollment> enrollments,
            Map<String, TimeSlot> slotByCourse, Map<String, String> roomByCourse) {
        Objects.requireNonNull(courses, "courses");
        Objects.requireNonNull(enrollments, "enrollments");
        Objects.requireNonNull(slotByCourse, "slotByCourse");
        Objects.requireNonNull(roomByCourse, "roomByCourse");

        Set<String> known = new HashSet<>();
        for (Course course : courses) {
            known.add(course.getId());
        }

        Map<String, Set<String>> studentsByCourse = new HashMap<>();
        for (Enrollment enrollment : enrollments) {
            if (known.contains(enrollment.courseId())) {
                studentsByCourse
                        .computeIfAbsent(enrollment.courseId(), k -> new TreeSet<>())
                        .add(enrollment.studentId());
            }
        }

        List<Scheduled> scheduled = new ArrayList<>();
        for (String id : known) {
            TimeSlot slot = slotByCourse.get(id);
            if (slot != null) {
                scheduled.add(new Scheduled(id, slot));
            }
        }
        List<Scheduled> byStart = MergeSort.sortedCopy(scheduled, (a, b) -> {
            int byTime = a.slot.getStart().compareTo(b.slot.getStart());
            return byTime != 0 ? byTime : a.id.compareTo(b.id);
        });

        // Sweep in start-time order: for each course, every later course that
        // starts before it ends overlaps it, because later courses cannot start earlier.
        List<Conflict> conflicts = new ArrayList<>();
        for (int i = 0; i < byStart.size(); i++) {
            Scheduled first = byStart.get(i);
            for (int j = i + 1; j < byStart.size(); j++) {
                Scheduled second = byStart.get(j);
                if (!second.slot.getStart().isBefore(first.slot.getEnd())) {
                    break;
                }
                conflicts.addAll(conflictsBetween(
                        first.id, first.slot, studentsByCourse.get(first.id),
                        roomByCourse.get(first.id),
                        second.id, second.slot, studentsByCourse.get(second.id),
                        roomByCourse.get(second.id)));
            }
        }

        return MergeSort.sortedCopy(conflicts, CONFLICT_ORDER);
    }

    /**
     * Groups conflicting courses into clusters. Each cluster is a connected
     * component, found by depth-first search, of the graph whose edges are the
     * given conflicts. Courses without any conflict are left out, so every
     * cluster contains at least two courses. Ids within each cluster are sorted,
     * and clusters are ordered by their first id.
     */
    public static List<List<String>> clusters(List<Course> courses, List<Conflict> conflicts) {
        List<List<String>> all = Dfs.components(buildGraph(courses, conflicts));

        List<List<String>> clusters = new ArrayList<>();
        for (List<String> component : all) {
            if (component.size() > 1) {
                clusters.add(MergeSort.sortedCopy(component, Comparator.naturalOrder()));
            }
        }
        return MergeSort.sortedCopy(clusters, (a, b) -> a.get(0).compareTo(b.get(0)));
    }

    /**
     * Builds the conflict graph: one vertex per course, inserted in id order,
     * and an undirected edge between every pair that shares at least one
     * conflict. The construction takes O(V log V + E) time.
     */
    public static CourseConflictGraph buildGraph(List<Course> courses, List<Conflict> conflicts) {
        Objects.requireNonNull(courses, "courses");
        Objects.requireNonNull(conflicts, "conflicts");

        List<String> ids = new ArrayList<>();
        for (Course course : courses) {
            ids.add(course.getId());
        }

        CourseConflictGraph graph = new CourseConflictGraph();
        for (String id : MergeSort.sortedCopy(ids, Comparator.<String>naturalOrder())) {
            graph.addVertex(id);
        }
        for (Conflict conflict : MergeSort.sortedCopy(conflicts, CONFLICT_ORDER)) {
            graph.addUndirectedEdge(conflict.courseA(), conflict.courseB());
        }
        return graph;
    }

    /**
     * Returns true if the two slots overlap. Containment counts as overlap,
     * whereas back-to-back slots, where one ends exactly when the other starts,
     * do not.
     */
    public static boolean overlaps(TimeSlot a, TimeSlot b) {
        return a.getStart().isBefore(b.getEnd()) && b.getStart().isBefore(a.getEnd());
    }

    /**
     * Returns every reason why the two courses conflict, or an empty list if
     * their slots do not overlap. The helper is shared by detect and the
     * scheduler's what-if checks; a null student set or room is treated as
     * absent.
     */
    static List<Conflict> conflictsBetween(
            String idA, TimeSlot slotA, Set<String> studentsA, String roomA,
            String idB, TimeSlot slotB, Set<String> studentsB, String roomB) {
        if (!overlaps(slotA, slotB)) {
            return List.of();
        }

        boolean aFirst = idA.compareTo(idB) < 0;
        String firstSlot = aFirst ? slotA.getId() : slotB.getId();
        String secondSlot = aFirst ? slotB.getId() : slotA.getId();

        List<Conflict> reasons = new ArrayList<>();
        reasons.add(new Conflict(idA, idB, ConflictReason.TIME_OVERLAP,
                firstSlot + " overlaps " + secondSlot));

        Set<String> shared = sharedStudents(studentsA, studentsB);
        if (!shared.isEmpty()) {
            reasons.add(new Conflict(idA, idB, ConflictReason.STUDENT_OVERLAP,
                    String.join(", ", shared)));
        }

        if (roomA != null && roomA.equals(roomB)) {
            reasons.add(new Conflict(idA, idB, ConflictReason.ROOM_OVERLAP, roomA));
        }
        return reasons;
    }

    private static Set<String> sharedStudents(Set<String> a, Set<String> b) {
        Set<String> shared = new TreeSet<>();
        if (a == null || b == null) {
            return shared;
        }
        Set<String> smaller = a.size() <= b.size() ? a : b;
        Set<String> larger = smaller == a ? b : a;
        for (String student : smaller) {
            if (larger.contains(student)) {
                shared.add(student);
            }
        }
        return shared;
    }

    private record Scheduled(String id, TimeSlot slot) {
    }
}
