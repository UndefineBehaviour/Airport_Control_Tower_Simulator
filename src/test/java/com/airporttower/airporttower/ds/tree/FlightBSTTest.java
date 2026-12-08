package com.airporttower.airporttower.ds.tree;

import com.airporttower.airporttower.model.Flight;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.airporttower.airporttower.TestFlights.flight;
import static com.airporttower.airporttower.TestFlights.ids;
import static org.junit.jupiter.api.Assertions.*;

class FlightBSTTest {

    private FlightBST bst;

    /** Tree shape: root t=25, left t=10 (right t=18), right t=40 (left t=30). */
    @BeforeEach
    void setUp() {
        bst = new FlightBST();
        bst.insert(flight("AI-10", 25));
        bst.insert(flight("6E-20", 10));
        bst.insert(flight("UK-30", 40));
        bst.insert(flight("SG-40", 18));
        bst.insert(flight("QP-50", 30));
    }

    @Test
    void inorderIsSortedByTime() {
        assertEquals("6E-20,SG-40,AI-10,QP-50,UK-30", ids(bst.inorder()));
    }

    @Test
    void preorderAndPostorder() {
        assertEquals("AI-10,6E-20,SG-40,UK-30,QP-50", ids(bst.preorder()));
        assertEquals("SG-40,6E-20,QP-50,UK-30,AI-10", ids(bst.postorder()));
    }

    @Test
    void smallestLargestAndCount() {
        assertEquals(5, bst.count());
        assertEquals("6E-20", bst.smallest().getFlightId());
        assertEquals("UK-30", bst.largest().getFlightId());
        assertFalse(bst.isEmpty());
    }

    @Test
    void emptyTree() {
        FlightBST empty = new FlightBST();
        assertTrue(empty.isEmpty());
        assertEquals(0, empty.count());
        assertNull(empty.smallest());
        assertNull(empty.largest());
        assertEquals(0, empty.inorder().length);
        assertEquals(0, empty.preorder().length);
        assertEquals(0, empty.postorder().length);
        assertFalse(empty.delete("AI-10"));
        assertNull(empty.searchById("AI-10"));
    }

    @Test
    void duplicateIdReplacesTheOldEntry() {
        bst.insert(flight("AI-10", 5));          // same ID, new time: it moves, it does not duplicate
        assertEquals(5, bst.count());
        assertEquals("AI-10", bst.smallest().getFlightId());
        assertEquals(5, bst.searchById("AI-10").getScheduledTime());
    }

    @Test
    void sameTimeDifferentIdsAreBothKept() {
        bst.insert(flight("ZZ-1", 25));
        bst.insert(flight("AA-1", 25));
        assertEquals(7, bst.count());
        assertNotNull(bst.searchById("ZZ-1"));
        assertNotNull(bst.searchById("AA-1"));
    }

    @Test
    void deleteLeaf() {
        assertTrue(bst.delete("SG-40"));
        assertEquals(4, bst.count());
        assertEquals("6E-20,AI-10,QP-50,UK-30", ids(bst.inorder()));
    }

    @Test
    void deleteNodeWithOneChild() {
        assertTrue(bst.delete("6E-20"));          // keeps its right child SG-40
        assertEquals("SG-40,AI-10,QP-50,UK-30", ids(bst.inorder()));
        assertEquals(4, bst.count());
    }

    @Test
    void deleteNodeWithTwoChildrenIncludingTheRoot() {
        assertTrue(bst.delete("AI-10"));          // root, two children
        assertEquals(4, bst.count());
        assertEquals("6E-20,SG-40,QP-50,UK-30", ids(bst.inorder()));
        assertNull(bst.searchById("AI-10"));
    }

    @Test
    void deleteUnknownOrNullChangesNothing() {
        assertFalse(bst.delete("NOPE-1"));
        assertFalse(bst.delete(null));
        assertEquals(5, bst.count());
    }

    @Test
    void deleteEverythingLeavesAnEmptyTree() {
        for (Flight f : bst.inorder()) {
            assertTrue(bst.delete(f.getFlightId()));
        }
        assertTrue(bst.isEmpty());
        assertNull(bst.smallest());
    }

    @Test
    void searchIgnoresCaseAndSpaces() {
        assertNotNull(bst.searchById(" ai-10 "));
        assertNull(bst.searchById(null));
    }

    @Test
    void invalidInsertsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> bst.insert(null));
    }

    @Test
    void deleteStillWorksAfterAFlightsTimeWasEditedInPlace() {
        // UK-30 sits deep in the right subtree. Editing its time must not make delete() lose it.
        Flight f = bst.searchById("UK-30");
        f.setScheduledTime(1);
        assertTrue(bst.delete("UK-30"));
        assertEquals(4, bst.count());
        assertEquals(4, bst.inorder().length, "traversal length must match count");
        assertNull(bst.searchById("UK-30"));
    }

    @Test
    void reinsertingAnEditedFlightMovesItWithoutDuplicating() {
        Flight f = bst.searchById("UK-30");
        f.setScheduledTime(1);
        bst.insert(f);
        assertEquals(5, bst.count());
        assertEquals(5, bst.inorder().length);
        assertEquals("UK-30", bst.smallest().getFlightId());
    }
}
