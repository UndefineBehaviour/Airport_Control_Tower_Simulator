package com.airporttower.airporttower.ds.graph;

/** Fixed-size circular queue of ints for BFS. enqueue / dequeue: O(1). Fails loudly instead of silently. */
public class IntQueue {
    private final int[] data;
    private int front;
    private int rear;
    private int size;

    public IntQueue(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.data = new int[capacity];
        this.front = 0;
        this.rear = -1;
        this.size = 0;
    }

    public void enqueue(int value) {
        if (size == data.length) {
            throw new IllegalStateException("IntQueue is full");
        }
        rear = (rear + 1) % data.length;
        data[rear] = value;
        size++;
    }

    public int dequeue() {
        if (isEmpty()) {
            throw new IllegalStateException("IntQueue is empty");
        }
        int val = data[front];
        front = (front + 1) % data.length;
        size--;
        return val;
    }

    public boolean isEmpty() {
        return size == 0;
    }
}
