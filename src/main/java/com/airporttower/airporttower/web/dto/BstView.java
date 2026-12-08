package com.airporttower.airporttower.web.dto;

/** The schedule binary search tree walked in one order. */
public record BstView(String order, String orderLabel, int count, FlightView smallest, FlightView largest,
                      FlightView[] flights) {
}
