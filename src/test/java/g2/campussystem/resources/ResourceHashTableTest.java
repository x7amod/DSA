/*
 * Tests for ResourceHashTable covering collision chains, key overwrites, rehashing,
 * removal, clearing and argument validation.
 */
package g2.campussystem.resources;

import static org.junit.jupiter.api.Assertions.*;

import g2.campussystem.shared.Resource;
import g2.campussystem.shared.ResourceType;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Verifies hash table operations on resource identifiers, with emphasis on collision handling,
 * load-factor growth, removal from chains and rejection of invalid keys.
 *
 * @author Zainab Almahdi 202302211
 */

class ResourceHashTableTest {

    @Test
    void handlesCollisionsAndRemovesMiddleOfChain() {
        ResourceHashTable table = new ResourceHashTable(4);
        Resource a = resource("A");
        Resource e = resource("E");
        Resource i = resource("I");

        // With a capacity of 4, the identifiers A, E and I hash to the same bucket.
        table.put(a.getId(), a);
        table.put(e.getId(), e);
        table.put(i.getId(), i);

        assertEquals(Optional.of(e), table.remove("E"));
        assertEquals(Optional.of(a), table.get("A"));
        assertEquals(Optional.of(i), table.get("I"));
        assertFalse(table.containsKey("E"));
        assertEquals(2, table.size());
    }

    @Test
    void overwritingKeyDoesNotIncreaseSize() {
        ResourceHashTable table = new ResourceHashTable(4);
        Resource original = resource("R-101");
        Resource replacement =
                new Resource("R-101", "Replacement", ResourceType.LAB, 20, "B-ENG");

        table.put(original.getId(), original);
        table.put(replacement.getId(), replacement);

        assertEquals(1, table.size());
        assertEquals(Optional.of(replacement), table.get("R-101"));
    }

    @Test
    void rehashesAboveLoadFactorThresholdAndKeepsEntries() {
        ResourceHashTable table = new ResourceHashTable(4);
        List<Resource> resources = List.of(
                resource("A"),
                resource("B"),
                resource("C"),
                resource("D"));

        resources.subList(0, 3)
                .forEach(r -> table.put(r.getId(), r));

        assertEquals(0.375, table.loadFactor());

        Resource fourth = resources.get(3);
        table.put(fourth.getId(), fourth);

        assertEquals(4, table.size());
        assertEquals(0.5, table.loadFactor());

        for (Resource resource : resources) {
            assertEquals(Optional.of(resource), table.get(resource.getId()));
        }
    }

    @Test
    void missingRemovalDoesNotChangeTableAndClearEmptiesIt() {
        ResourceHashTable table = new ResourceHashTable(4);
        Resource stored = resource("R-101");
        table.put(stored.getId(), stored);

        assertEquals(Optional.empty(), table.remove("missing"));
        assertEquals(1, table.size());
        assertEquals(Optional.of(stored), table.get("R-101"));

        assertEquals(List.of("R-101"), table.keys());

        table.clear();

        assertTrue(table.isEmpty());
        assertEquals(0, table.size());
        assertEquals(0.0, table.loadFactor());
        assertTrue(table.keys().isEmpty());
    }

    @Test
    void rejectsNullKeysAndMismatchedResourceIds() {
        ResourceHashTable table = new ResourceHashTable();
        Resource resource = resource("R-101");

        assertThrows(NullPointerException.class, () -> table.put(null, resource));
        assertThrows(NullPointerException.class, () -> table.get(null));
        assertThrows(NullPointerException.class, () -> table.remove(null));
        assertThrows(NullPointerException.class, () -> table.containsKey(null));
        assertThrows(
                IllegalArgumentException.class,
                () -> table.put("R-102", resource));

        assertTrue(table.isEmpty());
    }
    
    @Test
    void lookupAndStateMethodsWorkForEmptyAndPopulatedTable() {
        ResourceHashTable table = new ResourceHashTable(4);

        assertTrue(table.isEmpty());
        assertEquals(0, table.size());
        assertEquals(Optional.empty(), table.get("missing"));
        assertFalse(table.containsKey("missing"));
        assertTrue(table.keys().isEmpty());

        Resource stored = resource("R-105");
        table.put(stored.getId(), stored);

        assertFalse(table.isEmpty());
        assertEquals(1, table.size());
        assertEquals(Optional.of(stored), table.get("R-105"));
        assertTrue(table.containsKey("R-105"));
        assertEquals(List.of("R-105"), table.keys());
    }

    private static Resource resource(String id) {
        return new Resource(id, "Resource " + id, ResourceType.LAB, 20, "B-ENG");
    }
}

