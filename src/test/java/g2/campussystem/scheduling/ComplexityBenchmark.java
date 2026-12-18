package g2.campussystem.scheduling;

import g2.campussystem.resources.ResourceComparators;
import g2.campussystem.resources.ResourceService;
import g2.campussystem.resources.SortKey;
import g2.campussystem.shared.Resource;
import g2.campussystem.shared.ResourceType;
import g2.campussystem.shared.TimeSlot;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Produces empirical timing measurements for the analysis in
 * docs/scheduling-analysis.md. This class is not a unit test: it provides a
 * main method and is ignored by JUnit.
 *
 * <p>Run it from NetBeans by right-clicking the file and choosing Run File,
 * or from a terminal after mvn test-compile:
 * <pre>
 *   java -cp target/classes:target/test-classes g2.campussystem.scheduling.ComplexityBenchmark
 * </pre>
 * The program prints a Markdown table in which each figure is the median of
 * several timed runs after warm-up runs, expressed in milliseconds. The table,
 * together with the printed Java version and machine details, is intended to
 * be pasted into docs/scheduling-analysis.md.
 */
public final class ComplexityBenchmark {

    private static final int[] SIZES = {100, 1_000, 10_000};
    private static final int WARMUP = 5;
    private static final int RUNS = 9;
    private static final LocalDateTime DAY = LocalDateTime.of(2026, 9, 7, 0, 0);

    private ComplexityBenchmark() {
    }

    public static void main(String[] args) {
        System.out.println("Java " + System.getProperty("java.version")
                + " (" + System.getProperty("java.vm.name") + "), "
                + System.getProperty("os.name") + " " + System.getProperty("os.arch") + ", "
                + Runtime.getRuntime().availableProcessors() + " logical CPUs, max heap "
                + Runtime.getRuntime().maxMemory() / (1024 * 1024) + " MB");
        System.out.println("Median of " + RUNS + " runs after " + WARMUP + " warm-ups, in ms.");
        System.out.println();
        System.out.println("| Operation | n=100 | n=1,000 | n=10,000 |");
        System.out.println("|---|---:|---:|---:|");

        row("Merge sort, resources by capacity", n -> {
            List<Resource> resources = resources(n, new Random(1));
            return () -> ResourceComparators.sortResources(
                    resources, ResourceComparators.byCapacityAsc());
        });
        row("Merge sort, resources by popularity (many ties)", n -> {
            List<Resource> resources = resources(n, new Random(2));
            for (Resource resource : resources) {
                resource.setBookingCount(resource.getCapacity() % 7);
            }
            return () -> ResourceComparators.sortResources(
                    resources, ResourceComparators.byPopularityDesc());
        });
        row("ResourceService.getResourcesSortedBy(CAPACITY)", n -> {
            ResourceService service = new ResourceService();
            for (Resource resource : resources(n, new Random(3))) {
                service.addResource(resource);
            }
            return () -> service.getResourcesSortedBy(SortKey.CAPACITY);
        });
        row("DFS recursive, random graph (V=n, E=2n)", n -> {
            CourseConflictGraph graph = randomGraph(n, new Random(4));
            return () -> Dfs.recursive(graph, "v0");
        });
        row("DFS iterative, random graph (V=n, E=2n)", n -> {
            CourseConflictGraph graph = randomGraph(n, new Random(4));
            return () -> Dfs.iterative(graph, "v0");
        });
        row("DFS recursive, chain of n (deepest case)", n -> {
            CourseConflictGraph graph = chain(n);
            return () -> Dfs.recursive(graph, "v0");
        });
        row("DFS iterative, chain of n (deepest case)", n -> {
            CourseConflictGraph graph = chain(n);
            return () -> Dfs.iterative(graph, "v0");
        });
        row("Cycle detection (findCycle), acyclic graph (full scan)", n -> {
            CourseConflictGraph graph = acyclicGraph(n, new Random(5));
            return () -> Dfs.findCycle(graph);
        });
        row("Connected components, random graph", n -> {
            CourseConflictGraph graph = randomGraph(n, new Random(6));
            return () -> Dfs.components(graph);
        });
        row("ConflictDetector.detect (n courses, ~2 overlaps each)", n -> {
            Scenario scenario = scenario(n, new Random(7));
            return () -> ConflictDetector.detect(
                    scenario.courses, scenario.enrollments, scenario.slotByCourse);
        });
        row("ConflictDetector.clusters (detect + DFS components)", n -> {
            Scenario scenario = scenario(n, new Random(8));
            return () -> {
                List<Conflict> conflicts = ConflictDetector.detect(
                        scenario.courses, scenario.enrollments, scenario.slotByCourse);
                ConflictDetector.clusters(scenario.courses, conflicts);
            };
        });
        row("CourseScheduler: add n courses + enroll n students", n -> () -> {
            CourseScheduler scheduler = new CourseScheduler();
            for (int i = 0; i < n; i++) {
                scheduler.addCourse(new Course("C" + i, "Course " + i, 50));
                scheduler.addStudent(new Student("S" + i, "Student " + i));
            }
            for (int i = 0; i < n; i++) {
                scheduler.enroll("S" + i, "C" + i);
            }
        });
        row("CourseScheduler: assignSlot for n courses (no conflicts)", n -> {
            return () -> {
                CourseScheduler scheduler = new CourseScheduler();
                for (int i = 0; i < n; i++) {
                    scheduler.addCourse(new Course("C" + i, "Course " + i, 50));
                    scheduler.addSlot(new TimeSlot("T" + i,
                            DAY.plusHours(i), DAY.plusHours(i).plusMinutes(50)));
                }
                for (int i = 0; i < n; i++) {
                    scheduler.assignSlot("C" + i, "T" + i);
                }
            };
        });
        row("CourseScheduler: conflicts() + timetable() on n scheduled", n -> {
            CourseScheduler scheduler = new CourseScheduler();
            for (int i = 0; i < n; i++) {
                scheduler.addCourse(new Course("C" + i, "Course " + i, 50));
                scheduler.addSlot(new TimeSlot("T" + i,
                        DAY.plusHours(i), DAY.plusHours(i).plusMinutes(50)));
                scheduler.assignSlot("C" + i, "T" + i);
            }
            return () -> {
                scheduler.conflicts();
                scheduler.timetable();
            };
        });
    }

