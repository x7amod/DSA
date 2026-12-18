package g2.campussystem.resources;

import g2.campussystem.shared.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A node-based binary search tree that indexes resources by category name.
 * Categories follow case-sensitive alphabetical order, and inserting a
 * resource into an existing category appends it to that category's resource
 * list rather than creating a new node. Insertion, search, and deletion take
 * O(log n) time on average and O(n) in the worst case, where n is the number
 * of distinct categories; sorted insertions can skew the tree and trigger that
 * worst case.
 *
 * @author Zainab Almahdi 202302211
 */
public final class ResourceBST {

    private Node root;
    private int size;

    /**
     * Adds a resource to the given category, creating the category node if it
     * does not already exist. The category must be non-null and not blank.
     */
    public void insert(String category, Resource resource) {
        requireCategory(category);
        Objects.requireNonNull(resource, "resource");
        root = insert(root, category, resource);
    }

    /**
     * Returns a copy of the resources stored in the given category, or an empty
     * list if the category is absent.
     */
    public List<Resource> search(String category) {
        requireCategory(category);
        Node node = findNode(category);
        if (node == null) {
            return List.of();
        }
        return new ArrayList<>(node.resources);
    }

    /**
     * Removes a category together with all of its resources. Returns true if
     * the category existed and was removed, or false if it was absent.
     */
    public boolean delete(String category) {
        requireCategory(category);
        boolean[] deleted = {false};
        root = delete(root, category, deleted);
        if (deleted[0]) {
            size--;
        }
        return deleted[0];
    }

    public boolean contains(String category) {
        requireCategory(category);
        return findNode(category) != null;
    }

    /**
     * Returns the category names in alphabetical order, produced by an
     * in-order traversal of the tree.
     */
    public List<String> inOrder() {
        List<String> categories = new ArrayList<>(size);
        collectInOrder(root, categories);
        return categories;
    }

    /** Returns the number of distinct categories currently stored in the tree. */
    public int size() {
        return size;
    }

    /**
     * Returns the height of the tree measured in nodes, so an empty tree has
     * height 0 and a single leaf has height 1.
     */
    public int height() {
        return height(root);
    }

    /**
     * Returns the category names that fall between from and to in alphabetical
     * order, including both endpoints. If from sorts after to, the range is
     * empty and an empty list is returned.
     */
    public List<String> rangeQuery(String from, String to) {
        requireCategory(from);
        requireCategory(to);

        List<String> matches = new ArrayList<>();
        if (from.compareTo(to) > 0) {
            return matches;
        }

        collectRange(root, from, to, matches);
        return matches;
    }

    private Node insert(Node node, String category, Resource resource) {
        if (node == null) {
            size++;
            return new Node(category, resource);
        }

        int comparison = category.compareTo(node.category);
        if (comparison < 0) {
            node.left = insert(node.left, category, resource);
        } else if (comparison > 0) {
            node.right = insert(node.right, category, resource);
        } else {
            node.resources.add(resource);
        }

        return node;
    }

    private Node delete(Node node, String category, boolean[] deleted) {
        if (node == null) {
            return null;
        }

        int comparison = category.compareTo(node.category);
        if (comparison < 0) {
            node.left = delete(node.left, category, deleted);
        } else if (comparison > 0) {
            node.right = delete(node.right, category, deleted);
        } else {
            deleted[0] = true;

            if (node.left == null) {
                return node.right;
            }
            if (node.right == null) {
                return node.left;
            }

            Node successor = minimum(node.right);
            node.category = successor.category;
            node.resources = successor.resources;
            node.right = removeMinimum(node.right);
        }

        return node;
    }

    private Node findNode(String category) {
        Node current = root;

        while (current != null) {
            int comparison = category.compareTo(current.category);
            if (comparison == 0) {
                return current;
            }
            current = comparison < 0 ? current.left : current.right;
        }

        return null;
    }

    private static Node minimum(Node node) {
        Node current = node;
        while (current.left != null) {
            current = current.left;
        }
        return current;
    }

    private static Node removeMinimum(Node node) {
        if (node.left == null) {
            return node.right;
        }
        node.left = removeMinimum(node.left);
        return node;
    }

    private static void collectInOrder(Node node, List<String> categories) {
        if (node == null) {
            return;
        }
        collectInOrder(node.left, categories);
        categories.add(node.category);
        collectInOrder(node.right, categories);
    }

    private static void collectRange(
            Node node, String from, String to, List<String> matches) {
        if (node == null) {
            return;
        }

        if (from.compareTo(node.category) < 0) {
            collectRange(node.left, from, to, matches);
        }

        if (from.compareTo(node.category) <= 0
                && node.category.compareTo(to) <= 0) {
            matches.add(node.category);
        }

        if (node.category.compareTo(to) < 0) {
            collectRange(node.right, from, to, matches);
        }
    }

    private static int height(Node node) {
        if (node == null) {
            return 0;
        }
        return 1 + Math.max(height(node.left), height(node.right));
    }

    private static void requireCategory(String category) {
        Objects.requireNonNull(category, "category");
        if (category.isBlank()) {
            throw new IllegalArgumentException("category must not be blank");
        }
    }

    private static final class Node {
        private String category;
        private List<Resource> resources;
        private Node left;
        private Node right;

        private Node(String category, Resource resource) {
            this.category = category;
            this.resources = new ArrayList<>();
            this.resources.add(resource);
        }
    }
}