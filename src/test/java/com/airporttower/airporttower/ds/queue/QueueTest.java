package com.airporttower.airporttower.ds.queue;

import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class QueueTest {

    // ---------- ArrayQueue ----------

    @Test
    void arrayQueueStartsEmptyAndFailsLoudlyWhenEmpty() {
        ArrayQueue<Integer> q = new ArrayQueue<>(2);
        assertTrue(q.isEmpty());
        assertEquals(0, q.size());
        assertThrows(NoSuchElementException.class, q::dequeue);
        assertThrows(NoSuchElementException.class, q::peek);
    }

    @Test
    void arrayQueueGrowsAndIsFirstInFirstOut() {
        ArrayQueue<Integer> q = new ArrayQueue<>(2);
        for (int i = 1; i <= 10; i++) q.enqueue(i);
        assertEquals(10, q.size());
        assertEquals(1, q.peek());
        for (int i = 1; i <= 10; i++) assertEquals(i, q.dequeue());
        assertTrue(q.isEmpty());
    }

    @Test
    void arrayQueueSlidesLeftWhenTheFrontIsFree() {
        ArrayQueue<Integer> s = new ArrayQueue<>(4);
        for (int i = 0; i < 4; i++) s.enqueue(i);
        s.dequeue();
        s.dequeue();
        s.dequeue();
        s.enqueue(4);
        s.enqueue(5);
        s.enqueue(6);
        assertEquals(4, s.size());
        assertEquals(3, s.get(0));
        assertEquals(6, s.get(3));
    }

    @Test
    void arrayQueueRejectsBadInput() {
        ArrayQueue<Integer> q = new ArrayQueue<>(4);
        q.enqueue(1);
        assertThrows(IndexOutOfBoundsException.class, () -> q.get(1));
        assertThrows(IndexOutOfBoundsException.class, () -> q.get(-1));
        assertThrows(IllegalArgumentException.class, () -> q.enqueue(null));
        q.clear();
        assertTrue(q.isEmpty());
    }

    // ---------- CircularQueue ----------

    @Test
    void circularQueueFillsUpAndRefusesMore() {
        CircularQueue<Integer> q = new CircularQueue<>(3);
        assertTrue(q.isEmpty());
        assertFalse(q.isFull());
        assertEquals(3, q.capacity());
        q.enqueue(1);
        q.enqueue(2);
        q.enqueue(3);
        assertTrue(q.isFull());
        assertThrows(IllegalStateException.class, () -> q.enqueue(4));
        assertEquals(3, q.size());
    }

    @Test
    void circularQueueWrapsAroundAndKeepsOrder() {
        CircularQueue<Integer> q = new CircularQueue<>(3);
        q.enqueue(1);
        q.enqueue(2);
        q.enqueue(3);
        assertEquals(1, q.dequeue());
        q.enqueue(4);   // wraps to slot 0
        assertEquals(2, q.get(0));
        assertEquals(3, q.get(1));
        assertEquals(4, q.get(2));
        assertEquals(2, q.dequeue());
        assertEquals(3, q.dequeue());
        assertEquals(4, q.dequeue());
        assertThrows(NoSuchElementException.class, q::dequeue);
    }

    @Test
    void circularQueueClearAndInvalidInput() {
        CircularQueue<Integer> q = new CircularQueue<>(3);
        q.enqueue(9);
        q.clear();
        assertTrue(q.isEmpty());
        assertEquals(0, q.size());
        assertThrows(IllegalArgumentException.class, () -> new CircularQueue<Integer>(0));
        assertThrows(IllegalArgumentException.class, () -> q.enqueue(null));
    }

    @Test
    void circularQueueSurvivesManyWrapArounds() {
        CircularQueue<Integer> q = new CircularQueue<>(4);
        for (int i = 0; i < 1000; i++) {
            q.enqueue(i);
            assertEquals(i, q.dequeue());
        }
        assertTrue(q.isEmpty());
    }
}
