package com.airporttower.airporttower.ds.stack;

import java.util.NoSuchElementException;

/**
 * Generic array-based stack used by UndoManager and ExpressionTools.
 * push: O(1) amortized, pop: O(1), peek: O(1), isEmpty: O(1), size: O(1).
 */
public class ArrayStack<T> {

    private static final int DEFAULT_CAPACITY = 16;

    private Object[] elements;
    private int top; // number of elements currently in the stack

    public ArrayStack() {
        this(DEFAULT_CAPACITY);
    }

    public ArrayStack(int initialCapacity) {
        if (initialCapacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive: " + initialCapacity);
        }
        this.elements = new Object[initialCapacity];
        this.top = 0;
    }

    public void push(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Item must not be null");
        }
        if (top == elements.length) {
            resize(elements.length * 2);
        }
        elements[top++] = item;
    }

    @SuppressWarnings("unchecked")
    public T pop() {
        if (isEmpty()) {
            throw new NoSuchElementException("Cannot pop from an empty stack");
        }
        T item = (T) elements[--top];
        elements[top] = null; // avoid memory retention
        return item;
    }

    @SuppressWarnings("unchecked")
    public T peek() {
        if (isEmpty()) {
            throw new NoSuchElementException("Cannot peek into an empty stack");
        }
        return (T) elements[top - 1];
    }

    public boolean isEmpty() {
        return top == 0;
    }

    public int size() {
        return top;
    }

    private void resize(int newCapacity) {
        Object[] bigger = new Object[newCapacity];
        for (int i = 0; i < top; i++) {
            bigger[i] = elements[i];
        }
        elements = bigger;
    }
}