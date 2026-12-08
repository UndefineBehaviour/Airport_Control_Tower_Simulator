package com.airporttower.airporttower.engine;

/** The planned runway use for the next minutes, plus the conflicts found. Slots are sorted by start time. */
public class SchedulePlan {
    private final int clockMinutes;
    private final PlannedSlot[] slots;
    private final RunwayConflict[] conflicts;

    SchedulePlan(int clockMinutes, PlannedSlot[] slots, RunwayConflict[] conflicts) {
        this.clockMinutes = clockMinutes;
        this.slots = slots.clone();
        this.conflicts = conflicts.clone();
    }

    public int getClockMinutes() { return clockMinutes; }
    public PlannedSlot[] getSlots() { return slots.clone(); }
    public RunwayConflict[] getConflicts() { return conflicts.clone(); }
    public int slotCount() { return slots.length; }

    /** The planned slot of a flight, or null if it has none. Time: O(n). */
    public PlannedSlot slotFor(String flightId) {
        if (flightId == null) {
            return null;
        }
        for (PlannedSlot s : slots) {
            if (s.flightId().equalsIgnoreCase(flightId.trim())) {
                return s;
            }
        }
        return null;
    }

    /** Average predicted delay of the flights that are still waiting, in minutes. */
    public double averagePredictedDelay() {
        int count = 0;
        long sum = 0;
        for (PlannedSlot s : slots) {
            if (!s.current()) {
                count++;
                sum += s.predictedDelay();
            }
        }
        return count == 0 ? 0 : (double) sum / count;
    }
}
