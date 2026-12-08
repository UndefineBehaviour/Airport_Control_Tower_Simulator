package com.airporttower.airporttower.web.dto;

import com.airporttower.airporttower.engine.PlannedSlot;
import com.airporttower.airporttower.engine.RunwayConflict;

/**
 * The runway timeline: one row per runway with its planned blocks, flights no runway can take, and the conflicts.
 * windowStart/windowEnd is the time range the chart should show.
 */
public record TimelineView(int clockMinutes, int windowStart, int windowEnd, Row[] rows, PlannedSlot[] unassigned,
                           RunwayConflict[] conflicts, double averagePredictedDelay) {

    public record Row(int runway, String mode, String status, int unavailableMinutes, PlannedSlot[] slots) {
    }
}
