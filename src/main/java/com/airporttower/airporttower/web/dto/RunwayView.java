package com.airporttower.airporttower.web.dto;

/** A runway with its rules; flight is null while the runway is free. mode and status travel as strings. */
public record RunwayView(int number, boolean free, FlightView flight, int minutesLeft,
                         String status, String mode, int unavailableMinutes, boolean available) {
}
