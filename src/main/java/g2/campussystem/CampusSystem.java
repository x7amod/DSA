package g2.campussystem;

import g2.campussystem.bookings.Booking;
import g2.campussystem.bookings.BookingService;
import g2.campussystem.navigation.CampusNavigationService;
import g2.campussystem.navigation.Route;
import g2.campussystem.resources.ResourceService;
import g2.campussystem.scheduling.Course;
import g2.campussystem.scheduling.CourseScheduler;
import g2.campussystem.scheduling.Student;
import g2.campussystem.shared.Building;
import g2.campussystem.shared.InvalidOperationException;
import g2.campussystem.shared.NotFoundException;
import g2.campussystem.shared.Priority;
import g2.campussystem.shared.Resource;
import g2.campussystem.shared.ResourceType;
import g2.campussystem.shared.TimeSlot;
import java.io.PrintStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Scanner;

/**
 * Provides a basic menu-driven command-line interface for the campus system.
 * The class seeds sample campus data and delegates each action to the
 * corresponding module service. No algorithms are implemented here, no
 * coloured output is produced, and errors are displayed as plain text
 * messages.
 */
public final class CampusSystem {

    private static final String LIBRARY = "B-LIB";
    private static final String ENGINEERING = "B-ENG";
    private static final String SCIENCE = "B-SCI";
    private static final String STUDENT_CENTER = "B-STU";
    private static final String ARTS = "B-ART";
    private static final String BUSINESS = "B-BUS";
    private static final String MEDICAL = "B-MED";
    private static final String RESIDENCE = "B-RES";

    private static final String LAB_A = "R-101";
    private static final String CLASSROOM_12 = "R-102";
    private static final String STUDY_ROOM_3 = "R-103";
    private static final String LAB_B = "R-104";

    private final Scanner input;
    private final PrintStream out;
    private final CampusNavigationService navigation = new CampusNavigationService();
    private final ResourceService resources = new ResourceService();
    private final BookingService bookings;
    private final CourseScheduler scheduler;
    private final List<Building> buildings = new ArrayList<>();
    private final List<String> studentIds;
    private final Map<String, TimeSlot> timeSlots;
    private boolean running = true;

    public static void main(String[] args) {
        new CampusSystem(new Scanner(System.in), System.out).run();
    }

    CampusSystem(Scanner input, PrintStream out) {
        this.input = Objects.requireNonNull(input, "input");
        this.out = Objects.requireNonNull(out, "out");
        bookings = new BookingService(resources);
        scheduler = new CourseScheduler(resources);

        addCampusData(navigation, buildings);
        addResourceData(resources);
        studentIds = addBookingStudents(bookings);
        timeSlots = createTimeSlots();
        addSchedulingData(scheduler, timeSlots);
    }

    void run() {
        while (running) {
            printMenu();
            String choice = readLine("Choose an option: ");
            if (choice == null) {
                return;
            }
            try {
                switch (choice) {
                    case "1" -> listBuildings();
                    case "2" -> findRoute();
                    case "3" -> walkTo();
                    case "4" -> showHistory();
                    case "5" -> searchResources();
                    case "6" -> requestBooking();
                    case "7" -> cancelBooking();
                    case "8" -> scheduleCourse();
                    case "9" -> runFullDemo();
                    case "0" -> goBack();
                    case "10" -> {
                        out.println("Goodbye.");
                        running = false;
                    }
                    default -> out.println("Invalid option.");
                }
            } catch (RuntimeException exception) {
                out.println("Error: " + exception.getMessage());
            }
        }
    }

    private void printMenu() {
        out.println();
        out.println("Campus System");
        out.println("1. List buildings");
        out.println("2. Find shortest route");
        out.println("3. Walk to building");
        out.println("4. Show visit history");
        out.println("5. Search resources");
        out.println("6. Request a booking");
        out.println("7. Cancel a booking");
        out.println("8. Schedule a course");
        out.println("9. Run full demo");
        out.println("10. Exit");
        out.println("0. Go back");
    }

    private void listBuildings() {
        printBuildingChoices();
    }

