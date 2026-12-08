package com.airporttower.airporttower.model;

/** An airport gate that holds one parked flight. Owner: Part 3 (logic), Part 4 (display). */
public class Gate {
    private final String name;      // e.g. "A1"
    private Flight parkedFlight;    // null when free

    public Gate(String name) { this.name = name; }

    public String getName() { return name; }
    public boolean isFree() { return parkedFlight == null; }
    public Flight getParkedFlight() { return parkedFlight; }
    public void park(Flight f) { this.parkedFlight = f; }
    public void leave() { this.parkedFlight = null; }
}
