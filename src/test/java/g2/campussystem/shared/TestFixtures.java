package g2.campussystem.shared;

import g2.campussystem.scheduling.Course;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Defines the single campus dataset shared across module tests, consisting of four buildings,
 * four resources, three courses and four time slots, with TS-2 partly overlapping TS-1.
 * Each accessor returns an immutable list view over the same stored instances, which keeps
 * expectations consistent across test classes without recreating fixture objects on every call.
 */
public final class TestFixtures {

    public static final String LIBRARY = "B-LIB";
    public static final String ENGINEERING = "B-ENG";
    public static final String SCIENCE = "B-SCI";
    public static final String STUDENT_CENTER = "B-STU";

    public static final String LAB_A = "R-101";
    public static final String CLASSROOM_12 = "R-102";
    public static final String STUDY_ROOM_3 = "R-103";
    public static final String LAB_B = "R-104";

    public static final String CS101 = "CS101";
    public static final String CS102 = "CS102";
    public static final String MATH201 = "MATH201";

    private static final LocalDateTime DAY = LocalDateTime.of(2026, 9, 7, 0, 0);

    private static final List<Building> BUILDINGS = List.of(
            new Building(LIBRARY, "Library", "Central library and study rooms"),
            new Building(ENGINEERING, "Engineering Hall", "Engineering labs and lecture rooms"),
            new Building(SCIENCE, "Science Block", "Science labs and classrooms"),
            new Building(STUDENT_CENTER, "Student Center", "Student services and common areas"));

    private static final List<Resource> RESOURCES = List.of(
            new Resource(LAB_A, "Lab A", ResourceType.LAB, 30, ENGINEERING),
            new Resource(CLASSROOM_12, "Classroom 12", ResourceType.CLASSROOM, 40, SCIENCE),
            new Resource(STUDY_ROOM_3, "Study Room 3", ResourceType.STUDY_ROOM, 6, LIBRARY),
            new Resource(LAB_B, "Lab B", ResourceType.LAB, 25, ENGINEERING));

    private static final List<Course> COURSES = List.of(
            new Course(CS101, "Data Structures", 60),
            new Course(CS102, "Algorithms", 45),
            new Course(MATH201, "Linear Algebra", 80));

    private static final List<TimeSlot> TIME_SLOTS = List.of(
            new TimeSlot("TS-1", DAY.withHour(9), DAY.withHour(10).withMinute(30)),
            new TimeSlot("TS-2", DAY.withHour(10), DAY.withHour(11).withMinute(30)),
            new TimeSlot("TS-3", DAY.withHour(13), DAY.withHour(14).withMinute(30)),
            new TimeSlot("TS-4", DAY.withHour(15), DAY.withHour(16).withMinute(30)));

    private TestFixtures() {
    }

    public static List<Building> buildings() {
        return BUILDINGS;
    }

    public static List<Resource> resources() {
        return RESOURCES;
    }

    public static List<Course> courses() {
        return COURSES;
    }

    public static List<TimeSlot> timeSlots() {
        return TIME_SLOTS;
    }

    public static Resource resource(String id) {
        return RESOURCES.stream()
                .filter(r -> r.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("resource", id));
    }

    public static Course course(String id) {
        return COURSES.stream()
                .filter(c -> c.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("course", id));
    }

    public static TimeSlot timeSlot(String id) {
        return TIME_SLOTS.stream()
                .filter(s -> s.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("time slot", id));
    }
}
