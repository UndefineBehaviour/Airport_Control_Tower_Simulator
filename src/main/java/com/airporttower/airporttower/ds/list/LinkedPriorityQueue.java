package com.airporttower.airporttower.ds.list;

import java.util.Comparator;
import java.util.NoSuchElementException;

/**
 * Priority queue kept as a sorted singly linked list (highest priority at the head).
 * Used for the "next by priority" list. Same ordering rule as the scheduler heap, so the two can
 * be compared in the demo. The comparator works like the heap's: compare(a, b) &gt; 0 means a goes first.
 * insert: O(n), removeHighest / peek: O(1), get: O(n). Owner: Student 3.
 */
public class LinkedPriorityQueue<T> {

    private static class Node<T> {
        T data;
        Node<T> next;

        Node(T data) {
            this.data = data;
        }
    }

    private final Comparator<T> comparator;
    private Node<T> head;
    private int size;

    public LinkedPriorityQueue(Comparator<T> comparator) {
        if (comparator == null) {
            throw new IllegalArgumentException("Comparator must not be null");
        }
        this.comparator = comparator;
    }

    /** Inserts before the first item that is strictly lower, so equal items keep their arrival order. */
    public void insert(T item) {
        Node<T> node = new Node<>(item);
        if (head == null || comparator.compare(item, head.data) > 0) {
            node.next = head;
            head = node;
        } else {
            Node<T> before = head;
            while (before.next != null && comparator.compare(item, before.next.data) <= 0) {
                before = before.next;
            }
            node.next = before.next;
            before.next = node;
        }
        size++;
    }

    public T removeHighest() {
        if (head == null) {
            throw new NoSuchElementException("Priority list is empty");
        }
        T item = head.data;
        head = head.next;
        size--;
        return item;
    }

    public T peek() {
        if (head == null) {
            throw new NoSuchElementException("Priority list is empty");
        }
        return head.data;
    }

    /** Item at position index, where 0 is the highest priority. Used to draw the list. */
    public T get(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index " + index + ", size " + size);
        }
        Node<T> current = head;
        for (int i = 0; i < index; i++) {
            current = current.next;
        }
        return current.data;
    }

    public void clear() {
        head = null;
        size = 0;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }
}