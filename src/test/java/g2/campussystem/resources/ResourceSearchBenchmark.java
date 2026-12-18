/*
 * Microbenchmark entry point that compares linear and binary resource searches across
 * increasing input sizes.
 */
package g2.campussystem.resources;

import g2.campussystem.shared.Resource;
import g2.campussystem.shared.ResourceType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Benchmarks linear and binary search on sorted resource lists to illustrate how their
 * measured cost changes with input size.
 *
 * @author Zainab Almahdi 202302211
 */
public final class ResourceSearchBenchmark {

    private static volatile int resultSink;

    private ResourceSearchBenchmark() {
    }

    public static void main(String[] args) {
        System.out.println("Java: " + System.getProperty("java.version"));
        System.out.println("OS: " + System.getProperty("os.name")
                + " " + System.getProperty("os.arch"));
        System.out.println("CPU: " + System.getenv("PROCESSOR_IDENTIFIER"));
        System.out.println("Available processors: "
                + Runtime.getRuntime().availableProcessors());
        System.out.println();
        System.out.println("Resources,Linear search (us/op),Binary search (us/op)");

        for (int count : new int[] {100, 1_000, 10_000}) {
            List<Resource> resources = createResources(count);
            Comparator<Resource> byCapacity =
                    Comparator.comparingInt(Resource::getCapacity);
            resources.sort(byCapacity);

            Resource target = resources.get(resources.size() - 1);
            Predicate<Resource> isTarget =
                    resource -> resource.getCapacity() == target.getCapacity();

            int linearWarmup = Math.max(100, 300_000 / count);
            int linearRuns = Math.max(100, 3_000_000 / count);
            int binaryWarmup = 20_000;
            int binaryRuns = 100_000;

            for (int i = 0; i < linearWarmup; i++) {
                resultSink = LinearSearch.indexOf(resources, isTarget);
            }
            for (int i = 0; i < binaryWarmup; i++) {
                resultSink = BinarySearch.indexOf(resources, byCapacity, target);
            }

            double[] linearTimes = new double[5];
            double[] binaryTimes = new double[5];

            for (int round = 0; round < 5; round++) {
                linearTimes[round] =
                        timeLinear(resources, isTarget, linearRuns);
                binaryTimes[round] =
                        timeBinary(resources, byCapacity, target, binaryRuns);
            }

            System.out.printf(
                    Locale.ROOT,
                    "%d,%.3f,%.3f%n",
                    count,
                    median(linearTimes),
                    median(binaryTimes));
        }
    }

    private static List<Resource> createResources(int count) {
        List<Resource> resources = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            resources.add(new Resource(
                    "R-" + i,
                    "Resource " + i,
                    ResourceType.LAB,
                    i,
                    "B-ENG"));
        }
        return resources;
    }

    private static double timeLinear(
            List<Resource> resources,
            Predicate<Resource> condition,
            int runs) {
        long start = System.nanoTime();
        for (int i = 0; i < runs; i++) {
            resultSink = LinearSearch.indexOf(resources, condition);
        }
        return (System.nanoTime() - start) / (double) runs / 1_000.0;
    }

    private static double timeBinary(
            List<Resource> resources,
            Comparator<Resource> comparator,
            Resource target,
            int runs) {
        long start = System.nanoTime();
        for (int i = 0; i < runs; i++) {
            resultSink = BinarySearch.indexOf(resources, comparator, target);
        }
        return (System.nanoTime() - start) / (double) runs / 1_000.0;
    }

    private static double median(double[] values) {
        Arrays.sort(values);
        return values[values.length / 2];
    }
}