package com.airporttower.airporttower.web.dto;

/** Result of a search. mode is ID (hash table), TIME (binary search) or AIRLINE (linear search). */
public record SearchResultView(String mode, String query, boolean found, String explanation, FlightView flight) {
}
