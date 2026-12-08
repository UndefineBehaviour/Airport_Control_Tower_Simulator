package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.ds.list.CircularLinkedList;
import com.airporttower.airporttower.ds.list.DoublyLinkedList;
import com.airporttower.airporttower.ds.list.LinkedDeque;
import com.airporttower.airporttower.ds.list.LinkedPriorityQueue;
import com.airporttower.airporttower.ds.queue.ArrayQueue;
import com.airporttower.airporttower.ds.queue.CircularQueue;
import com.airporttower.airporttower.ds.sorting.SortAlgorithm;
import com.airporttower.airporttower.ds.sorting.SortingAlgorithms;
import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.Gate;
import com.airporttower.airporttower.model.Priority;
import com.airporttower.airporttower.model.Runway;
import com.airporttower.airporttower.model.SortField;

import java.util.Comparator;

/**
 * The queue and list views of the tower, rebuilt from the simulator after every tick:
 * landing holding pattern (circular queue), takeoff queue (array queue), next-by-priority list
 * (linked priority queue), gate boarding order (deque), runway rotation (circular linked list)
 * and flight history (doubly linked list). The Scheduler heap still decides who really gets a
 * runway; these structures show who is waiting and in which order they arrived.
 * refresh: O(n log n) plus O(n^2) for the priority list and history check. Owner: Student 3.
 */
public class FlightQueues {

    public static final int HOLDING_CAPACITY = 6;

    private static final Comparator<Flight> BY_ARRIVAL_ORDER = (a, b) -> {
        int r = Integer.compare(a.getScheduledTime(), b.getScheduledTime());
        return r != 0 ? r : a.getFlightId().compareTo(b.getFlightId());
    };

    private final CircularQueue<Flight> landing = new CircularQueue<>(HOLDING_CAPACITY);
    private final ArrayQueue<Flight> takeoff = new ArrayQueue<>();
    private final LinkedPriorityQueue<Flight> priorityList = new LinkedPriorityQueue<>(Scheduler.HEAP_COMPARATOR);
    private final LinkedDeque<Flight> boarding = new LinkedDeque<>();
    private final DoublyLinkedList<Flight> history = new DoublyLinkedList<>();
    private final CircularLinkedList<Integer> runwayRotation = new CircularLinkedList<>();

    private int landingOverflow;   // arrivals waiting beyond the holding pattern capacity
    private int nextRunway = 1;

    public CircularQueue<Flight> getLanding() { return landing; }
    public ArrayQueue<Flight> getTakeoff() { return takeoff; }
    public LinkedPriorityQueue<Flight> getPriorityList() { return priorityList; }
    public LinkedDeque<Flight> getBoarding() { return boarding; }
    public DoublyLinkedList<Flight> getHistory() { return history; }
    public int getLandingOverflow() { return landingOverflow; }
    public int getNextRunway() { return nextRunway; }

    /** Rebuilds every structure from the current simulator state. Call once per tick. */
    public void refresh(Simulator simulator) {
        Flight[] waiting = activeOnly(simulator.getScheduler().waitingHeapSnapshot());
        SortingAlgorithms.sort(waiting, BY_ARRIVAL_ORDER, SortAlgorithm.SHELL);

        landing.clear();
        takeoff.clear();
        priorityList.clear();
        landingOverflow = 0;
        for (Flight f : waiting) {
            if (f.getType() == FlightType.ARRIVAL) {
                if (landing.isFull()) {
                    landingOverflow++;
                } else {
                    landing.enqueue(f);
                }
            } else {
                takeoff.enqueue(f);
            }
            priorityList.insert(f);
        }

        boarding.clear();
        for (Gate gate : simulator.getGates()) {
            Flight parked = gate.getParkedFlight();
            if (parked == null) {
                continue;
            }
            if (parked.getPriority() == Priority.EMERGENCY || parked.getPriority() == Priority.VIP) {
                boarding.addFirst(parked);
            } else {
                boarding.addLast(parked);
            }
        }

        updateRotation(simulator.getRunways());
        updateHistory(simulator.getRegistry().allSortedBy(SortField.TIME));
    }

    /** Hands out the runways in turn, one step per refresh. */
    private void updateRotation(Runway[] runways) {
        if (runwayRotation.size() != runways.length) {
            for (Runway r : runways) {
                runwayRotation.add(r.getNumber());
            }
        }
        if (runwayRotation.size() > 0) {
            nextRunway = runwayRotation.next();
        }
    }

    /** Adds flights that have just completed. Flights already in the history are skipped. */
    private void updateHistory(Flight[] allFlights) {
        for (Flight f : allFlights) {
            if (f.getStatus() == FlightStatus.COMPLETED && !history.contains(f)) {
                history.add(f);
            }
        }
    }

    private static Flight[] activeOnly(Flight[] flights) {
        int count = 0;
        for (Flight f : flights) {
            if (isActive(f)) {
                count++;
            }
        }
        Flight[] active = new Flight[count];
        int k = 0;
        for (Flight f : flights) {
            if (isActive(f)) {
                active[k++] = f;
            }
        }
        return active;
    }

    private static boolean isActive(Flight f) {
        return f != null && f.getStatus() != FlightStatus.CANCELLED && f.getStatus() != FlightStatus.COMPLETED;
    }
}