    private void printBuildingChoices() {
        for (int i = 0; i < buildings.size(); i++) {
            Building building = buildings.get(i);
            out.println((i + 1) + ". " + building.getId() + " - " + building.getName());
        }
    }

    private void findRoute() {
        printBuildingChoices();
        String fromId = chooseId("From building (number or id): ", buildingIds());
        if (fromId == null) {
            return;
        }
        String toId = chooseId("To building (number or id): ", buildingIds());
        if (toId == null) {
            return;
        }
        Route route = navigation.findRoute(fromId, toId);
        out.println(navigation.describeRoute(route));
    }

    private void walkTo() {
        printBuildingChoices();
        String buildingId = chooseId("Building (number or id): ", buildingIds());
        if (buildingId == null) {
            return;
        }
        Building building = navigation.walkTo(buildingId);
        out.println("Current location: " + building.getName() + " (" + building.getId() + ")");
    }

    private void goBack() {
        String previous = navigation.goBack();
        if (previous == null) {
            out.println("Already at the first location.");
        } else {
            out.println("Current location: " + buildingName(previous) + " (" + previous + ")");
        }
    }

    private void showHistory() {
        List<String> history = navigation.history();
        if (history.isEmpty()) {
            out.println("No visits recorded.");
            return;
        }
        out.println("Visit history:");
        for (int i = 0; i < history.size(); i++) {
            String id = history.get(i);
            out.println((i + 1) + ". " + id + " - " + buildingName(id));
        }
    }

    private void searchResources() {
        String mode = readLine("Search by (1=name, 2=capacity): ");
        if (mode == null) {
            return;
        }
        if ("1".equals(mode)) {
            String name = readLine("Name contains: ");
            if (name == null) {
                return;
            }
            printResources(resources.searchByName(name));
        } else if ("2".equals(mode)) {
            String minimumText = readLine("Minimum capacity: ");
            if (minimumText == null) {
                return;
            }
            int minimum = Integer.parseInt(minimumText);
            printResources(resources.searchByCapacityAtLeast(minimum));
        } else {
            out.println("Invalid search mode.");
        }
    }

