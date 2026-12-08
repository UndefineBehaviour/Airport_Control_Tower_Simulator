package com.airporttower.airporttower.model;

/** Availability of a runway. Only OPEN runways may be given a flight. */
public enum RunwayStatus {
    OPEN,
    /** Closed until someone reopens it. */
    MAINTENANCE,
    /** Closed for a number of minutes, then reopens by itself (weather, debris, inspection). */
    TEMPORARILY_UNAVAILABLE
}
