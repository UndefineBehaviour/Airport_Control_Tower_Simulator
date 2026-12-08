package com.airporttower.airporttower.web.dto;

import com.airporttower.airporttower.engine.FlightTelemetry;

/**
 * Emergency panel: active emergencies, fuel warnings, history (newest first), counts per category, and the waiting
 * flights in the order the max-heap would hand them out (next first).
 */
public record EmergencyView(FlightTelemetry[] active, FlightTelemetry[] fuelWarnings,
                            EmergencyEntry[] history, CategoryCount[] counts, String[] categories,
                            FlightView[] heapOrder) {

    public record EmergencyEntry(int minute, String flightId, String category, boolean autoDeclared,
                                 String previousPriority, int fuelPercent, boolean reverted) {
    }

    public record CategoryCount(String category, String label, int count) {
    }
}