    private void requestBooking() {
        out.println("Students:");
        printNumbered(studentIds);
        String studentId = chooseId("Student (number or id): ", studentIds);
        if (studentId == null) {
            return;
        }
        List<Resource> resourceList = printResourceChoices();
        String resourceId = chooseId("Resource (number or id): ", idsOfResources(resourceList));
        if (resourceId == null) {
            return;
        }
        List<String> slotIds = printTimeSlotChoices();
        String slotId = chooseId("Time slot (number or id): ", slotIds);
        if (slotId == null) {
            return;
        }
        String priorityText = readLine("Priority (HIGH/NORMAL/LOW): ");
        if (priorityText == null) {
            return;
        }
        TimeSlot timeSlot = requireTimeSlot(slotId);
        Priority priority;
        try {
            priority = Priority.valueOf(priorityText.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Unknown priority: " + priorityText);
        }
        Booking booking = bookings.requestBooking(studentId, resourceId, timeSlot, priority);
        out.println("Booking " + booking.getId() + ": " + booking.getStatus());
    }

    private void cancelBooking() {
        List<Booking> allBookings = bookings.findAll();
        if (allBookings.isEmpty()) {
            out.println("No bookings.");
            return;
        }
        List<String> bookingIds = new ArrayList<>();
        for (int i = 0; i < allBookings.size(); i++) {
            Booking booking = allBookings.get(i);
            bookingIds.add(booking.getId());
            out.println((i + 1) + ". " + booking);
        }
        String bookingId = chooseId("Booking (number or id): ", bookingIds);
        if (bookingId == null) {
            return;
        }
        Optional<Booking> promoted = bookings.cancelBooking(bookingId);
        out.println("Booking " + bookingId + " cancelled.");
        if (promoted.isPresent()) {
            Booking booking = promoted.get();
            out.println("Promoted " + booking.getId() + " for " + booking.getStudentId()
                    + ": " + booking.getStatus());
        }
    }

    private void scheduleCourse() {
        List<Course> courses = scheduler.listCourses();
        List<String> courseIds = new ArrayList<>();
        for (int i = 0; i < courses.size(); i++) {
            courseIds.add(courses.get(i).getId());
            out.println((i + 1) + ". " + courses.get(i));
        }
        String courseId = chooseId("Course (number or id): ", courseIds);
        if (courseId == null) {
            return;
        }
        List<String> slotIds = printTimeSlotChoices();
        String slotId = chooseId("Time slot (number or id): ", slotIds);
        if (slotId == null) {
            return;
        }
        requireTimeSlot(slotId);
        scheduler.assignSlot(courseId, slotId);
        out.println("Scheduled " + courseId + " in " + slotId + ".");
    }

    /** Runs a scripted end-to-end demonstration using freshly created service instances. */
    private void runFullDemo() {
        CampusNavigationService demoNavigation = new CampusNavigationService();
        addCampusData(demoNavigation, new ArrayList<>());
        Route route = demoNavigation.findRoute(LIBRARY, ENGINEERING);

        ResourceService demoResources = new ResourceService();
        addResourceData(demoResources);

        BookingService demoBookings = new BookingService(demoResources);
        addBookingStudents(demoBookings);
        Map<String, TimeSlot> demoSlots = createTimeSlots();
        TimeSlot firstSlot = demoSlots.get("TS-1");

        CourseScheduler demoScheduler = new CourseScheduler(demoResources);
        addSchedulingData(demoScheduler, demoSlots);

        out.println("Full demo");
        out.println("1. Campus navigation");
        out.println("   Shortest route: " + demoNavigation.describeRoute(route));
        out.println("   Total distance: " + route.getTotalDistance() + " m");

        out.println("2. Resource management");
        printResources("   Name contains 'lab'", demoResources.searchByName("lab"));
        printResources("   Capacity at least 35", demoResources.searchByCapacityAtLeast(35));

        out.println("3. Room booking");
        Booking first = demoBookings.requestBooking(
                "S-1", LAB_A, firstSlot, Priority.NORMAL);
        Booking second = demoBookings.requestBooking(
                "S-2", LAB_A, firstSlot, Priority.HIGH);
        out.println("   Request 1: " + first.getId() + " " + first.getStatus());
        out.println("   Request 2: " + second.getId() + " " + second.getStatus());
        Optional<Booking> promoted = demoBookings.cancelBooking(first.getId());
        Booking promotedBooking = promoted.orElseThrow();
        out.println("   Cancelled " + first.getId() + "; promoted " + promotedBooking.getId()
                + " for " + promotedBooking.getStudentId() + " ("
                + promotedBooking.getStatus() + ")");

        out.println("4. Course scheduling");
        demoScheduler.assignSlot("CS101", "TS-1");
        try {
            demoScheduler.assignSlot("CS102", "TS-2");
            out.println("   Unexpected: CS102 in TS-2 was accepted");
        } catch (InvalidOperationException exception) {
            out.println("   Rejected CS102 in TS-2: " + exception.getMessage());
        }
        demoScheduler.assignSlot("CS102", "TS-3");
        out.println("   Accepted CS102 in TS-3; scheduled slots: "
                + demoScheduler.timetable().size());
    }

    private TimeSlot requireTimeSlot(String slotId) {
        TimeSlot slot = timeSlots.get(slotId);
        if (slot == null) {
            throw new NotFoundException("time slot", slotId);
        }
        return slot;
    }

    /**
     * Resolves either a 1-based list number or a raw id. Unrecognized input is
     * returned unchanged so that the service layer can report the error.
     */
    private String chooseId(String prompt, List<String> ids) {
        String input = readLine(prompt);
        if (input == null || ids.contains(input)) {
            return input;
        }
        try {
            int index = Integer.parseInt(input);
            if (index >= 1 && index <= ids.size()) {
                return ids.get(index - 1);
            }
        } catch (NumberFormatException ignored) {
            // not a number, so treat the input as a raw id
        }
        return input;
    }

    private void printNumbered(List<String> labels) {
        for (int i = 0; i < labels.size(); i++) {
            out.println((i + 1) + ". " + labels.get(i));
        }
    }

    private List<String> buildingIds() {
        List<String> ids = new ArrayList<>();
        for (Building building : buildings) {
            ids.add(building.getId());
        }
        return ids;
    }

    private List<Resource> printResourceChoices() {
        List<Resource> all = resources.getAll();
        all.sort(Comparator.comparing(Resource::getId));
        for (int i = 0; i < all.size(); i++) {
            Resource resource = all.get(i);
            out.println((i + 1) + ". " + resource + " in " + resource.getBuildingId());
        }
        return all;
    }

    private static List<String> idsOfResources(List<Resource> list) {
        List<String> ids = new ArrayList<>();
        for (Resource resource : list) {
            ids.add(resource.getId());
        }
        return ids;
    }

    private List<String> printTimeSlotChoices() {
        List<String> ids = new ArrayList<>(timeSlots.keySet());
        for (int i = 0; i < ids.size(); i++) {
            TimeSlot slot = timeSlots.get(ids.get(i));
            out.println((i + 1) + ". " + slot.getId() + " - "
                    + slot.getStart().toLocalDate() + " "
                    + slot.getStart().toLocalTime() + "-" + slot.getEnd().toLocalTime());
        }
        return ids;
    }

    private String buildingName(String id) {
        for (Building building : buildings) {
            if (building.getId().equals(id)) {
                return building.getName();
            }
        }
        return id;
    }

    private void printResources(List<Resource> matches) {
        if (matches.isEmpty()) {
            out.println("No resources found.");
            return;
        }
        for (Resource resource : matches) {
            out.println(resource);
        }
    }

    private void printResources(String label, List<Resource> matches) {
        out.print(label + ":");
        if (matches.isEmpty()) {
            out.println(" none");
            return;
        }
        List<String> values = new ArrayList<>();
        for (Resource resource : matches) {
            values.add(resource.getId() + " " + resource.getName());
        }
        out.println(" " + String.join(", ", values));
    }

    private String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        if (!input.hasNextLine()) {
            running = false;
            return null;
        }
        return input.nextLine().trim();
    }

