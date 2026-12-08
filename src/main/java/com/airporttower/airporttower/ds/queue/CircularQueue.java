package com.airporttower.airporttower.ds.queue;

import java.util.NoSuchElementException;

/**
 * Circular array queue of fixed size. Used for the landing holding pattern: only so many aircraft
 * can circle at once, so enqueue on a full queue is refused.
 * enqueue: O(1), dequeue: O(1), peek: O(1), get: O(1). Owner: Student 3.
 */
public class CircularQueue<T> {

    private static final int DEFAULT_CAPACITY = 8;

    private final Object[] items;
    private int front;
    private int count;

    public CircularQueue() {
        this(DEFAULT_CAPACITY);
    }

    public CircularQueue(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive: " + capacity);
        }
        items = new Object[capacity];
    }

    public void enqueue(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Item must not be null");
        }
        if (isFull()) {
            throw new IllegalStateException("Holding pattern is full");
        }
        items[(front + count) % items.length] = item;   // wrap around the end of the array
        count++;
    }

    @SuppressWarnings("unchecked")
    public T dequeue() {
        if (isEmpty()) {
            throw new NoSuchElementException("Holding pattern is empty");
        }
        T item = (T) items[front];
        items[front] = null;
        front = (front + 1) % items.length;
        count--;
        return item;
    }

    @SuppressWarnings("unchecked")
    public T peek() {
        if (isEmpty()) {
            throw new NoSuchElementException("Holding pattern is empty");
        }
        return (T) items[front];
    }

    /** Element at position index, where 0 is the front. Used to draw the queue. */
    @SuppressWarnings("unchecked")
    public T get(int index) {
        if (index < 0 || index >= count) {
            throw new IndexOutOfBoundsException("Index " + index + ", size " + count);
        }
        return (T) items[(front + index) % items.length];
    }

    public void clear() {
        for (int i = 0; i < items.length; i++) {
            items[i] = null;
        }
        front = 0;
        count = 0;
    }

    public boolean isEmpty() {
        return count == 0;
    }

    public boolean isFull() {
        return count == items.length;
    }

    public int size() {
        return count;
    }

    public int capacity() {
        return items.length;
    }
}