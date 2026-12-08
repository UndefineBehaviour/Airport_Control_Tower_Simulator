package com.airporttower.airporttower.web.dto;

/** One flight as the browser sees it. Enums travel as plain strings. */
public record FlightView(
        String id,
        String airline,
        String origin,
        String destination,
        String type,
        String priority,
        String status,
        int fuelPercent,
        int scheduledTime,
        int delayMinutes) {
}
