package com.airporttower.airporttower.web;

/** Thrown when a flight ID is not in the hash table. Becomes HTTP 404. */
public class FlightNotFoundException extends RuntimeException {
    public FlightNotFoundException(String flightId) {
        super("Flight not found: " + flightId);
    }
}
