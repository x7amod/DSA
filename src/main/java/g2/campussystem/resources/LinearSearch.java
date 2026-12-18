package g2.campussystem.resources;

import g2.campussystem.shared.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Provides linear search operations over an arbitrary list of resources. Each
 * operation scans the list from the beginning until the condition is met, so a
 * search takes O(n) time in the worst case, where n is the number of
 * resources, and no particular ordering of the input is required.
 *
 * @author Zainab Almahdi 202302211
 */
public final class LinearSearch {

    private LinearSearch() {
    }

    /**
     * Returns the index of the first resource that satisfies the given
     * condition, or -1 if no resource matches.
     */
    public static int indexOf(List<Resource> resources, Predicate<Resource> condition) {
        Objects.requireNonNull(resources, "resources");
        Objects.requireNonNull(condition, "condition");

        for (int i = 0; i < resources.size(); i++) {
            if (condition.test(resources.get(i))) {
                return i;
            }
        }

        return -1;
    }

    /**
     * Returns a new list containing every resource that satisfies the given
     * condition, preserving the original order of the input.
     */
    public static List<Resource> findAll(
            List<Resource> resources, Predicate<Resource> condition) {
        Objects.requireNonNull(resources, "resources");
        Objects.requireNonNull(condition, "condition");

        List<Resource> matches = new ArrayList<>();
        for (Resource resource : resources) {
            if (condition.test(resource)) {
                matches.add(resource);
            }
        }

        return matches;
    }

    /**
     * Returns the first resource whose name exactly matches the given name, or
     * an empty Optional if no such resource exists.
     */
    public static Optional<Resource> findFirstByName(
            List<Resource> resources, String name) {
        Objects.requireNonNull(resources, "resources");
        Objects.requireNonNull(name, "name");

        for (Resource resource : resources) {
            if (resource.getName().equals(name)) {
                return Optional.of(resource);
            }
        }

        return Optional.empty();
    }
}
