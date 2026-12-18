package g2.campussystem.scheduling;

import g2.campussystem.resources.ResourceRepository;
import g2.campussystem.shared.DuplicateIdException;
import g2.campussystem.shared.InvalidOperationException;
import g2.campussystem.shared.MergeSort;
import g2.campussystem.shared.NotFoundException;
import g2.campussystem.shared.Resource;
import g2.campussystem.shared.TimeSlot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * Facade for the scheduling module, covering courses, students, time slots,
 * enrollment, slot and room assignment, and conflict reporting. The class also
 * implements CourseRepository, so other modules can store and look up courses
 * through the shared interface.
 *
 * <h2>Guarantees</h2>
 * <ul>
 *   <li><b>No partial writes.</b> Every mutating call validates its inputs first
 *       and changes state only if all checks pass. A rejected assignSlot,
 *       assignRoom, or enroll call leaves the scheduler exactly as it was and
 *       throws InvalidOperationException.</li>
 *   <li>canEnroll, previewConflicts, conflicts, and timetable never change
 *       state.</li>
 *   <li>Unknown course, student, slot, or resource ids throw NotFoundException,
 *       and duplicate ids throw DuplicateIdException.</li>
 *   <li>Nothing is printed; results are returned to the caller.</li>
 * </ul>
 *
 * <h2>Conflict rule</h2>
 * An assignment is rejected if it would make the course conflict with any
 * other scheduled course, as defined by ConflictDetector. This covers
 * overlapping time slots, where back-to-back slots are allowed, and therefore
 * also a shared student or a shared room. As a result, conflicts() on a
 * healthy scheduler is always empty; because it is computed from the real
 * data, it doubles as a consistency check, and previewConflicts shows what a
 * rejected assignment would have clashed with.
 *
 * <h2>Rooms</h2>
 * Rooms are optional. If the scheduler is constructed with a
 * ResourceRepository, such as the ResourceService, assignRoom checks that the
 * resource exists and has enough seats for the course.
 *
 * <h2>Complexity</h2>
 * Let n be the number of courses, s the number of slots, k the number of
 * students enrolled in one course, c the number of courses one student takes,
 * and K the number of conflicts found.
 * <ul>
 *   <li>addCourse, addStudent, addSlot, and lookups take O(1) time on average.</li>
 *   <li>canEnroll takes O(log k + c), and enroll takes O(log k + c) because it
 *       maintains sorted sets.</li>
 *   <li>assignSlot, assignRoom, and previewConflicts take O(n) to scan the other
 *       scheduled courses, plus sorting the K conflicts found, normally K = 0.
 *       Scheduling m courses one by one therefore costs O(m * n), which is
 *       quadratic overall.</li>
 *   <li>listCourses and findAll take O(n log n) because they merge-sort by id.</li>
 *   <li>conflicts() takes O(n log n + K) via ConflictDetector.</li>
 *   <li>timetable() takes O(n log n + s log s).</li>
 * </ul>
 * Space usage is O(n + students + s + enrollments).
 */
public final class CourseScheduler implements CourseRepository {

    private static final Comparator<Course> BY_COURSE_ID =
            (a, b) -> a.getId().compareTo(b.getId());

    private final ResourceRepository rooms;

    private final Map<String, Course> courses = new HashMap<>();
    private final Map<String, Student> students = new HashMap<>();
    private final Map<String, TimeSlot> slots = new HashMap<>();

    /** Maps each course id to the sorted set of student ids enrolled in it. */
    private final Map<String, Set<String>> studentsByCourse = new HashMap<>();
    /** Maps each student id to the set of course ids the student takes. */
    private final Map<String, Set<String>> coursesByStudent = new HashMap<>();
    /** Maps each course id to its assigned time slot. */
    private final Map<String, TimeSlot> slotByCourse = new HashMap<>();
    /** Maps each course id to its assigned room, identified by resource id. */
    private final Map<String, String> roomByCourse = new HashMap<>();

    /**
     * Creates a scheduler without room support, so assignRoom is unavailable.
     */
    public CourseScheduler() {
        this(null);
    }

    /**
     * Creates a scheduler that validates room assignments against the given
     * resource repository.
     */
    public CourseScheduler(ResourceRepository rooms) {
        this.rooms = rooms;
    }

    // Course, student, and slot registration

