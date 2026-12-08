package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.Priority;

/**
 * One block on the runway timeline: flight flightId uses runway runwayNumber from startMinute to endMinute.
 * runwayNumber 0 means no open runway can take this flight within the planning horizon.
 * current is true for the flight that is on the runway right now.
 */
public record PlannedSlot(String flightId, FlightType type, Priority priority, int runwayNumber,
                          int startMinute, int endMinute, int scheduledTime, int predictedDelay,
                          boolean current, boolean conflict) {

    PlannedSlot withConflict(boolean flag) {
        return new PlannedSlot(flightId, type, priority, runwayNumber, startMinute, endMinute, scheduledTime,
                predictedDelay, current, flag);
    }
}
