package com.airporttower.airporttower.engine;

/**
 * Too many flights wanted at the same time. kind is OVERLOAD (more flights in the window than runways that
 * can take them) or NO_RUNWAY (no open runway accepts this kind of flight at all). pool says which kind of
 * traffic: ALL, ARRIVAL or DEPARTURE.
 */
public record RunwayConflict(String kind, String pool, int startMinute, int endMinute,
                             String[] flightIds, int demand, int capacity) {
}