    /**
     * Adds a course to the scheduler, failing if its id is already stored.
     *
     * @throws DuplicateIdException if the course id is already stored
     */
    public void addCourse(Course course) {
        Objects.requireNonNull(course, "course");
        if (courses.containsKey(course.getId())) {
            throw new DuplicateIdException(course.getId());
        }
        courses.put(course.getId(), course);
        studentsByCourse.put(course.getId(), new TreeSet<>());
    }

    /**
     * Returns the course with the given id.
     *
     * @throws NotFoundException if the course id is unknown
     */
    public Course getCourse(String courseId) {
        return requireCourse(courseId);
    }

    /** Returns a new list containing all courses, sorted by id. */
    public List<Course> listCourses() {
        return MergeSort.sortedCopy(new ArrayList<>(courses.values()), BY_COURSE_ID);
    }

    /**
     * Adds a student to the scheduler, failing if the id is already stored.
     *
     * @throws DuplicateIdException if the student id is already stored
     */
    public void addStudent(Student student) {
        Objects.requireNonNull(student, "student");
        if (students.containsKey(student.getId())) {
            throw new DuplicateIdException(student.getId());
        }
        students.put(student.getId(), student);
        coursesByStudent.put(student.getId(), new TreeSet<>());
    }

    /** Registers a time slot that courses can later be assigned to. */
    public void addSlot(TimeSlot slot) {
        Objects.requireNonNull(slot, "slot");
        if (slots.containsKey(slot.getId())) {
            throw new DuplicateIdException(slot.getId());
        }
        slots.put(slot.getId(), slot);
    }

    // Enrollment checks and operations

    /**
     * Read-only check asking whether the student could enroll in the course
     * right now. Returns false if the student is already enrolled, the course
     * is full, or the student already takes a course whose slot overlaps this
     * course's slot. The call never changes state.
     *
     * @throws NotFoundException if the student or course is unknown
     */
    public boolean canEnroll(String studentId, String courseId) {
        return enrollmentProblem(studentId, courseId).isEmpty();
    }

    /**
     * Enrolls the student in the course after checking for duplicate
     * enrollment, capacity, and timetable clashes. If any check fails, the
     * scheduler state is left unchanged.
     *
     * @throws NotFoundException         unknown student or course
     * @throws InvalidOperationException already enrolled, course full, or the
     *                                   student has a clashing course; state unchanged
     */
    public void enroll(String studentId, String courseId) {
        Optional<String> problem = enrollmentProblem(studentId, courseId);
        if (problem.isPresent()) {
            throw new InvalidOperationException(problem.get());
        }
        studentsByCourse.get(courseId).add(studentId);
        coursesByStudent.get(studentId).add(courseId);
    }

    /** Returns the ids of the students enrolled in the course, sorted. */
    public List<String> enrolledStudents(String courseId) {
        requireCourse(courseId);
        return new ArrayList<>(studentsByCourse.get(courseId));
    }

    private Optional<String> enrollmentProblem(String studentId, String courseId) {
        requireStudent(studentId);
        Course course = requireCourse(courseId);

        if (studentsByCourse.get(courseId).contains(studentId)) {
            return Optional.of("Student '" + studentId + "' is already enrolled in '"
                    + courseId + "'");
        }
        if (studentsByCourse.get(courseId).size() >= course.getCapacity()) {
            return Optional.of("Course '" + courseId + "' is full ("
                    + course.getCapacity() + " seats)");
        }

        // Because assignSlot rejects any overlapping slots, a student cannot
        // normally hold two overlapping courses. This guard therefore acts as a
        // safety net that preserves the invariant if that rule is ever relaxed.
        TimeSlot slot = slotByCourse.get(courseId);
        if (slot != null) {
            for (String otherId : coursesByStudent.get(studentId)) {
                TimeSlot otherSlot = slotByCourse.get(otherId);
                if (otherSlot != null && ConflictDetector.overlaps(slot, otherSlot)) {
                    return Optional.of("Student '" + studentId + "' already takes '"
                            + otherId + "' at an overlapping time (" + otherSlot.getId()
                            + " overlaps " + slot.getId() + ")");
                }
            }
        }
        return Optional.empty();
    }

    // Slot and room assignment

