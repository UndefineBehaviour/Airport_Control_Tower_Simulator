package com.airporttower.airporttower.ds.tree;

import com.airporttower.airporttower.model.Flight;

/**
 * Binary Search Tree of flights ordered by scheduledTime (with flightId tie-breaker).
 * Used by the Scheduler and ScheduleView for chronological schedules and tree traversals.
 * Time complexities: insert/delete/smallest/largest O(h) [O(log n) average], traversals O(n), count O(1).
 */
public class FlightBST {

    private static final class Node {
        Flight flight;
        Node left;
        Node right;

        Node(Flight flight) {
            this.flight = flight;
        }
    }

    private Node root;
    private int size;

    /** Inserts a flight into the BST ordered by scheduledTime. Time: O(h). */
    public void insert(Flight f) {
        if (f == null || f.getFlightId() == null) {
            throw new IllegalArgumentException("Flight and flightId must not be null");
        }
        // Remove existing entry with the same flightId if re-inserted with an updated time
        if (searchById(f.getFlightId()) != null) {
            delete(f.getFlightId());
        }
        root = insertRec(root, f);
    }

    private Node insertRec(Node current, Flight f) {
        if (current == null) {
            size++;
            return new Node(f);
        }
        int cmp = compareFlights(f, current.flight);
        if (cmp < 0) {
            current.left = insertRec(current.left, f);
        } else if (cmp > 0) {
            current.right = insertRec(current.right, f);
        } else {
            current.flight = f;
        }
        return current;
    }

    /**
     * Deletes the flight matching flightId from the BST. Time: O(n).
     * The node is found by flight ID through the tree structure, not by comparing times, so it is still
     * removed correctly if someone edited the flight's scheduledTime after it was inserted.
     */
    public boolean delete(String flightId) {
        if (flightId == null || root == null) {
            return false;
        }
        boolean[] removed = {false};
        root = removeById(root, flightId.trim(), removed);
        if (removed[0]) {
            size--;
        }
        return removed[0];
    }

    private Node removeById(Node node, String flightId, boolean[] removed) {
        if (node == null) {
            return null;
        }
        if (node.flight.getFlightId().equalsIgnoreCase(flightId)) {
            removed[0] = true;
            if (node.left == null) {
                return node.right;
            }
            if (node.right == null) {
                return node.left;
            }
            // Two children: take the in-order successor (leftmost node of the right subtree)
            node.flight = minNode(node.right).flight;
            node.right = removeLeftmost(node.right);
            return node;
        }
        node.left = removeById(node.left, flightId, removed);
        if (!removed[0]) {
            node.right = removeById(node.right, flightId, removed);
        }
        return node;
    }

    /** Removes the leftmost node of the subtree and returns the new subtree root. */
    private Node removeLeftmost(Node node) {
        if (node.left == null) {
            return node.right;
        }
        node.left = removeLeftmost(node.left);
        return node;
    }

    /** Searches for a flight by ID across the tree. Time: O(n). */
    public Flight searchById(String flightId) {
        if (flightId == null) {
            return null;
        }
        return searchByIdRec(root, flightId.trim());
    }

    private Flight searchByIdRec(Node node, String flightId) {
        if (node == null) {
            return null;
        }
        if (node.flight.getFlightId().equalsIgnoreCase(flightId)) {
            return node.flight;
        }
        Flight leftMatch = searchByIdRec(node.left, flightId);
        if (leftMatch != null) {
            return leftMatch;
        }
        return searchByIdRec(node.right, flightId);
    }

    /** Returns all flights in ascending scheduledTime order (Left -> Root -> Right). Time: O(n). */
    public Flight[] inorder() {
        Flight[] result = new Flight[size];
        inorderRec(root, result, new int[]{0});
        return result;
    }

    private void inorderRec(Node node, Flight[] result, int[] idx) {
        if (node == null) {
            return;
        }
        inorderRec(node.left, result, idx);
        result[idx[0]++] = node.flight;
        inorderRec(node.right, result, idx);
    }

    /** Returns all flights in Preorder traversal (Root -> Left -> Right). Time: O(n). */
    public Flight[] preorder() {
        Flight[] result = new Flight[size];
        preorderRec(root, result, new int[]{0});
        return result;
    }

    private void preorderRec(Node node, Flight[] result, int[] idx) {
        if (node == null) {
            return;
        }
        result[idx[0]++] = node.flight;
        preorderRec(node.left, result, idx);
        preorderRec(node.right, result, idx);
    }

    /** Returns all flights in Postorder traversal (Left -> Right -> Root). Time: O(n). */
    public Flight[] postorder() {
        Flight[] result = new Flight[size];
        postorderRec(root, result, new int[]{0});
        return result;
    }

    private void postorderRec(Node node, Flight[] result, int[] idx) {
        if (node == null) {
            return;
        }
        postorderRec(node.left, result, idx);
        postorderRec(node.right, result, idx);
        result[idx[0]++] = node.flight;
    }

    /** Returns the flight with the earliest scheduledTime (leftmost node), or null if empty. Time: O(h). */
    public Flight smallest() {
        if (root == null) {
            return null;
        }
        return minNode(root).flight;
    }

    /** Returns the flight with the latest scheduledTime (rightmost node), or null if empty. Time: O(h). */
    public Flight largest() {
        if (root == null) {
            return null;
        }
        Node current = root;
        while (current.right != null) {
            current = current.right;
        }
        return current.flight;
    }

    /** Returns total number of flights in the BST. Time: O(1). */
    public int count() {
        return size;
    }

    /** Returns true when the BST has no flights. Time: O(1). */
    public boolean isEmpty() {
        return size == 0;
    }

    private Node minNode(Node node) {
        Node current = node;
        while (current.left != null) {
            current = current.left;
        }
        return current;
    }

    private int compareFlights(Flight a, Flight b) {
        int timeCmp = Integer.compare(a.getScheduledTime(), b.getScheduledTime());
        if (timeCmp != 0) {
            return timeCmp;
        }
        return a.getFlightId().compareToIgnoreCase(b.getFlightId());
    }
}