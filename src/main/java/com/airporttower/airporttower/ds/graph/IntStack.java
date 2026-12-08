package com.airporttower.airporttower.ds.graph;

/** Fixed-size stack of ints for DFS. push / pop: O(1). Fails loudly instead of silently. */
public class IntStack {
    private final int[] data;
    private int top;

    public IntStack(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.data = new int[capacity];
        this.top = -1;
    }

    public void push(int value) {
        if (top == data.length - 1) {
            throw new IllegalStateException("IntStack is full");
        }
        data[++top] = value;
    }

    public int pop() {
        if (isEmpty()) {
            throw new IllegalStateException("IntStack is empty");
        }
        return data[top--];
    }

    public boolean isEmpty() {
        return top == -1;
    }
}
