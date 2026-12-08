package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.ds.list.SinglyLinkedList;

/**
 * Event log backed by our own singly linked list. Oldest entry first inside the list, so logging
 * (addLast) and dropping the oldest entry (removeFirst) are both O(1).
 * log: O(1), recent: O(n) in the stored entries. Owner: Student 3.
 */
public class EventLogger {

    private static final int MAX_ENTRIES = 500;

    private final SinglyLinkedList<String> entries = new SinglyLinkedList<>();

    /** Appends a message. Blank messages are ignored. The oldest entry is dropped beyond 500. */
    public void log(String message) {
        if (message == null || message.isBlank()) {
            return;
        }
        entries.addLast(message);
        if (entries.size() > MAX_ENTRIES) {
            entries.removeFirst();
        }
    }

    /** Newest entries first, at most n of them (for the log panel). */
    public String[] recent(int n) {
        String[] all = entries.toArray(new String[entries.size()]);
        int count = Math.min(Math.max(n, 0), all.length);
        String[] newestFirst = new String[count];
        for (int i = 0; i < count; i++) {
            newestFirst[i] = all[all.length - 1 - i];
        }
        return newestFirst;
    }

    public int size() {
        return entries.size();
    }

    public void clear() {
        entries.clear();
    }
}