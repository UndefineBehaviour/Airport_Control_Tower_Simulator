package com.airporttower.airporttower.ds.list;

import java.util.NoSuchElementException;

/**
 * Double-ended queue built on doubly linked nodes. Used for gate boarding: VIP and emergency
 * flights join at the front, everyone else at the back.
 * addFirst / addLast / removeFirst / removeLast / peek: O(1), get: O(n). Owner: Student 3.
 */
public class LinkedDeque<T> {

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
    private int size;

    public void addFirst(T item) {
        Node<T> node = new Node<>(item);
        node.next = head;
        if (head == null) {
            tail = node;
        } else {
            head.prev = node;
        }
        head = node;
        size++;
    }

    public void addLast(T item) {
        Node<T> node = new Node<>(item);
        node.prev = tail;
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
            throw new NoSuchElementException("Deque is empty");
        }
        T item = head.data;
        head = head.next;
        if (head == null) {
            tail = null;
        } else {
            head.prev = null;
        }
        size--;
        return item;
    }

    public T removeLast() {
        if (tail == null) {
            throw new NoSuchElementException("Deque is empty");
        }
        T item = tail.data;
        tail = tail.prev;
        if (tail == null) {
            head = null;
        } else {
            tail.next = null;
        }
        size--;
        return item;
    }

    public T peekFirst() {
        if (head == null) {
            throw new NoSuchElementException("Deque is empty");
        }
        return head.data;
    }

    public T peekLast() {
        if (tail == null) {
            throw new NoSuchElementException("Deque is empty");
        }
        return tail.data;
    }

    /** Item at position index, where 0 is the front. Used to draw the deque. */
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
        tail = null;
        size = 0;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }
}