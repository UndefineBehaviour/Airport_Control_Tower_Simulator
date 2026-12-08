package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightType;

/**
 * Finds runway conflicts in the SCHEDULED times. Flights arrive here already sorted by time (the in-order walk of our
 * BST), so one sweep is enough: every flight needs a runway for `occupancy` minutes, and a window in which more
 * flights are due than runways can take them is a conflict. Pools checked: ALL flights against all open runways,
 * ARRIVAL flights against runways that accept arrivals, DEPARTURE flights likewise. A pool whose capacity is zero
 * (no open runway accepts that traffic) is reported as NO_RUNWAY.
 * Time: O(n^2) worst case, O(n) typical. Owner: Student 4.
 */
public final class ConflictDetector {
    private ConflictDetector() {
    }

    public static RunwayConflict[] detect(Flight[] sortedByTime, RunwayManager runways, int occupancy) {
        RunwayConflict[] found = new RunwayConflict[0];
        found = scanPool(found, "ALL", null, sortedByTime, runways.openRunways(), occupancy);
        found = scanPool(found, "ARRIVAL", FlightType.ARRIVAL, sortedByTime, runways.capacityFor(FlightType.ARRIVAL), occupancy);
        found = scanPool(found, "DEPARTURE", FlightType.DEPARTURE, sortedByTime, runways.capacityFor(FlightType.DEPARTURE), occupancy);
        return found;
    }

    private static RunwayConflict[] scanPool(RunwayConflict[] found, String pool, FlightType type,
                                             Flight[] sorted, int capacity, int occupancy) {
        // keep only this pool's flights, still in time order
        Flight[] flights = new Flight[sorted.length];
        int n = 0;
        for (Flight f : sorted) {
            if (type == null || f.getType() == type) {
                flights[n++] = f;
            }
        }
        if (n == 0) {
            return found;
        }
        if (capacity == 0) {
            return append(found, new RunwayConflict("NO_RUNWAY", pool, flights[0].getScheduledTime(),
                    flights[n - 1].getScheduledTime() + occupancy, idsOf(flights, 0, n), n, 0));
        }
        int reportedUntil = 0;   // flights before this index were already part of a reported window
        for (int i = 0; i < n; i++) {
            int k = i;
            while (k < n && flights[k].getScheduledTime() < flights[i].getScheduledTime() + occupancy) {
                k++;
            }
            int demand = k - i;
            if (demand > capacity && k > reportedUntil) {
                found = append(found, new RunwayConflict("OVERLOAD", pool, flights[i].getScheduledTime(),
                        flights[k - 1].getScheduledTime() + occupancy, idsOf(flights, i, k), demand, capacity));
                reportedUntil = k;
            }
        }
        return found;
    }

    private static String[] idsOf(Flight[] flights, int from, int to) {
        String[] ids = new String[to - from];
        for (int i = from; i < to; i++) {
            ids[i - from] = flights[i].getFlightId();
        }
        return ids;
    }

    private static RunwayConflict[] append(RunwayConflict[] arr, RunwayConflict c) {
        RunwayConflict[] bigger = java.util.Arrays.copyOf(arr, arr.length + 1);
        bigger[arr.length] = c;
        return bigger;
    }
}
