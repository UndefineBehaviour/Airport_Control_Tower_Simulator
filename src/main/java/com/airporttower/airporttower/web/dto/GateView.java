package com.airporttower.airporttower.web.dto;

/** A gate; flight is null while the gate is free. */
public record GateView(String name, boolean free, FlightView flight, int minutesLeft) {
}
