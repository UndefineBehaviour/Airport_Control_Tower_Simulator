package com.airporttower.airporttower.ds.queue;

import java.util.NoSuchElementException;

/**
 * Ordinary (linear) array queue. Used for the takeoff queue.
 * enqueue: O(1) amortized, dequeue: O(1), peek: O(1), get: O(1). Owner: Student 3.
 */
public class ArrayQueue<T> {

    private static final int DEFAULT_CAPACITY = 8;

    private Object[] items;
    private int front;   // index of the first element
    private int count;   // number of elements; the next free slot is front + count

    public ArrayQueue() {
        this(DEFAULT_CAPACITY);
    }

    public ArrayQueue(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive: " + capacity);
        }
        items = new Object[capacity];
    }

    public void enqueue(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Item must not be null");
        }
        if (front + count == items.length) {
            makeRoom();
        }
        items[front + count] = item;
        count++;
    }

    @SuppressWarnings("unchecked")
    public T dequeue() {
        if (isEmpty()) {
            throw new NoSuchElementException("Takeoff queue is empty");
        }
        T item = (T) items[front];
        items[front] = null;
        front++;
        count--;
        if (count == 0) {
            front = 0;
        }
        return item;
    }

    @SuppressWarnings("unchecked")
    public T peek() {
        if (isEmpty()) {
            throw new NoSuchElementException("Takeoff queue is empty");
        }
        return (T) items[front];
    }

    /** Element at position index, where 0 is the front. Used to draw the queue. */
    @SuppressWarnings("unchecked")
    public T get(int index) {
        if (index < 0 || index >= count) {
            throw new IndexOutOfBoundsException("Index " + index + ", size " + count);
        }
        return (T) items[front + index];
    }

    public void clear() {
        for (int i = 0; i < count; i++) {
            items[front + i] = null;
        }
        front = 0;
        count = 0;
    }

    public boolean isEmpty() {
        return count == 0;
    }

    public int size() {
        return count;
    }

    /** The rear reached the end of the array: slide everything left when half or more is unused, else grow. */
    private void makeRoom() {
        Object[] target = front >= items.length / 2 ? items : new Object[items.length * 2];
        for (int i = 0; i < count; i++) {
            target[i] = items[front + i];
        }
        if (target == items) {
            for (int i = count; i < front + count; i++) {
                items[i] = null;
            }
        }
        items = target;
        front = 0;
    }
}