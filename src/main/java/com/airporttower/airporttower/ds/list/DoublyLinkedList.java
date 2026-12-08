package com.airporttower.airporttower.ds.list;

/**
 * Doubly linked list with a cursor. Used for the flight history: the cursor steps back and
 * forward through completed flights. add always appends at the end and moves the cursor there.
 * add / moveBack / moveForward / current: O(1), contains / position: O(n). Owner: Student 3.
 */
public class DoublyLinkedList<T> {

    private static class Node<T> {
        T data;
        Node<T> prev;
        Node<T> next;

        Node(T data) {
            this.data = data;
        }
    }

    private Node<T> head;
    private Node<T> tail;
    private Node<T> cursor;
    private int size;

    public void add(T item) {
        Node<T> node = new Node<>(item);
        if (tail == null) {
            head = node;
        } else {
            tail.next = node;
            node.prev = tail;
        }
        tail = node;
        cursor = node;
        size++;
    }

    /** Item under the cursor, or null when the list is empty. */
    public T current() {
        return cursor == null ? null : cursor.data;
    }

    /** Moves one step toward the oldest item and returns it. Stays put at the start. */
    public T moveBack() {
        if (cursor != null && cursor.prev != null) {
            cursor = cursor.prev;
        }
        return current();
    }

    /** Moves one step toward the newest item and returns it. Stays put at the end. */
    public T moveForward() {
        if (cursor != null && cursor.next != null) {
            cursor = cursor.next;
        }
        return current();
    }

    public boolean hasPrevious() {
        return cursor != null && cursor.prev != null;
    }

    public boolean hasNext() {
        return cursor != null && cursor.next != null;
    }

    /** 1-based position of the cursor (0 when the list is empty). */
    public int position() {
        int index = 0;
        for (Node<T> n = head; n != null; n = n.next) {
            index++;
            if (n == cursor) {
                return index;
            }
        }
        return 0;
    }

    public boolean contains(T item) {
        for (Node<T> n = head; n != null; n = n.next) {
            if (n.data.equals(item)) {
                return true;
            }
        }
        return false;
    }

    public int size() {
        return size;
    }
}