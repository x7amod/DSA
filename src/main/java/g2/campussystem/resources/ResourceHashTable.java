package g2.campussystem.resources;
import g2.campussystem.shared.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Stores resources in a custom hash table that resolves collisions by
 * separate chaining. Keys are hashed to a bucket index, and each bucket holds
 * a linked list of entries, so operations take O(1) time on average and O(n)
 * in the worst case. When an insertion would make the load factor reach or
 * exceed 0.75, the table doubles its bucket array and rehashes all entries, an
 * operation that takes O(n) time.
 *
 * @author Zainab Almahdi 202302211
 */
public final class ResourceHashTable {

    private static final int DEFAULT_CAPACITY = 16;
    private static final double MAX_LOAD_FACTOR = 0.75;

    private Node[] buckets;
    private int size;

    public ResourceHashTable() {
        this(DEFAULT_CAPACITY);
    }

    public ResourceHashTable(int initialCapacity) {
        if (initialCapacity <= 0) {
            throw new IllegalArgumentException("initialCapacity must be positive");
        }
        buckets = new Node[initialCapacity];
    }

    /**
     * Adds a resource under the given key, or replaces the value already stored
     * for that key. The key must match the resource's id, and neither argument
     * may be null. When inserting a new entry would reach or exceed the 0.75
     * load factor threshold, the table rehashes before placing the entry.
     */
    public void put(String key, Resource value) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");

        if (!key.equals(value.getId())) {
            throw new IllegalArgumentException("key must match the resource id");
        }

        int index = bucketIndex(key, buckets.length);

        for (Node node = buckets[index]; node != null; node = node.next) {
            if (node.key.equals(key)) {
                node.value = value;
                return;
            }
        }

        if ((size + 1.0) / buckets.length >= MAX_LOAD_FACTOR) {
            rehash();
            index = bucketIndex(key, buckets.length);
        }

        buckets[index] = new Node(key, value, buckets[index]);
        size++;
    }

    /**
     * Returns the resource stored under the given key, or an empty Optional if
     * the key is not present.
     */
    public Optional<Resource> get(String key) {
        Objects.requireNonNull(key, "key");

        for (Node node = buckets[bucketIndex(key, buckets.length)];
                node != null;
                node = node.next) {
            if (node.key.equals(key)) {
                return Optional.of(node.value);
            }
        }

        return Optional.empty();
    }

    /**
     * Removes the entry for the given key and returns its resource, or an empty
     * Optional if the key is not present.
     */
    public Optional<Resource> remove(String key) {
        Objects.requireNonNull(key, "key");

        int index = bucketIndex(key, buckets.length);
        Node previous = null;
        Node current = buckets[index];

        while (current != null) {
            if (current.key.equals(key)) {
                if (previous == null) {
                    buckets[index] = current.next;
                } else {
                    previous.next = current.next;
                }

                size--;
                return Optional.of(current.value);
            }

            previous = current;
            current = current.next;
        }

        return Optional.empty();
    }

    public boolean containsKey(String key) {
        Objects.requireNonNull(key, "key");

        for (Node node = buckets[bucketIndex(key, buckets.length)];
                node != null;
                node = node.next) {
            if (node.key.equals(key)) {
                return true;
            }
        }

        return false;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /**
     * Returns a snapshot list of the keys currently stored in the table, which
     * is unaffected by later changes to the table.
     */
    public List<String> keys() {
        List<String> result = new ArrayList<>(size);

        for (Node bucket : buckets) {
            for (Node node = bucket; node != null; node = node.next) {
                result.add(node.key);
            }
        }

        return result;
    }

    public void clear() {
        buckets = new Node[DEFAULT_CAPACITY];
        size = 0;
    }

    public double loadFactor() {
        return (double) size / buckets.length;
    }

    private void rehash() {
        Node[] oldBuckets = buckets;
        buckets = new Node[Math.multiplyExact(oldBuckets.length, 2)];

        for (Node bucket : oldBuckets) {
            Node node = bucket;

            while (node != null) {
                Node next = node.next;
                int index = bucketIndex(node.key, buckets.length);
                node.next = buckets[index];
                buckets[index] = node;
                node = next;
            }
        }
    }

    /**
     * Computes a polynomial rolling hash of the key and reduces it to an index
     * within the current bucket range.
     */
    private static int bucketIndex(String key, int capacity) {
        long hash = 0;

        for (int i = 0; i < key.length(); i++) {
            hash = (hash * 31 + key.charAt(i)) % capacity;
        }

        return (int) hash;
    }

    /** Represents one entry in a bucket's linked chain. */
    private static final class Node {
        private final String key;
        private Resource value;
        private Node next;

        private Node(String key, Resource value, Node next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }
}
