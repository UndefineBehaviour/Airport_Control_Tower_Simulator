package com.airporttower.airporttower.web.dto;

import com.airporttower.airporttower.engine.FlightTelemetry;

/** Flights sorted by one of OUR four sorting algorithms. micros is how long the sort took. */
public record SortedFlightsView(String field, String algorithm, String algorithmLabel, String complexity,
                                int count, long micros, FlightTelemetry[] flights) {
}
