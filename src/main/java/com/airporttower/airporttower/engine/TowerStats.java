package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.Gate;
import com.airporttower.airporttower.model.Priority;
import com.airporttower.airporttower.model.Runway;

/**
 * Snapshot of the numbers shown on the statistics panel. Built from the simulator in one pass.
 * of: O(n) in the number of flights. Owner: Student 1.
 */
public class TowerStats {

    private final int clockMinutes;
    private final int totalFlights;
    private final int waiting;
    private final int completed;
    private final int cancelled;
    private final int emergencies;
    private final double averageDelay;
    private final int busyRunways;
    private final int runways;
    private final int busyGates;
    private final int gates;
    private final int undoSteps;

    private TowerStats(Simulator sim) {
        Flight[] all = sim.getRegistry().all();
        int done = 0;
        int cancel = 0;
        int emergency = 0;
        long delaySum = 0;
        for (Flight f : all) {
            if (f.getStatus() == FlightStatus.COMPLETED) {
                done++;
            } else if (f.getStatus() == FlightStatus.CANCELLED) {
                cancel++;
            }
            if (f.getPriority() == Priority.EMERGENCY) {
                emergency++;
            }
            delaySum += f.getDelayMinutes();
        }
        int busyRwy = 0;
        for (Runway r : sim.getRunways()) {
            if (!r.isFree()) {
                busyRwy++;
            }
        }
        int busyGate = 0;
        for (Gate g : sim.getGates()) {
            if (!g.isFree()) {
                busyGate++;
            }
        }
        clockMinutes = sim.getClockMinutes();
        totalFlights = all.length;
        waiting = sim.getScheduler().getWaitingCount();
        completed = done;
        cancelled = cancel;
        emergencies = emergency;
        averageDelay = all.length == 0 ? 0 : (double) delaySum / all.length;
        busyRunways = busyRwy;
        runways = sim.getRunways().length;
        busyGates = busyGate;
        gates = sim.getGates().length;
        undoSteps = sim.getUndoManager().historySize();
    }

    public static TowerStats of(Simulator simulator) {
        return new TowerStats(simulator);
    }

    public int getClockMinutes() { return clockMinutes; }
    public int getTotalFlights() { return totalFlights; }
    public int getWaiting() { return waiting; }
    public int getCompleted() { return completed; }
    public int getCancelled() { return cancelled; }
    public int getEmergencies() { return emergencies; }
    public double getAverageDelay() { return averageDelay; }
    public int getBusyRunways() { return busyRunways; }
    public int getRunways() { return runways; }
    public int getBusyGates() { return busyGates; }
    public int getGates() { return gates; }
    public int getUndoSteps() { return undoSteps; }

    /** Share of runways in use, 0.0 to 1.0. */
    public double runwayUtilisation() {
        return runways == 0 ? 0 : (double) busyRunways / runways;
    }

    /** Share of gates in use, 0.0 to 1.0. */
    public double gateOccupancy() {
        return gates == 0 ? 0 : (double) busyGates / gates;
    }
}