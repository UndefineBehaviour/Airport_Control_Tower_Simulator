package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.ds.hash.FlightHashTable;
import com.airporttower.airporttower.ds.sorting.SearchAlgorithms;
import com.airporttower.airporttower.ds.sorting.SortAlgorithm;
import com.airporttower.airporttower.ds.sorting.SortingAlgorithms;
import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.Priority;
import com.airporttower.airporttower.model.SortField;

import java.util.Comparator;

/**
 * Stores every flight (hash table behind it) and answers searches and sorted lists.
 * Contract: ARCHITECTURE.md section 5. Flight IDs are upper case by convention; lookups ignore case.
 * Owner: Student 2.
 */
public class FlightRegistry {

    private static final Comparator<Flight> BY_TIME = (a, b) -> {
        int r = Integer.compare(a.getScheduledTime(), b.getScheduledTime());
        return r != 0 ? r : a.getFlightId().compareTo(b.getFlightId());
    };

    /** Largest delay first. */
    private static final Comparator<Flight> BY_DELAY = (a, b) -> {
        int r = Integer.compare(b.getDelayMinutes(), a.getDelayMinutes());
        return r != 0 ? r : a.getFlightId().compareTo(b.getFlightId());
    };

    /** Emergency first, then lower fuel, then earlier time (same rule as the scheduler heap). */
    private static final Comparator<Flight> BY_PRIORITY = (a, b) -> {
        int r = Integer.compare(a.getPriority().ordinal(), b.getPriority().ordinal());
        if (r == 0) r = Integer.compare(a.getFuelPercent(), b.getFuelPercent());
        if (r == 0) r = Integer.compare(a.getScheduledTime(), b.getScheduledTime());
        return r != 0 ? r : a.getFlightId().compareTo(b.getFlightId());
    };

    private final FlightHashTable table = new FlightHashTable();

    /** Adds a flight. Throws IllegalArgumentException when the ID is blank or already used. */
    public void add(Flight f) {
        if (f == null || f.getFlightId() == null || f.getFlightId().isBlank()) {
            throw new IllegalArgumentException("A flight needs an ID");
        }
        if (table.get(f.getFlightId()) != null) {
            throw new IllegalArgumentException("Flight " + f.getFlightId() + " already exists");
        }
        table.put(f);
    }

    /** Hash lookup. Returns null when there is no such flight. */
    public Flight find(String flightId) {
        return table.get(normalise(flightId));
    }

    /** Removes the flight from the registry completely. */
    public boolean remove(String flightId) {
        return table.remove(normalise(flightId));
    }

    /**
     * Marks the flight CANCELLED. Returns false when it is unknown or already finished.
     * The Scheduler must skip flights whose status is CANCELLED.
     */
    public boolean cancel(String flightId) {
        Flight f = find(flightId);
        if (f == null || f.getStatus() == FlightStatus.CANCELLED || f.getStatus() == FlightStatus.COMPLETED) {
            return false;
        }
        f.setStatus(FlightStatus.CANCELLED);
        return true;
    }

    public int size() { return table.size(); }

    /** Number of slots in the hash table (it grows when the load factor passes 0.7). */
    public int capacity() { return table.capacity(); }

    /** All flights, unsorted (a copy). */
    public Flight[] all() { return table.values(); }

    /** Contract method: sorted list using Shell sort. */
    public Flight[] allSortedBy(SortField field) {
        return allSortedBy(field, SortAlgorithm.SHELL);
    }

    /** Sorted list using the chosen algorithm. Every algorithm gives the same order. */
    public Flight[] allSortedBy(SortField field, SortAlgorithm algorithm) {
        Flight[] flights = table.values();
        SortingAlgorithms.sort(flights, comparatorFor(field), algorithm);
        return flights;
    }

        /**
     * Same as above, but DELAY uses the live delay the Flights table shows: a flight still waiting
     * has been delayed for (clock - scheduled time) minutes, an emergency is never counted as delayed.
     */
    public Flight[] allSortedBy(SortField field, SortAlgorithm algorithm, int clockMinutes) {
        if (field != SortField.DELAY) return allSortedBy(field, algorithm);
        Flight[] flights = table.values();
        Comparator<Flight> byLiveDelay = (a, b) -> {
            int r = Integer.compare(liveDelay(b, clockMinutes), liveDelay(a, clockMinutes));
            return r != 0 ? r : a.getFlightId().compareTo(b.getFlightId());
        };
        SortingAlgorithms.sort(flights, byLiveDelay, algorithm);
        return flights;
    }

    /** Delay in minutes at this moment (waiting flights: time already spent past the schedule). */
    public static int liveDelay(Flight f, int clockMinutes) {
        boolean waiting = f.getStatus() == FlightStatus.WAITING || f.getStatus() == FlightStatus.SCHEDULED;
        if (!waiting) return f.getDelayMinutes();
        return f.getPriority() == Priority.EMERGENCY ? 0 : Math.max(0, clockMinutes - f.getScheduledTime());
    }

    /** Binary search on the list sorted by time. Returns one flight with that time, or null. */
    public Flight searchByTime(int scheduledTime) {
        Flight[] sorted = allSortedBy(SortField.TIME);
        int i = SearchAlgorithms.binarySearch(sorted, probe("", scheduledTime),
                Comparator.comparingInt(Flight::getScheduledTime));
        return i < 0 ? null : sorted[i];
    }

    /** Linear search. Returns the first flight of that airline, or null. */
    public Flight findFirstByAirline(String airline) {
        Flight[] flights = table.values();
        int i = SearchAlgorithms.linearSearch(flights, probe(airline, 0),
                (x, y) -> x.getAirline().equalsIgnoreCase(y.getAirline()) ? 0 : 1);
        return i < 0 ? null : flights[i];
    }

    /** One line that explains the hash lookup, for the screen and the demo. */
    public String describeLookup(String flightId) {
        String id = normalise(flightId);
        int slot = table.slotOf(id);
        int probes = table.probesFor(id);
        if (slot < 0) {
            return id + " not found after " + probes + " probe(s)";
        }
        return id + " found in slot " + slot + " (home slot " + table.homeSlot(id)
                + ") after " + probes + " probe(s)";
    }

    /** Text picture of the hash table for the demo. */
    public String dumpHashTable() { return table.dump(); }

    private static Comparator<Flight> comparatorFor(SortField field) {
        return switch (field) {
            case TIME -> BY_TIME;
            case DELAY -> BY_DELAY;
            case PRIORITY -> BY_PRIORITY;
        };
    }

    private static String normalise(String id) {
        return id == null ? null : id.trim().toUpperCase();
    }

    /** A throw-away flight that only carries the value we search for. */
    private static Flight probe(String airline, int time) {
        return new Flight("?", airline, "", "", FlightType.ARRIVAL, Priority.NORMAL, 100, time);
    }
}