package com.airporttower.airporttower.ds.list;

import java.util.NoSuchElementException;

/**
 * Singly linked list with its own Node class. Used by EventLogger for the event log.
 * addFirst / addLast / removeFirst: O(1), removeLast / get: O(n), toArray: O(n). Owner: Student 3.
 */
public class SinglyLinkedList<T> {

    private static class Node<T> {
        T data;
        Node<T> next;

        Node(T data) {
            this.data = data;
        }
    }

    private Node<T> head;
    private Node<T> tail;
    private int size;

    public void addFirst(T item) {
        Node<T> node = new Node<>(item);
        node.next = head;
        head = node;
        if (tail == null) {
            tail = node;
        }
        size++;
    }

    public void addLast(T item) {
        Node<T> node = new Node<>(item);
        if (tail == null) {
            head = node;
        } else {
            tail.next = node;
        }
        tail = node;
        size++;
    }

    public T removeFirst() {
        if (head == null) {
            throw new NoSuchElementException("List is empty");
        }
        T item = head.data;
        head = head.next;
        if (head == null) {
            tail = null;
        }
        size--;
        return item;
    }

    /** Needs a walk to the node before the tail, because nodes only point forward. */
    public T removeLast() {
        if (head == null) {
            throw new NoSuchElementException("List is empty");
        }
        if (head == tail) {
            return removeFirst();
        }
        Node<T> before = head;
        while (before.next != tail) {
            before = before.next;
        }
        T item = tail.data;
        before.next = null;
        tail = before;
        size--;
        return item;
    }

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

    /** Copies the first target.length items (or fewer, if the list is shorter) into target. */
    public T[] toArray(T[] target) {
        Node<T> current = head;
        for (int i = 0; i < target.length && current != null; i++) {
            target[i] = current.data;
            current = current.next;
        }
        return target;
    }

    public void clear() {
        head = null;
        tail = null;
        size = 0;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }
}