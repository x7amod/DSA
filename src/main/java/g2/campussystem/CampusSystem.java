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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Scanner;

/**
 * Basic menu-driven CLI for the campus system. It seeds sample campus data and
 * delegates every action to the module services. No algorithms are implemented
 * here, nothing is coloured, and errors are printed as plain messages.
 */
public final class CampusSystem {

    private static final String LIBRARY = "B-LIB";
    private static final String ENGINEERING = "B-ENG";
    private static final String SCIENCE = "B-SCI";
    private static final String STUDENT_CENTER = "B-STU";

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
        addBookingStudents(bookings);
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
                    case "4" -> goBack();
                    case "5" -> showHistory();
                    case "6" -> searchResources();
                    case "7" -> requestBooking();
                    case "8" -> cancelBooking();
                    case "9" -> scheduleCourse();
                    case "10" -> runFullDemo();
                    case "0" -> {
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
        out.println("4. Go back");
        out.println("5. Show visit history");
        out.println("6. Search resources");
        out.println("7. Request a booking");
        out.println("8. Cancel a booking");
        out.println("9. Schedule a course");
        out.println("10. Run full demo");
        out.println("0. Exit");
    }

    private void listBuildings() {
        for (Building building : buildings) {
            out.println(building.getId() + " - " + building.getName());
        }
    }

    private void findRoute() {
        String fromId = readLine("From building id: ");
        if (fromId == null) {
            return;
        }
        String toId = readLine("To building id: ");
        if (toId == null) {
            return;
        }
        Route route = navigation.findRoute(fromId, toId);
        out.println(navigation.describeRoute(route));
    }

    private void walkTo() {
        String buildingId = readLine("Building id: ");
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
        String studentId = readLine("Student id: ");
        if (studentId == null) {
            return;
        }
        String resourceId = readLine("Resource id: ");
        if (resourceId == null) {
            return;
        }
        String slotId = readLine("Time slot id: ");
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
        String bookingId = readLine("Booking id: ");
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
        String courseId = readLine("Course id: ");
        if (courseId == null) {
            return;
        }
        String slotId = readLine("Time slot id: ");
        if (slotId == null) {
            return;
        }
        requireTimeSlot(slotId);
        scheduler.assignSlot(courseId, slotId);
        out.println("Scheduled " + courseId + " in " + slotId + ".");
    }

    /** Runs the scripted end-to-end flow on fresh service instances. */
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
                new Building(STUDENT_CENTER, "Student Center", "Student services and common areas"));
        for (Building building : samples) {
            service.addBuilding(building);
            buildings.add(building);
        }
        service.addPath(LIBRARY, SCIENCE, 120);
        service.addPath(SCIENCE, ENGINEERING, 130);
        service.addPath(LIBRARY, STUDENT_CENTER, 150);
        service.addPath(STUDENT_CENTER, ENGINEERING, 200);
        service.addPath(SCIENCE, STUDENT_CENTER, 180);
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
    }

    private static void addBookingStudents(BookingService service) {
        service.addStudent("S-1");
        service.addStudent("S-2");
        service.addStudent("S-3");
    }

    private static Map<String, TimeSlot> createTimeSlots() {
        LocalDateTime day = LocalDateTime.of(2026, 9, 7, 0, 0);
        Map<String, TimeSlot> slots = new LinkedHashMap<>();
        slots.put("TS-1", new TimeSlot("TS-1",
                day.withHour(9), day.withHour(10).withMinute(30)));
        slots.put("TS-2", new TimeSlot("TS-2",
                day.withHour(10), day.withHour(11).withMinute(30)));
        slots.put("TS-3", new TimeSlot("TS-3",
                day.withHour(13), day.withHour(14).withMinute(30)));
        slots.put("TS-4", new TimeSlot("TS-4",
                day.withHour(15), day.withHour(16).withMinute(30)));
        return slots;
    }

    private static void addSchedulingData(CourseScheduler scheduler,
                                          Map<String, TimeSlot> slots) {
        scheduler.addCourse(new Course("CS101", "Data Structures", 60));
        scheduler.addCourse(new Course("CS102", "Algorithms", 45));
        scheduler.addCourse(new Course("MATH201", "Linear Algebra", 80));
        for (TimeSlot slot : slots.values()) {
            scheduler.addSlot(slot);
        }
        scheduler.addStudent(new Student("S-1", "Student 1"));
        scheduler.addStudent(new Student("S-2", "Student 2"));
    }
}
