package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.EmergencyCategory;
import com.airporttower.airporttower.model.Priority;

/** One entry of the emergency history. Only the reverted flag can change, when the action is undone. */
public class EmergencyRecord {
    private final int minute;
    private final String flightId;
    private final EmergencyCategory category;
    private final boolean autoDeclared;
    private final Priority previousPriority;
    private final int fuelPercent;   // fuel at the moment of the declaration
    private boolean reverted;

    public EmergencyRecord(int minute, String flightId, EmergencyCategory category, boolean autoDeclared,
                           Priority previousPriority, int fuelPercent) {
        this.minute = minute;
        this.flightId = flightId;
        this.category = category;
        this.autoDeclared = autoDeclared;
        this.previousPriority = previousPriority;
        this.fuelPercent = fuelPercent;
    }

    public int getMinute() { return minute; }
    public String getFlightId() { return flightId; }
    public EmergencyCategory getCategory() { return category; }
    public boolean isAutoDeclared() { return autoDeclared; }
    public Priority getPreviousPriority() { return previousPriority; }
    public int getFuelPercent() { return fuelPercent; }
    public boolean isReverted() { return reverted; }
    void markReverted() { this.reverted = true; }
}
