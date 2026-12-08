package com.airporttower.airporttower.model;

/**
 * A runway that can serve one flight at a time, with its own rules: the traffic it accepts
 * (mode) and whether it is open (status). Only an OPEN runway that accepts the flight's type may be
 * assigned that flight. Closing a busy runway does not remove the flight on it; that flight finishes
 * and the runway simply takes nobody new.
 */
public class Runway {
    private final int number;
    private Flight currentFlight;   // null when free
    private RunwayMode mode = RunwayMode.MIXED;
    private RunwayStatus status = RunwayStatus.OPEN;
    private int unavailableMinutes; // minutes left while TEMPORARILY_UNAVAILABLE

    public Runway(int number) { this.number = number; }

    public int getNumber() { return number; }
    public boolean isFree() { return currentFlight == null; }
    public Flight getCurrentFlight() { return currentFlight; }
    public void assign(Flight f) { this.currentFlight = f; }
    public void release() { this.currentFlight = null; }

    public RunwayMode getMode() { return mode; }

    public void setMode(RunwayMode mode) {
        if (mode == null) {
            throw new IllegalArgumentException("Runway mode must not be null");
        }
        this.mode = mode;
    }

    public RunwayStatus getStatus() { return status; }
    public int getUnavailableMinutes() { return unavailableMinutes; }
    public boolean isAvailable() { return status == RunwayStatus.OPEN; }

    /** True when the runway is open and accepts this kind of flight. Says nothing about being free right now. */
    public boolean canHandle(FlightType type) {
        return isAvailable() && mode.accepts(type);
    }

    public void closeForMaintenance() {
        this.status = RunwayStatus.MAINTENANCE;
        this.unavailableMinutes = 0;
    }

    public void closeTemporarily(int minutes) {
        if (minutes <= 0) {
            throw new IllegalArgumentException("Temporary closure needs at least 1 minute");
        }
        this.status = RunwayStatus.TEMPORARILY_UNAVAILABLE;
        this.unavailableMinutes = minutes;
    }

    public void reopen() {
        this.status = RunwayStatus.OPEN;
        this.unavailableMinutes = 0;
    }

    /** Restores a saved closure state exactly (used by undo). */
    public void restore(RunwayStatus savedStatus, int savedMinutes) {
        this.status = savedStatus;
        this.unavailableMinutes = savedMinutes;
    }

    /** One simulated minute passes. Returns true when a temporary closure just ended. */
    public boolean tickAvailability() {
        if (status != RunwayStatus.TEMPORARILY_UNAVAILABLE) {
            return false;
        }
        unavailableMinutes--;
        if (unavailableMinutes <= 0) {
            reopen();
            return true;
        }
        return false;
    }
}
