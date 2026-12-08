package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.ds.sorting.SortAlgorithm;
import com.airporttower.airporttower.ds.sorting.SortingAlgorithms;
import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.Runway;
import com.airporttower.airporttower.model.RunwayStatus;

/**
 * Predicts when each waiting flight will get a runway by replaying the simulator's own rules minute by minute:
 * runways are visited in order, each takes the best waiting flight that is due and that the runway accepts, and a
 * flight holds a runway for RUNWAY_OCCUPANCY_MINUTES. The waiting flights are first sorted best-first with our own
 * shell sort. Estimated landing/departure time is the slot start; delay is slot start minus scheduled time.
 * It is a prediction: a new emergency or a closure can change it. Time: O(w log w + h * r * w) for w waiting flights,
 * r runways and a horizon of h minutes. Owner: Student 4.
 */
public final class DelayPredictor {
    public static final int HORIZON_MINUTES = 120;
    private static final int NEVER = Integer.MAX_VALUE;

    private DelayPredictor() {
    }

    public static SchedulePlan plan(Simulator sim) {
        int clock = sim.getClockMinutes();
        Runway[] runways = sim.getRunways();
        int[] timers = sim.getRunwayTimers();
        int occupancy = Simulator.RUNWAY_OCCUPANCY_MINUTES;

        PlannedSlot[] slots = new PlannedSlot[0];
        int[] freeAt = new int[runways.length];

        // 1. what is on the runways right now
        for (int r = 0; r < runways.length; r++) {
            int end = clock;
            if (!runways[r].isFree()) {
                end = clock + timers[r];
                Flight f = runways[r].getCurrentFlight();
                slots = append(slots, new PlannedSlot(f.getFlightId(), f.getType(), f.getPriority(),
                        runways[r].getNumber(), end - occupancy, end, f.getScheduledTime(), f.getDelayMinutes(),
                        true, false));
            }
            if (runways[r].getStatus() == RunwayStatus.MAINTENANCE) {
                freeAt[r] = NEVER;
            } else if (runways[r].getStatus() == RunwayStatus.TEMPORARILY_UNAVAILABLE) {
                freeAt[r] = Math.max(end, clock + runways[r].getUnavailableMinutes());
            } else {
                freeAt[r] = end;
            }
        }

        // 2. waiting flights, best first
        Flight[] waiting = sim.getScheduler().waitingHeapSnapshot();
        int usable = 0;
        for (Flight f : waiting) {
            if (f.getStatus() == FlightStatus.WAITING) {
                waiting[usable++] = f;
            }
        }
        Flight[] queue = java.util.Arrays.copyOf(waiting, usable);
        SortingAlgorithms.sort(queue, Scheduler.HEAP_COMPARATOR.reversed(), SortAlgorithm.SHELL);
        boolean[] placed = new boolean[queue.length];
        int remaining = queue.length;

        // 3. replay the simulator minute by minute
        for (int t = clock + 1; t <= clock + HORIZON_MINUTES && remaining > 0; t++) {
            for (int r = 0; r < runways.length && remaining > 0; r++) {
                if (freeAt[r] > t) {
                    continue;
                }
                for (int i = 0; i < queue.length; i++) {
                    Flight f = queue[i];
                    if (!placed[i] && Scheduler.isDue(f, t) && runways[r].getMode().accepts(f.getType())) {
                        placed[i] = true;
                        remaining--;
                        freeAt[r] = t + occupancy;
                        slots = append(slots, new PlannedSlot(f.getFlightId(), f.getType(), f.getPriority(),
                                runways[r].getNumber(), t, t + occupancy, f.getScheduledTime(),
                                Math.max(0, t - f.getScheduledTime()), false, false));
                        break;
                    }
                }
            }
        }

        // 4. flights no open runway can take within the horizon
        for (int i = 0; i < queue.length; i++) {
            if (!placed[i]) {
                Flight f = queue[i];
                slots = append(slots, new PlannedSlot(f.getFlightId(), f.getType(), f.getPriority(), 0,
                        clock + HORIZON_MINUTES, clock + HORIZON_MINUTES, f.getScheduledTime(),
                        Math.max(0, clock + HORIZON_MINUTES - f.getScheduledTime()), false, false));
            }
        }

        // 5. conflicts, from the time-ordered BST of waiting flights
        Flight[] inTimeOrder = sim.getScheduler().scheduleInTimeOrder();
        int live = 0;
        for (Flight f : inTimeOrder) {
            if (f.getStatus() == FlightStatus.WAITING) {
                inTimeOrder[live++] = f;
            }
        }
        RunwayConflict[] conflicts = ConflictDetector.detect(java.util.Arrays.copyOf(inTimeOrder, live),
                sim.getRunwayManager(), occupancy);
        slots = markConflicts(slots, conflicts);
        SortingAlgorithms.sort(slots, (a, b) -> {
            int cmp = Integer.compare(a.startMinute(), b.startMinute());
            return cmp != 0 ? cmp : Integer.compare(a.runwayNumber(), b.runwayNumber());
        }, SortAlgorithm.SHELL);
        return new SchedulePlan(clock, slots, conflicts);
    }

    private static PlannedSlot[] markConflicts(PlannedSlot[] slots, RunwayConflict[] conflicts) {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i].runwayNumber() == 0) {
                slots[i] = slots[i].withConflict(true);
                continue;
            }
            for (RunwayConflict c : conflicts) {
                for (String id : c.flightIds()) {
                    if (id.equalsIgnoreCase(slots[i].flightId())) {
                        slots[i] = slots[i].withConflict(true);
                    }
                }
            }
        }
        return slots;
    }

    private static PlannedSlot[] append(PlannedSlot[] arr, PlannedSlot s) {
        PlannedSlot[] bigger = java.util.Arrays.copyOf(arr, arr.length + 1);
        bigger[arr.length] = s;
        return bigger;
    }
}
