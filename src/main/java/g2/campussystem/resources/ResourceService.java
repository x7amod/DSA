package g2.campussystem.resources;

import g2.campussystem.shared.DuplicateIdException;
import g2.campussystem.shared.NotFoundException;
import g2.campussystem.shared.Resource;
import g2.campussystem.shared.ResourceType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Coordinates resource storage and the lookup indexes built over it. Lookups
 * by id use the hash table and take O(1) time on average. Adding a category to
 * the binary search tree takes O(log C) time on average and O(C) in the worst
 * case, where C is the number of categories. Updating or removing a resource
 * also scans that category's resource list, and capacity searches sort a copy
 * on demand, which takes O(n log n) time.
 *
 * @author Zainab Almahdi 202302211
 */
public final class ResourceService implements ResourceRepository {

    private static final Comparator<Resource> BY_CAPACITY =
            ResourceComparators.byCapacityAsc();

    private final ResourceHashTable resourcesById = new ResourceHashTable();
    private final ResourceBST resourcesByCategory = new ResourceBST();

    public void addResource(Resource resource) {
        validateResource(resource);

        String id = resource.getId();
        if (resourcesById.containsKey(id)) {
            throw new DuplicateIdException(id);
        }

        Resource stored = copyOf(resource);
        resourcesById.put(id, stored);
        resourcesByCategory.insert(categoryKey(stored), stored);
    }

    public void updateResource(Resource resource) {
        validateResource(resource);

        String id = resource.getId();
        Resource previous = requireStored(id);

        Resource replacement = copyOf(resource);
        replacement.setAvailable(previous.isAvailable());
        replacement.setBookingCount(previous.getBookingCount());

        removeFromCategoryIndex(previous);
        resourcesById.put(id, replacement);
        resourcesByCategory.insert(categoryKey(replacement), replacement);
    }

    public void removeResource(String id) {
        Objects.requireNonNull(id, "id");
        Resource existing = requireStored(id);

        removeFromCategoryIndex(existing);
        resourcesById.remove(id);
    }

    /**
     * Returns a defensive copy of the resource with the given id, or an empty
     * Optional if the id is absent.
     */
    public Optional<Resource> getById(String id) {
        Objects.requireNonNull(id, "id");
        return resourcesById.get(id).map(ResourceService::copyOf);
    }

    /**
     * Returns every resource whose name contains the query string, ignoring
     * case. The query is trimmed and matched as a case-insensitive substring.
     */
    public List<Resource> searchByName(String name) {
        Objects.requireNonNull(name, "name");
        String query = name.trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) {
            throw new IllegalArgumentException("name must not be blank");
        }

        Predicate<Resource> matches =
                resource -> resource.getName().toLowerCase(Locale.ROOT).contains(query);
        return LinearSearch.findAll(getAll(), matches);
    }

    /**
     * Returns every resource whose capacity is at least the given minimum. The
     * method sorts a defensive copy by capacity on demand, locates the first
     * qualifying resource with binary search, and returns a new list containing
     * all entries from that point onward.
     */
    public List<Resource> searchByCapacityAtLeast(int minimumCapacity) {
        List<Resource> sorted = ResourceComparators.sortResources(getAll(), BY_CAPACITY);

        Optional<Resource> first =
                BinarySearch.firstCapacityAtLeast(sorted, minimumCapacity);
        if (first.isEmpty()) {
            return List.of();
        }

        int firstIndex = BinarySearch.indexOf(sorted, BY_CAPACITY, first.get());
        return new ArrayList<>(sorted.subList(firstIndex, sorted.size()));
    }

    /**
     * Returns every resource ordered according to the given sort key: smallest
     * capacity first, available first, or most booked first. The result is a
     * new list of defensive copies, so stored state and earlier results remain
     * untouched. The sorting logic lives in ResourceComparators; this method
     * only delegates to it. The call takes O(n log n) time.
     */
    public List<Resource> getResourcesSortedBy(SortKey key) {
        Objects.requireNonNull(key, "key");
        return ResourceComparators.sortResources(getAll(), ResourceComparators.forKey(key));
    }

    public List<Resource> resourcesByCategory(String category) {
        String key = categoryKey(category);
        return copyResources(resourcesByCategory.search(key));
    }

    public List<String> categoriesSorted() {
        return resourcesByCategory.inOrder();
    }

    /**
     * Returns a deep defensive copy of all currently stored resources, built by
     * copying each entry indexed by id.
     */
    public List<Resource> getAll() {
        List<Resource> result = new ArrayList<>(resourcesById.size());

        for (String id : resourcesById.keys()) {
            Resource stored = resourcesById.get(id)
                    .orElseThrow(() -> new IllegalStateException(
                            "Resource index is inconsistent for id " + id));
            result.add(copyOf(stored));
        }

        return result;
    }

    public void setAvailability(String resourceId, boolean available) {
        requireStored(resourceId).setAvailable(available);
    }

    /**
     * Increments the resource's booking count, which serves as its popularity
     * value.
     */
    public void incrementPopularity(String resourceId) {
        requireStored(resourceId).incrementBookingCount();
    }

    // Methods required by the ResourceRepository interface delegate to the service API.

    @Override
    public void add(Resource resource) {
        addResource(resource);
    }

    @Override
    public void update(Resource resource) {
        updateResource(resource);
    }

    @Override
    public void remove(String id) {
        removeResource(id);
    }

    @Override
    public Optional<Resource> findById(String id) {
        return getById(id);
    }

    @Override
    public List<Resource> findAll() {
        return getAll();
    }

    @Override
    public boolean contains(String id) {
        Objects.requireNonNull(id, "id");
        return resourcesById.containsKey(id);
    }

    private Resource requireStored(String id) {
        Objects.requireNonNull(id, "id");
        return resourcesById.get(id)
                .orElseThrow(() -> new NotFoundException("resource", id));
    }

    private void removeFromCategoryIndex(Resource resource) {
        String category = categoryKey(resource);
        List<Resource> existing = resourcesByCategory.search(category);

        if (!resourcesByCategory.delete(category)) {
            throw new IllegalStateException(
                    "Category index is inconsistent for " + category);
        }

        for (Resource current : existing) {
            if (!current.getId().equals(resource.getId())) {
                resourcesByCategory.insert(category, current);
            }
        }
    }

    private static void validateResource(Resource resource) {
        Objects.requireNonNull(resource, "resource");
        requireText(resource.getId(), "id");
        requireText(resource.getName(), "name");

        if (resource.getCapacity() <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }

        ResourceType type = Objects.requireNonNull(resource.getType(), "type");
        // ResourceType is an enum, so every non-null value is already a valid category.
        ResourceType.valueOf(type.name());
    }

    private static String categoryKey(Resource resource) {
        return resource.getType().name();
    }

    private static String categoryKey(String category) {
        requireText(category, "category");
        try {
            return ResourceType.valueOf(category.trim().toUpperCase(Locale.ROOT)).name();
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Unknown resource category: " + category,
                    exception);
        }
    }

    private static void requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }

    private static List<Resource> copyResources(List<Resource> resources) {
        List<Resource> copies = new ArrayList<>(resources.size());
        for (Resource resource : resources) {
            copies.add(copyOf(resource));
        }
        return copies;
    }

    private static Resource copyOf(Resource resource) {
        Resource copy = new Resource(
                resource.getId(),
                resource.getName(),
                resource.getType(),
                resource.getCapacity(),
                resource.getBuildingId());
        copy.setAvailable(resource.isAvailable());
        copy.setBookingCount(resource.getBookingCount());
        return copy;
    }
}
