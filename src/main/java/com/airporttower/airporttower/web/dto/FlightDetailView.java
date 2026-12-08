package com.airporttower.airporttower.web.dto;

import com.airporttower.airporttower.engine.FlightTelemetry;
import com.airporttower.airporttower.engine.PlannedSlot;

/** One flight found through the hash table: its telemetry, how the lookup went, and its planned runway slot. */
public record FlightDetailView(FlightTelemetry telemetry, String hashLookup, PlannedSlot plannedSlot) {
}
