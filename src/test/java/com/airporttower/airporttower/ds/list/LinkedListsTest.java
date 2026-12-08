package com.airporttower.airporttower.ds.list;

import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class LinkedListsTest {

    // ---------- SinglyLinkedList ----------

    @Test
    void singlyListAddRemoveAndEmptying() {
        SinglyLinkedList<String> l = new SinglyLinkedList<>();
        assertTrue(l.isEmpty());
        assertThrows(NoSuchElementException.class, l::removeFirst);
        assertThrows(NoSuchElementException.class, l::removeLast);
        l.addLast("b");
        l.addLast("c");
        l.addFirst("a");
        assertEquals(3, l.size());
        assertEquals("a", l.get(0));
        assertEquals("c", l.get(2));
        assertEquals("c", l.removeLast());
        assertEquals("a", l.removeFirst());
        assertEquals("b", l.get(0));
        l.removeLast();
        assertTrue(l.isEmpty());
        l.addLast("x");                 // tail pointer must be correct after emptying
        assertEquals("x", l.get(0));
        assertEquals(1, l.size());
    }

    @Test
    void singlyListIndexAndToArrayLimits() {
        SinglyLinkedList<String> l = new SinglyLinkedList<>();
        l.addLast("x");
        assertThrows(IndexOutOfBoundsException.class, () -> l.get(1));
        assertThrows(IndexOutOfBoundsException.class, () -> l.get(-1));
        l.addLast("y");
        String[] copy = l.toArray(new String[1]);
        assertEquals(1, copy.length);
        assertEquals("x", copy[0]);
        l.clear();
        assertTrue(l.isEmpty());
    }

    // ---------- DoublyLinkedList (flight history with a cursor) ----------

    @Test
    void doublyListEmptyCursorIsSafe() {
        DoublyLinkedList<String> h = new DoublyLinkedList<>();
        assertNull(h.current());
        assertEquals(0, h.position());
        assertNull(h.moveBack());
        assertNull(h.moveForward());
    }

    @Test
    void doublyListCursorWalksBothWaysAndStopsAtTheEnds() {
        DoublyLinkedList<String> h = new DoublyLinkedList<>();
        h.add("A");
        h.add("B");
        h.add("C");
        assertEquals("C", h.current());
        assertEquals(3, h.position());
        assertEquals("B", h.moveBack());
        assertEquals("A", h.moveBack());
        assertFalse(h.hasPrevious());
        assertEquals("A", h.moveBack());
        assertEquals("B", h.moveForward());
        assertTrue(h.hasNext());
        h.moveForward();
        assertEquals("C", h.moveForward());
        assertFalse(h.hasNext());
        assertTrue(h.contains("B"));
        assertFalse(h.contains("Z"));
        assertEquals(3, h.size());
    }

    // ---------- CircularLinkedList (runway rotation) ----------

    @Test
    void circularListRotatesAndWraps() {
        CircularLinkedList<Integer> c = new CircularLinkedList<>();
        assertThrows(NoSuchElementException.class, c::next);
        c.add(1);
        assertEquals(1, c.next());
        assertEquals(1, c.next());
        c.add(2);
        c.add(3);
        assertEquals(3, c.size());
        int a = c.next();
        int b = c.next();
        int d = c.next();
        int e = c.next();
        assertTrue(a != b && b != d && a != d, "one full turn visits three different items");
        assertEquals(a, e, "the fourth call wraps back to the first");
        assertEquals(c.peek(), c.peek(), "peek must not move the pointer");
    }

    // ---------- LinkedDeque (gate boarding) ----------

    @Test
    void dequeWorksFromBothEnds() {
        LinkedDeque<Integer> d = new LinkedDeque<>();
        assertTrue(d.isEmpty());
        assertThrows(NoSuchElementException.class, d::removeFirst);
        assertThrows(NoSuchElementException.class, d::removeLast);
        d.addLast(2);
        d.addLast(3);
        d.addFirst(1);
        assertEquals(3, d.size());
        assertEquals(1, d.get(0));
        assertEquals(3, d.get(2));
        assertEquals(1, d.peekFirst());
        assertEquals(3, d.peekLast());
        assertEquals(3, d.removeLast());
        assertEquals(1, d.removeFirst());
        d.removeFirst();
        assertTrue(d.isEmpty());
        d.addFirst(7);
        assertEquals(7, d.peekFirst());
        assertEquals(7, d.peekLast());
        assertThrows(IndexOutOfBoundsException.class, () -> d.get(5));
    }

    // ---------- LinkedPriorityQueue (next by priority) ----------

    @Test
    void priorityQueueKeepsTheBiggestFirst() {
        LinkedPriorityQueue<Integer> q = new LinkedPriorityQueue<>(Integer::compare);
        assertThrows(NoSuchElementException.class, q::peek);
        q.insert(5);
        q.insert(9);
        q.insert(1);
        q.insert(5);
        q.insert(7);
        assertEquals(5, q.size());
        assertEquals(9, q.peek());
        assertEquals(7, q.get(1));
        assertEquals(1, q.get(4));
        assertEquals(9, q.removeHighest());
        assertEquals(7, q.removeHighest());
        q.clear();
        assertTrue(q.isEmpty());
    }

    @Test
    void priorityQueueRejectsNullComparator() {
        assertThrows(IllegalArgumentException.class, () -> new LinkedPriorityQueue<Integer>(null));
    }
}
