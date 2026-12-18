/*
 * Tests for ResourceBST covering insertion into duplicate category nodes, traversal order,
 * range queries, deletion cases and tree height under sorted input.
 */
package g2.campussystem.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import g2.campussystem.shared.Resource;
import g2.campussystem.shared.ResourceType;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertSame;
/**
 * Verifies binary search tree behavior for resource categories, including in-order traversal,
 * inclusive range queries, deletion of nodes with different child counts and shape under
 * sorted insertion.
 *
 * @author Zainab Almahdi 202302211
 */

class ResourceBSTTest {

    @Test
    void duplicateCategoryAddsResourceToSameNode() {
        Resource first = resource("R-1");
        Resource second = resource("R-2");
        ResourceBST tree = new ResourceBST();

        tree.insert("Labs", first);
        tree.insert("Labs", second);

        assertEquals(1, tree.size());
        assertEquals(List.of(first, second), tree.search("Labs"));
    }

    @Test
    void inOrderReturnsAlphabeticalCategoriesAndRangeIsInclusive() {
        ResourceBST tree = new ResourceBST();
        tree.insert("Math", resource("R-1"));
        tree.insert("Chemistry", resource("R-2"));
        tree.insert("Physics", resource("R-3"));
        tree.insert("Biology", resource("R-4"));
        tree.insert("Engineering", resource("R-5"));
        assertEquals(3, tree.height());
        assertEquals(
                List.of("Biology", "Chemistry", "Engineering", "Math", "Physics"),
                tree.inOrder());
        assertEquals(
                List.of("Chemistry", "Engineering", "Math"),
                tree.rangeQuery("Chemistry", "Math"));
        assertTrue(tree.rangeQuery("Physics", "Biology").isEmpty());
    }

    @Test
    void deleteRemovesLeafNode() {
        ResourceBST tree = new ResourceBST();
        tree.insert("B", resource("R-1"));
        tree.insert("A", resource("R-2"));
        tree.insert("C", resource("R-3"));

        assertTrue(tree.delete("A"));
        assertEquals(List.of("B", "C"), tree.inOrder());
        assertEquals(2, tree.size());
        assertFalse(tree.contains("A"));
    }

    @Test
    void deleteRemovesNodeWithOneChild() {
        ResourceBST tree = new ResourceBST();
        tree.insert("B", resource("R-1"));
        tree.insert("A", resource("R-2"));
        tree.insert("C", resource("R-3"));
        tree.insert("D", resource("R-4"));

        assertTrue(tree.delete("C"));
        assertEquals(List.of("A", "B", "D"), tree.inOrder());
        assertEquals(3, tree.size());
    }

    @Test
    void deleteRemovesNodeWithTwoChildrenUsingSuccessor() {
        ResourceBST tree = new ResourceBST();
        tree.insert("M", resource("R-1"));
        tree.insert("C", resource("R-2"));
        tree.insert("T", resource("R-3"));
        tree.insert("A", resource("R-4"));
        tree.insert("E", resource("R-5"));
        Resource successorResource = resource("R-6");
        tree.insert("R", successorResource);
        tree.insert("Z", resource("R-7"));
        tree.insert("S", resource("R-8"));

        assertTrue(tree.delete("M"));
        assertEquals(List.of("A", "C", "E", "R", "S", "T", "Z"), tree.inOrder());
        assertEquals(7, tree.size());
        assertTrue(tree.contains("S"));
        assertEquals(1, tree.search("R").size());
        assertSame(successorResource, tree.search("R").get(0));
    }

    @Test
    void emptyTreeAndMissingCategoryAreHandled() {
        ResourceBST tree = new ResourceBST();

        assertEquals(0, tree.size());
        assertEquals(0, tree.height());
        assertTrue(tree.inOrder().isEmpty());
        assertTrue(tree.rangeQuery("A", "Z").isEmpty());
        assertTrue(tree.search("Missing").isEmpty());
        assertFalse(tree.contains("Missing"));
        assertFalse(tree.delete("Missing"));
    }

    @Test
    void sortedInsertionsCreateSkewedTree() {
        ResourceBST tree = new ResourceBST();
        tree.insert("A", resource("R-1"));
        tree.insert("B", resource("R-2"));
        tree.insert("C", resource("R-3"));
        tree.insert("D", resource("R-4"));
        tree.insert("E", resource("R-5"));

        assertEquals(5, tree.size());
        assertEquals(5, tree.height());
    }

    private static Resource resource(String id) {
        return new Resource(id, "Resource " + id, ResourceType.LAB, 20, "B-ENG");
    }
}
