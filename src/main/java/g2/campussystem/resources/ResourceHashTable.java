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

/**
 *
 * @author Zainab Almahdi 202302211
 */

/**
 * Stores resources in a custom hash table using separate chaining.
 *
 * Average operation time is O(1); worst case is O(n).
 * Rehashing takes O(n) and occurs when an insertion would raise
 * the load factor reaches or exceeds 0.75.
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

    /** Adds a resource or replaces the value for an existing key. */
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

    /** Returns the value for a key, or Optional.empty() if it is missing. */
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

    /** Removes and returns a value, or Optional.empty() if the key is missing. */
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

    /** Returns a snapshot of the keys currently in the table. */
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

    /** Polynomial rolling hash, reduced to the current bucket range. */
    private static int bucketIndex(String key, int capacity) {
        long hash = 0;

        for (int i = 0; i < key.length(); i++) {
            hash = (hash * 31 + key.charAt(i)) % capacity;
        }

        return (int) hash;
    }

    /** One entry in a bucket's linked chain. */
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
