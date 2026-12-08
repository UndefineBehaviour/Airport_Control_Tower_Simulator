package com.airporttower.airporttower.web.dto;

/** What happened after add, random, cancel or remove: a message for the screen and the flight concerned. */
public record ActionResult(String message, FlightView flight) {
}