    private static void addCampusData(CampusNavigationService service,
                                      List<Building> buildings) {
        List<Building> samples = List.of(
                new Building(LIBRARY, "Library", "Central library and study rooms"),
                new Building(ENGINEERING, "Engineering Hall", "Engineering labs and lecture rooms"),
                new Building(SCIENCE, "Science Block", "Science labs and classrooms"),
                new Building(STUDENT_CENTER, "Student Center", "Student services and common areas"),
                new Building(ARTS, "Arts Building", "Studios, design rooms and lecture theatre"),
                new Building(BUSINESS, "Business School", "Business classrooms and offices"),
                new Building(MEDICAL, "Medical Center", "Campus clinic and health rooms"),
                new Building(RESIDENCE, "Student Residences", "Campus housing and common rooms"));
        for (Building building : samples) {
            service.addBuilding(building);
            buildings.add(building);
        }
        service.addPath(LIBRARY, SCIENCE, 120);
        service.addPath(SCIENCE, ENGINEERING, 130);
        service.addPath(LIBRARY, STUDENT_CENTER, 150);
        service.addPath(STUDENT_CENTER, ENGINEERING, 200);
        service.addPath(SCIENCE, STUDENT_CENTER, 180);
        service.addPath(LIBRARY, ARTS, 90);
        service.addPath(ARTS, STUDENT_CENTER, 110);
        service.addPath(BUSINESS, ENGINEERING, 80);
        service.addPath(BUSINESS, STUDENT_CENTER, 140);
        service.addPath(SCIENCE, MEDICAL, 100);
        service.addPath(MEDICAL, STUDENT_CENTER, 210);
        service.addPath(RESIDENCE, STUDENT_CENTER, 70);
        service.addPath(RESIDENCE, ARTS, 160);
    }