    // Measurement harness

    /** Builds the work for a given size so setup is excluded and only the returned task is timed. */
    private interface Case {
        Runnable prepare(int n);
    }

    private static void row(String label, Case benchmarkCase) {
        StringBuilder line = new StringBuilder("| ").append(label).append(" |");
        for (int n : SIZES) {
            Runnable task = benchmarkCase.prepare(n);
            try {
                for (int i = 0; i < WARMUP; i++) {
                    task.run();
                }
                double[] samples = new double[RUNS];
                for (int i = 0; i < RUNS; i++) {
                    long start = System.nanoTime();
                    task.run();
                    samples[i] = (System.nanoTime() - start) / 1_000_000.0;
                }
                line.append(' ').append(format(median(samples))).append(" |");
            } catch (StackOverflowError overflow) {
                line.append(" StackOverflowError |");
            }
        }
        System.out.println(line);
    }

    /** Computes the median with a small insertion sort, avoiding a library sort for this helper. */
    private static double median(double[] samples) {
        double[] copy = samples.clone();
        for (int i = 1; i < copy.length; i++) {
            double key = copy[i];
            int j = i - 1;
            while (j >= 0 && copy[j] > key) {
                copy[j + 1] = copy[j];
                j--;
            }
            copy[j + 1] = key;
        }
        return copy[copy.length / 2];
    }

    private static String format(double millis) {
        return millis < 0.01 ? "<0.01" : String.format("%.2f", millis);
    }

    // Data generation helpers

    private static List<Resource> resources(int n, Random random) {
        List<Resource> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new Resource("R" + i, "Room " + i, ResourceType.CLASSROOM,
                    1 + random.nextInt(200), "B-1"));
        }
        return list;
    }

    /**
     * Generates a graph in which every vertex is reachable from v0: each new
     * vertex receives an edge from a randomly chosen earlier vertex, which
     * keeps the traversal depth small. Another n random edges are then added,
     * so the edge count is about 2n and a traversal from v0 visits all n
     * vertices.
     */
    private static CourseConflictGraph randomGraph(int n, Random random) {
        CourseConflictGraph graph = new CourseConflictGraph();
        graph.addVertex("v0");
        for (int i = 1; i < n; i++) {
            graph.addEdge("v" + random.nextInt(i), "v" + i);
        }
        for (int i = 0; i < n; i++) {
            graph.addEdge("v" + random.nextInt(n), "v" + random.nextInt(n));
        }
        return graph;
    }

    /** Generates edges that point only from lower to higher indices, ensuring the graph is acyclic and the whole graph is scanned. */
    private static CourseConflictGraph acyclicGraph(int n, Random random) {
        CourseConflictGraph graph = new CourseConflictGraph();
        graph.addVertex("v0");
        for (int i = 1; i < n; i++) {
            graph.addEdge("v" + random.nextInt(i), "v" + i);
        }
        for (int i = 0; i < n; i++) {
            int a = random.nextInt(n);
            int b = random.nextInt(n);
            if (a != b) {
                graph.addEdge("v" + Math.min(a, b), "v" + Math.max(a, b));
            }
        }
        return graph;
    }

    private static CourseConflictGraph chain(int n) {
        CourseConflictGraph graph = new CourseConflictGraph();
        graph.addVertex("v0");
        for (int i = 0; i < n - 1; i++) {
            graph.addEdge("v" + i, "v" + (i + 1));
        }
        return graph;
    }

    private record Scenario(List<Course> courses, List<Enrollment> enrollments,
            Map<String, TimeSlot> slotByCourse) {
    }

    /** Creates n one-hour courses at random start times so that each course overlaps roughly two others. */
    private static Scenario scenario(int n, Random random) {
        List<Course> courses = new ArrayList<>(n);
        List<Enrollment> enrollments = new ArrayList<>();
        Map<String, TimeSlot> slotByCourse = new HashMap<>();
        for (int i = 0; i < n; i++) {
            String id = "C" + i;
            courses.add(new Course(id, "Course " + i, 50));
            LocalDateTime start = DAY.plusMinutes(random.nextInt(n * 30));
            slotByCourse.put(id, new TimeSlot("T" + i, start, start.plusMinutes(60)));
            for (int s = 0; s < 3; s++) {
                enrollments.add(new Enrollment("S" + random.nextInt(n), id));
            }
        }
        return new Scenario(courses, enrollments, slotByCourse);
    }
}
