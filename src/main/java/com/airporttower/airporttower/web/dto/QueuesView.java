package com.airporttower.airporttower.web.dto;

/** The queues and lists panel: six of our structures at work. */
public record QueuesView(QueueSection landing, int landingCapacity, int landingOverflow, QueueSection takeoff,
                         QueueSection priority, QueueSection boarding, int nextRunway, HistoryView history) {

    /** One structure: its name, how many items it holds, and the first few of them. */
    public record QueueSection(String title, String structure, int total, FlightView[] flights) {
    }

    /** Flight history kept in a doubly linked list with a cursor. position is 1-based, 0 when empty. */
    public record HistoryView(int position, int size, FlightView current, boolean hasPrevious, boolean hasNext) {
    }
}
