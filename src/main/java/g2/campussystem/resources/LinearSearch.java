/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package g2.campussystem.resources;

import g2.campussystem.shared.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Linear search operations over resources.
 * Each search takes O(n) time, where n is the number of resources.
 */
/**
 *
 * @author Zainab Almahdi 202302211
 */
public final class LinearSearch {

    private LinearSearch() {
    }

    /** Returns the index of the first resource matching the condition, or -1. */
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

    /** Returns all resources matching the condition, in their original order. */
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

    /** Returns the first resource whose name exactly matches {@code name}. */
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
