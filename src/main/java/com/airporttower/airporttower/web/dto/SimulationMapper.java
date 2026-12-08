package com.airporttower.airporttower.web.dto;

import com.airporttower.airporttower.engine.Simulator;
import com.airporttower.airporttower.engine.TowerStats;
import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FuelLevel;
import com.airporttower.airporttower.model.Gate;
import com.airporttower.airporttower.model.Runway;
import com.airporttower.airporttower.model.RunwayMode;
import com.airporttower.airporttower.model.RunwayStatus;

/** Copies engine objects into immutable views so the web layer never hands out engine internals. */
public final class SimulationMapper {
    private static final int LOG_LINES = 40;

    private SimulationMapper() {
    }

    public static FlightView toView(Flight f) {
        if (f == null) {
            return null;
        }
        return new FlightView(f.getFlightId(), f.getAirline(), f.getOriginCity(), f.getDestinationCity(),
                f.getType().name(), f.getPriority().name(), f.getStatus().name(),
                f.getFuelPercent(), f.getScheduledTime(), f.getDelayMinutes());
    }

    public static SimulationState toState(Simulator sim, boolean autoRun) {
        Runway[] runways = sim.getRunways();
        int[] runwayTimers = sim.getRunwayTimers();
        RunwayView[] runwayViews = new RunwayView[runways.length];
        for (int i = 0; i < runways.length; i++) {
            boolean free = runways[i].isFree();
            runwayViews[i] = new RunwayView(runways[i].getNumber(), free,
                    toView(runways[i].getCurrentFlight()), free ? 0 : runwayTimers[i],
                    runways[i].getStatus().name(), runways[i].getMode().name(),
                    runways[i].getUnavailableMinutes(), runways[i].isAvailable());
        }

        Gate[] gates = sim.getGates();
        int[] gateTimers = sim.getGateTimers();
        GateView[] gateViews = new GateView[gates.length];
        for (int i = 0; i < gates.length; i++) {
            boolean free = gates[i].isFree();
            gateViews[i] = new GateView(gates[i].getName(), free,
                    toView(gates[i].getParkedFlight()), free ? 0 : gateTimers[i]);
        }

        // Waiting flights in time order: an in-order walk of our binary search tree.
        Flight[] waiting = sim.getScheduler().scheduleInTimeOrder();
        FlightView[] waitingViews = new FlightView[waiting.length];
        for (int i = 0; i < waiting.length; i++) {
            waitingViews[i] = toView(waiting[i]);
        }

        Flight next = sim.getScheduler().peekNextFlight();
        TowerStats s = TowerStats.of(sim);
        StatsView stats = new StatsView(s.getTotalFlights(), s.getWaiting(), s.getCompleted(), s.getCancelled(),
                s.getEmergencies(), s.getAverageDelay(), s.getBusyRunways(), s.getRunways(),
                s.getBusyGates(), s.getGates(), s.getUndoSteps(), s.runwayUtilisation(), s.gateOccupancy());

        return new SimulationState(sim.getClockMinutes(), autoRun, runwayViews, gateViews, waitingViews,
                next == null ? null : next.getFlightId(), stats, sim.getRecentLogs(LOG_LINES),
                alerts(sim), sim.getUndoManager().canUndo(), sim.getUndoManager().peekLastDescription());
    }

    /** Short messages for the alert strip: closed runways, fuel warnings, active emergencies. */
    private static String[] alerts(Simulator sim) {
        String[] out = new String[0];
        for (Runway r : sim.getRunways()) {
            if (!r.isAvailable()) {
                String text = r.getStatus() == RunwayStatus.MAINTENANCE
                        ? "RWY-" + r.getNumber() + " closed for maintenance"
                        : "RWY-" + r.getNumber() + " unavailable for " + r.getUnavailableMinutes() + " more min";
                out = append(out, text);
            } else if (r.getMode() != RunwayMode.MIXED) {
                out = append(out, "RWY-" + r.getNumber() + " is " + r.getMode().name().replace('_', ' ').toLowerCase());
            }
        }
        for (Flight f : sim.getScheduler().fuelWarnings()) {
            out = append(out, "Fuel " + FuelLevel.of(f.getFuelPercent()).name().toLowerCase() + ": "
                    + f.getFlightId() + " at " + f.getFuelPercent() + "%");
        }
        TowerStats s = TowerStats.of(sim);
        if (s.getEmergencies() > 0) {
            out = append(out, s.getEmergencies() + " emergency flight(s) in the system");
        }
        return out;
    }

    private static String[] append(String[] arr, String value) {
        String[] bigger = java.util.Arrays.copyOf(arr, arr.length + 1);
        bigger[arr.length] = value;
        return bigger;
    }
}
