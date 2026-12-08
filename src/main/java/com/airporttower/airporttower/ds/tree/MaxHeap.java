package com.airporttower.airporttower.ds.tree;

import java.util.Comparator;
import java.util.Objects;

/**
 * Array-based max-heap used by the Scheduler to select the highest-priority flight.
 * Ordering rule: Priority first, then lower fuel, then earlier scheduled time.
 * Time complexities: insert O(log n), deleteMax O(log n), delete O(n), update O(n), peek O(1).
 */
public class MaxHeap<T> {
    private static final int DEFAULT_CAPACITY = 16;

    private final Comparator<T> comparator;
    private Object[] heap;
    private int size;

    /** Creates an empty max-heap using the given ordering comparator. Time: O(1). */
    public MaxHeap(Comparator<T> comparator) {
        if (comparator == null) {
            throw new IllegalArgumentException("Comparator must not be null");
        }
        this.comparator = comparator;
        this.heap = new Object[DEFAULT_CAPACITY];
        this.size = 0;
    }

    /** Inserts an item and restores max-heap order via reheapUp. Time: O(log n). */
    public void insert(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Cannot insert null into MaxHeap");
        }
        if (size == heap.length) {
            resize();
        }
        heap[size] = item;
        reheapUp(size);
        size++;
    }

    /** Removes and returns the maximum-priority item via reheapDown. Time: O(log n). */
    public T deleteMax() {
        if (isEmpty()) {
            throw new IllegalStateException("Heap is empty");
        }
        T max = elementAt(0);
        size--;
        if (size > 0) {
            heap[0] = heap[size];
            heap[size] = null;
            reheapDown(0);
        } else {
            heap[0] = null;
        }
        return max;
    }

    /** Returns the highest-priority item without removing it. Time: O(1). */
    public T peek() {
        if (isEmpty()) {
            return null;
        }
        return elementAt(0);
    }

    /**
     * Deletes a specific item from the heap and restores heap order.
     * Locates by identity/equals so mutated priority keys are always found. Time: O(n).
     */
    public boolean delete(T item) {
        if (item == null || isEmpty()) {
            return false;
        }
        int index = indexOf(item);
        if (index < 0) {
            return false;
        }
        size--;
        if (index == size) {
            heap[size] = null;
            return true;
        }
        heap[index] = heap[size];
        heap[size] = null;
        reheapUp(index);
        reheapDown(index);
        return true;
    }

    /**
     * Re-positions an existing item after its priority or fuel changes (used for emergencies).
     * Implemented as delete followed by re-insert. Time: O(n).
     */
    public void update(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Item to update must not be null");
        }
        if (delete(item)) {
            insert(item);
        }
    }

    /** Checks whether a matching item exists in the heap. Time: O(n). */
    public boolean contains(T item) {
        return indexOf(item) >= 0;
    }

    /** Returns true if the heap contains no items. Time: O(1). */
    public boolean isEmpty() {
        return size == 0;
    }

    /** Returns the number of items currently stored in the heap. Time: O(1). */
    public int size() {
        return size;
    }

    /** Copies the raw heap array elements into the provided target array. Time: O(n). */
    public T[] toArray(T[] target) {
        int count = Math.min(size, target.length);
        for (int i = 0; i < count; i++) {
            target[i] = elementAt(i);
        }
        return target;
    }

    /** Bubbles the element at index upward until parent >= child. Time: O(log n). */
    private void reheapUp(int index) {
        while (index > 0) {
            int parent = (index - 1) / 2;
            if (comparator.compare(elementAt(index), elementAt(parent)) > 0) {
                swap(index, parent);
                index = parent;
            } else {
                break;
            }
        }
    }

    /** Sinks the element at index downward until parent >= both children. Time: O(log n). */
    private void reheapDown(int index) {
        while (true) {
            int left = 2 * index + 1;
            int right = 2 * index + 2;
            int largest = index;

            if (left < size && comparator.compare(elementAt(left), elementAt(largest)) > 0) {
                largest = left;
            }
            if (right < size && comparator.compare(elementAt(right), elementAt(largest)) > 0) {
                largest = right;
            }
            if (largest != index) {
                swap(index, largest);
                index = largest;
            } else {
                break;
            }
        }
    }

    private int indexOf(T item) {
        for (int i = 0; i < size; i++) {
            if (heap[i] == item || Objects.equals(heap[i], item)) {
                return i;
            }
        }
        return -1;
    }

    private void swap(int i, int j) {
        Object temp = heap[i];
        heap[i] = heap[j];
        heap[j] = temp;
    }

    private void resize() {
        Object[] expanded = new Object[heap.length * 2];
        for (int i = 0; i < size; i++) {
            expanded[i] = heap[i];
        }
        heap = expanded;
    }

    @SuppressWarnings("unchecked")
    private T elementAt(int index) {
        return (T) heap[index];
    }
}