    /**
     * Assigns the course to the given slot, or moves it to a new slot, unless
     * doing so would create a conflict. If the assignment is rejected, the
     * previous timetable remains in place.
     *
     * @throws NotFoundException         unknown course or slot
     * @throws InvalidOperationException the assignment would conflict
     */
    public void assignSlot(String courseId, String slotId) {
        Course course = requireCourse(courseId);
        TimeSlot slot = requireSlot(slotId);

        List<Conflict> conflicts = conflictsFor(course.getId(), slot, roomByCourse.get(courseId));
        if (!conflicts.isEmpty()) {
            throw new InvalidOperationException("Cannot schedule '" + courseId + "' in "
                    + slotId + ": " + describe(conflicts));
        }
        slotByCourse.put(courseId, slot);
    }

    /** Delegates to assignSlot; provided as an alternative method name. */
    public void scheduleCourse(String courseId, String slotId) {
        assignSlot(courseId, slotId);
    }

    /**
     * What-if check returning the conflicts that assigning the course to the
     * slot would cause. An empty list means the assignment is allowed. The call
     * never changes state.
     */
    public List<Conflict> previewConflicts(String courseId, String slotId) {
        requireCourse(courseId);
        return conflictsFor(courseId, requireSlot(slotId), roomByCourse.get(courseId));
    }

    /**
     * Assigns a room, identified by a resource id, to the course. The resource
     * must exist, offer at least as many seats as the course needs, and not
     * already be used by another course at an overlapping time.
     *
     * @throws InvalidOperationException no resource repository configured,
     *                                   room too small, or the room is double-booked
     * @throws NotFoundException         unknown course or resource
     */
    public void assignRoom(String courseId, String resourceId) {
        Course course = requireCourse(courseId);
        if (rooms == null) {
            throw new InvalidOperationException("No resource repository configured; "
                    + "rooms are not modelled");
        }

        Resource room = rooms.findById(Objects.requireNonNull(resourceId, "resourceId"))
                .orElseThrow(() -> new NotFoundException("resource", resourceId));
        if (room.getCapacity() < course.getCapacity()) {
            throw new InvalidOperationException("Room '" + resourceId + "' has "
                    + room.getCapacity() + " seats but course '" + courseId + "' needs "
                    + course.getCapacity());
        }

        TimeSlot slot = slotByCourse.get(courseId);
        if (slot != null) {
            List<Conflict> conflicts = conflictsFor(courseId, slot, resourceId);
            if (!conflicts.isEmpty()) {
                throw new InvalidOperationException("Cannot use room '" + resourceId
                        + "' for '" + courseId + "': " + describe(conflicts));
            }
        }
        roomByCourse.put(courseId, resourceId);
    }

    // Conflict reports and timetables

    /**
     * Returns the current conflict report computed by ConflictDetector. The
     * list is empty whenever the scheduler's own checks have been respected.
     */
    public List<Conflict> conflicts() {
        return ConflictDetector.detect(listCourses(), enrollments(),
                Collections.unmodifiableMap(slotByCourse),
                Collections.unmodifiableMap(roomByCourse));
    }

    /**
     * Returns courses grouped by time slot. Slots appear in start-time order,
     * only slots holding at least one course are included, and courses within
     * each slot are sorted by id. The returned map is a snapshot, so later
     * changes to the scheduler do not affect it.
     */
    public Map<TimeSlot, List<Course>> timetable() {
        Map<String, List<Course>> bySlotId = new HashMap<>();
        for (Course course : listCourses()) {
            TimeSlot slot = slotByCourse.get(course.getId());
            if (slot != null) {
                bySlotId.computeIfAbsent(slot.getId(), k -> new ArrayList<>()).add(course);
            }
        }

        List<TimeSlot> used = new ArrayList<>();
        for (String slotId : bySlotId.keySet()) {
            used.add(slots.get(slotId));
        }
        used = MergeSort.sortedCopy(used, (a, b) -> {
            int byStart = a.getStart().compareTo(b.getStart());
            return byStart != 0 ? byStart : a.getId().compareTo(b.getId());
        });

        Map<TimeSlot, List<Course>> timetable = new LinkedHashMap<>();
        for (TimeSlot slot : used) {
            timetable.put(slot, Collections.unmodifiableList(bySlotId.get(slot.getId())));
        }
        return Collections.unmodifiableMap(timetable);
    }