    private static void addResourceData(ResourceService service) {
        service.addResource(new Resource(
                LAB_A, "Lab A", ResourceType.LAB, 30, ENGINEERING));
        service.addResource(new Resource(
                CLASSROOM_12, "Classroom 12", ResourceType.CLASSROOM, 40, SCIENCE));
        service.addResource(new Resource(
                STUDY_ROOM_3, "Study Room 3", ResourceType.STUDY_ROOM, 6, LIBRARY));
        service.addResource(new Resource(
                LAB_B, "Lab B", ResourceType.LAB, 25, ENGINEERING));
        service.addResource(new Resource(
                "R-105", "Classroom 14", ResourceType.CLASSROOM, 28, SCIENCE));
        service.addResource(new Resource(
                "R-106", "Study Room 5", ResourceType.STUDY_ROOM, 8, LIBRARY));
        service.addResource(new Resource(
                "R-107", "Design Studio 1", ResourceType.CLASSROOM, 24, ARTS));
        service.addResource(new Resource(
                "R-108", "Seminar Room 1", ResourceType.CLASSROOM, 30, BUSINESS));
        service.addResource(new Resource(
                "R-109", "Meeting Room 1", ResourceType.STUDY_ROOM, 10, STUDENT_CENTER));
        service.addResource(new Resource(
                "R-110", "Physics Practical Room", ResourceType.LAB, 25, SCIENCE));
        service.addResource(new Resource(
                "R-111", "Optics Room", ResourceType.LAB, 20, SCIENCE));
    }

    private static List<String> addBookingStudents(BookingService service) {
        List<String> ids = List.of("S-1", "S-2", "S-3", "S-4", "S-5");
        for (String id : ids) {
            service.addStudent(id);
        }
        return ids;
    }

    private static Map<String, TimeSlot> createTimeSlots() {
        LocalDateTime day = LocalDateTime.of(2026, 9, 7, 0, 0);
        LocalDateTime nextDay = day.plusDays(1);
        Map<String, TimeSlot> slots = new LinkedHashMap<>();
        slots.put("TS-1", new TimeSlot("TS-1",
                day.withHour(9), day.withHour(10).withMinute(30)));
        slots.put("TS-2", new TimeSlot("TS-2",
                day.withHour(10), day.withHour(11).withMinute(30)));
        slots.put("TS-3", new TimeSlot("TS-3",
                day.withHour(13), day.withHour(14).withMinute(30)));
        slots.put("TS-4", new TimeSlot("TS-4",
                day.withHour(15), day.withHour(16).withMinute(30)));
        slots.put("TS-5", new TimeSlot("TS-5",
                day.withHour(16), day.withHour(17).withMinute(30)));
        slots.put("TS-6", new TimeSlot("TS-6",
                nextDay.withHour(9), nextDay.withHour(10).withMinute(30)));
        slots.put("TS-7", new TimeSlot("TS-7",
                nextDay.withHour(11), nextDay.withHour(12).withMinute(30)));
        slots.put("TS-8", new TimeSlot("TS-8",
                nextDay.withHour(14), nextDay.withHour(15).withMinute(30)));
        return slots;
    }

    private static void addSchedulingData(CourseScheduler scheduler,
                                          Map<String, TimeSlot> slots) {
        scheduler.addCourse(new Course("CS101", "Data Structures", 60));
        scheduler.addCourse(new Course("CS102", "Algorithms", 45));
        scheduler.addCourse(new Course("MATH201", "Linear Algebra", 80));
        scheduler.addCourse(new Course("CS103", "Operating Systems", 55));
        scheduler.addCourse(new Course("CS201", "Database Systems", 50));
        scheduler.addCourse(new Course("MATH101", "Calculus I", 90));
        scheduler.addCourse(new Course("ENG101", "Academic Writing", 40));
        scheduler.addCourse(new Course("PHY101", "Physics I", 70));
        for (TimeSlot slot : slots.values()) {
            scheduler.addSlot(slot);
        }
        scheduler.addStudent(new Student("S-1", "Student 1"));
        scheduler.addStudent(new Student("S-2", "Student 2"));
        scheduler.addStudent(new Student("S-3", "Student 3"));
        scheduler.addStudent(new Student("S-4", "Student 4"));
        scheduler.addStudent(new Student("S-5", "Student 5"));
    }
}
