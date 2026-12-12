/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package g2.campussystem.resources;

import g2.campussystem.shared.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 *
 * @author Zainab Almahdi 202302211
 */

/**
 * A node-based binary search tree indexed by category name.
 *
 * Categories use case-sensitive alphabetical order. Inserting a resource
 * into an existing category appends it to that category's resource list.
 *
 * Insert, search and delete are O(log n) on average and O(n) in the worst
 * case. Sorted insertions can skew the tree and cause the worst case.
 * Here, n is the number of distinct categories.
 */

public final class ResourceBST {

    private Node root;
    private int size;

    /** Adds a resource to its category, creating the category if needed. */
    public void insert(String category, Resource resource) {
        requireCategory(category);
        Objects.requireNonNull(resource, "resource");
        root = insert(root, category, resource);
    }

    /** Returns a copy of the resources in the category, or an empty list. */
    public List<Resource> search(String category) {
        requireCategory(category);
        Node node = findNode(category);
        if (node == null) {
            return List.of();
        }
        return new ArrayList<>(node.resources);
    }

    /** Removes the category and its resources; returns false if it was absent. */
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

    /** Returns category names in alphabetical order. */
    public List<String> inOrder() {
        List<String> categories = new ArrayList<>(size);
        collectInOrder(root, categories);
        return categories;
    }

    /** Returns the number of distinct categories in the tree. */
    public int size() {
        return size;
    }

    /** Returns the tree height in nodes: empty tree is 0 and a leaf is 1. */
    public int height() {
        return height(root);
    }

    /** Returns category names from {@code from} to {@code to}, inclusive. */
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