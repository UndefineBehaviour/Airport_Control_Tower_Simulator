package com.airporttower.airporttower.ds.list;

import java.util.NoSuchElementException;

/**
 * Circular singly linked list. Used for runway rotation: next() hands out the runways in turn
 * and wraps from the last one back to the first.
 * add / next / peek: O(1). Owner: Student 3.
 */
public class CircularLinkedList<T> {

    private static class Node<T> {
        T data;
        Node<T> next;

        Node(T data) {
            this.data = data;
        }
    }

    private Node<T> last;      // last node added; last.next is the first node
    private Node<T> pointer;   // the node whose item next() returns
    private int size;

    /** Adds the item at the end of the circle. */
    public void add(T item) {
        Node<T> node = new Node<>(item);
        if (last == null) {
            node.next = node;
            pointer = node;
        } else {
            node.next = last.next;
            last.next = node;
        }
        last = node;
        size++;
    }

    /** Returns the next item and moves the pointer forward around the circle. */
    public T next() {
        if (pointer == null) {
            throw new NoSuchElementException("Circle is empty");
        }
        T item = pointer.data;
        pointer = pointer.next;
        return item;
    }

    /** The item next() would return, without moving. */
    public T peek() {
        if (pointer == null) {
            throw new NoSuchElementException("Circle is empty");
        }
        return pointer.data;
    }

    public int size() {
        return size;
    }
}