package com.airporttower.airporttower.ds.stack;

import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class ArrayStackTest {

    @Test
    void lastInFirstOutAndResize() {
        ArrayStack<String> s = new ArrayStack<>(2);
        assertTrue(s.isEmpty());
        s.push("AI-101");
        s.push("6E-204");
        s.push("UK-812");   // triggers a resize
        assertEquals(3, s.size());
        assertEquals("UK-812", s.peek());
        assertEquals("UK-812", s.pop());
        assertEquals("6E-204", s.pop());
        assertEquals("AI-101", s.pop());
        assertTrue(s.isEmpty());
    }

    @Test
    void emptyStackBehaviour() {
        ArrayStack<Integer> s = new ArrayStack<>();
        assertThrows(NoSuchElementException.class, s::pop);
        assertThrows(NoSuchElementException.class, s::peek);
        assertEquals(0, s.size());
    }

    @Test
    void invalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> new ArrayStack<Integer>(0));
        assertThrows(IllegalArgumentException.class, () -> new ArrayStack<Integer>(-1));
        ArrayStack<Integer> s = new ArrayStack<>();
        assertThrows(IllegalArgumentException.class, () -> s.push(null));
    }

    @Test
    void manyPushesAndPops() {
        ArrayStack<Integer> s = new ArrayStack<>(1);
        for (int i = 0; i < 1000; i++) s.push(i);
        for (int i = 999; i >= 0; i--) assertEquals(i, s.pop());
        assertTrue(s.isEmpty());
    }
}