    /** Returns all enrollments, sorted by course id and then by student id. */
    public List<Enrollment> enrollments() {
        List<Enrollment> result = new ArrayList<>();
        for (Course course : listCourses()) {
            for (String studentId : studentsByCourse.get(course.getId())) {
                result.add(new Enrollment(studentId, course.getId()));
            }
        }
        return result;
    }

    // CourseRepository interface methods

    @Override
    public void add(Course course) {
        addCourse(course);
    }

    /**
     * Replaces the stored course with the same id. The new capacity may not
     * drop below the number of enrolled students or the seat count of the
     * assigned room.
     */
    @Override
    public void update(Course course) {
        Objects.requireNonNull(course, "course");
        requireCourse(course.getId());

        int enrolled = studentsByCourse.get(course.getId()).size();
        if (course.getCapacity() < enrolled) {
            throw new InvalidOperationException("Capacity " + course.getCapacity()
                    + " is below the " + enrolled + " students already enrolled");
        }
        String roomId = roomByCourse.get(course.getId());
        if (roomId != null && rooms != null) {
            Resource room = rooms.findById(roomId)
                    .orElseThrow(() -> new NotFoundException("resource", roomId));
            if (room.getCapacity() < course.getCapacity()) {
                throw new InvalidOperationException("Room '" + roomId + "' has only "
                        + room.getCapacity() + " seats");
            }
        }
        courses.put(course.getId(), course);
    }

    /**
     * Removes the course together with its enrollments, slot assignment, and
     * room assignment.
     */
    @Override
    public void remove(String id) {
        requireCourse(id);
        for (String studentId : studentsByCourse.remove(id)) {
            coursesByStudent.get(studentId).remove(id);
        }
        slotByCourse.remove(id);
        roomByCourse.remove(id);
        courses.remove(id);
    }

    @Override
    public Optional<Course> findById(String id) {
        return Optional.ofNullable(courses.get(id));
    }

    @Override
    public List<Course> findAll() {
        return listCourses();
    }

    @Override
    public boolean contains(String id) {
        return id != null && courses.containsKey(id);
    }

    // Internal lookup and conflict helpers

    /**
     * Returns the conflicts between the given course, placed in the specified
     * slot and room, and every other scheduled course. The result is sorted by
     * course pair and reason.
     */
    private List<Conflict> conflictsFor(String courseId, TimeSlot slot, String room) {
        Set<String> students = studentsByCourse.get(courseId);
        List<Conflict> found = new ArrayList<>();

        for (Map.Entry<String, TimeSlot> entry : slotByCourse.entrySet()) {
            String otherId = entry.getKey();
            if (otherId.equals(courseId)) {
                continue;
            }
            found.addAll(ConflictDetector.conflictsBetween(
                    courseId, slot, students, room,
                    otherId, entry.getValue(), studentsByCourse.get(otherId),
                    roomByCourse.get(otherId)));
        }
        return MergeSort.sortedCopy(found, (a, b) -> {
            int byOther = a.courseA().compareTo(b.courseA());
            if (byOther != 0) {
                return byOther;
            }
            byOther = a.courseB().compareTo(b.courseB());
            return byOther != 0 ? byOther : a.reason().compareTo(b.reason());
        });
    }

    private static String describe(List<Conflict> conflicts) {
        StringBuilder text = new StringBuilder();
        for (Conflict conflict : conflicts) {
            if (text.length() > 0) {
                text.append("; ");
            }
            text.append(conflict.courseA()).append('/').append(conflict.courseB())
                    .append(' ').append(conflict.reason()).append(" (")
                    .append(conflict.detail()).append(')');
        }
        return text.toString();
    }

    private Course requireCourse(String id) {
        Course course = id == null ? null : courses.get(id);
        if (course == null) {
            throw new NotFoundException("course", String.valueOf(id));
        }
        return course;
    }

    private Student requireStudent(String id) {
        Student student = id == null ? null : students.get(id);
        if (student == null) {
            throw new NotFoundException("student", String.valueOf(id));
        }
        return student;
    }

    private TimeSlot requireSlot(String id) {
        TimeSlot slot = id == null ? null : slots.get(id);
        if (slot == null) {
            throw new NotFoundException("time slot", String.valueOf(id));
        }
        return slot;
    }
}
