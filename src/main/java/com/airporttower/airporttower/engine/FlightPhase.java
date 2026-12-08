package com.airporttower.airporttower.engine;

/** Where a flight is in its journey, as shown in the tracker. Altitude and speed are simulated from this. */
public enum FlightPhase {
    EN_ROUTE("En route"),
    HOLDING("Holding"),
    LANDING("On runway (landing)"),
    LANDED("Landed"),
    BOARDING("Boarding"),
    HOLDING_POINT("Holding point"),
    TAKEOFF("On runway (takeoff)"),
    CLIMBING("Climbing out"),
    DEPARTED("Departed"),
    CANCELLED("Cancelled");

    private final String label;

    FlightPhase(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }
}
