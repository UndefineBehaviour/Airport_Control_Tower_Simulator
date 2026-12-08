package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.EmergencyCategory;
import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.Gate;
import com.airporttower.airporttower.model.Priority;
import com.airporttower.airporttower.model.Runway;

import java.util.Objects;

/**
 * Simulation clock and core operational loop.
 * One tick = one simulated minute. Pure engine class (no JavaFX imports).
 * Each tick: generates flights, dispatches runways via Scheduler, updates gates, and logs events.
 */
public class Simulator {
    private static final int DEFAULT_RUNWAYS = 2;
    private static final int DEFAULT_GATES = 4;
    /** Minutes a flight holds a runway. The schedule planner uses the same number. */
    public static final int RUNWAY_OCCUPANCY_MINUTES = 2;
    private static final int GATE_TURNAROUND_MINUTES = 4;

    private final Scheduler scheduler;
    private final FlightRegistry registry;
    private final FlightGenerator generator;
    private final EventLogger logger;
    private final UndoManager undoManager;

    private final Runway[] runways;
    private final int[] runwayTimers;
    private final Gate[] gates;
    private final int[] gateTimers;

    private final RunwayManager runwayManager;
    private final AnalyticsRecorder analytics;

    private int clockMinutes = 0;

    /** Standalone constructor with 2 runways, 4 gates, and initial sample traffic. */
    public Simulator() {
        this(DEFAULT_RUNWAYS, DEFAULT_GATES);
    }

    /** Configurable constructor creating runways and gates. */
    public Simulator(int runwayCount, int gateCount) {
        this.registry = new FlightRegistry();
        this.logger = new EventLogger();
        this.undoManager = new UndoManager();
        this.scheduler = new Scheduler(registry, logger, undoManager);
        this.generator = new FlightGenerator();

        this.runways = createRunways(runwayCount);
        this.runwayTimers = new int[runways.length];
        this.gates = createGates(gateCount);
        this.gateTimers = new int[gates.length];
        this.runwayManager = new RunwayManager(runways, logger, undoManager, () -> clockMinutes);
        this.analytics = new AnalyticsRecorder(runways.length, gates.length);

        seedInitialTraffic();
    }

    /** Integrated constructor sharing engine components across all parts. */
    public Simulator(Scheduler scheduler, FlightRegistry registry, FlightGenerator generator,
                     EventLogger logger, UndoManager undoManager, int runwayCount, int gateCount) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.registry = Objects.requireNonNull(registry, "registry");
        this.generator = Objects.requireNonNull(generator, "generator");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.undoManager = Objects.requireNonNull(undoManager, "undoManager");

        this.runways = createRunways(runwayCount);
        this.runwayTimers = new int[runways.length];
        this.gates = createGates(gateCount);
        this.gateTimers = new int[gates.length];
        this.runwayManager = new RunwayManager(runways, logger, undoManager, () -> clockMinutes);
        this.analytics = new AnalyticsRecorder(runways.length, gates.length);
    }

    /**
     * Advances the simulation by one minute:
     * 0. Temporary runway closures count down
     * 1. Updates active runways and parks landed arrivals at gates
     * 2. Updates parked gates and releases completed turnarounds
     * 3. Generates incoming/outgoing flights periodically
     * 4. Holding arrivals burn fuel; critical fuel escalates to an emergency
     * 5. Assigns each free, open runway the best flight it may take (due, and suitable for the runway)
     * 6. Records one analytics reading
     */
    public void tick() {
        clockMinutes++;
        scheduler.setClockMinutes(clockMinutes);
        runwayManager.tick();

        // 1. Update active runways
        for (int i = 0; i < runways.length; i++) {
            Runway runway = runways[i];
            if (!runway.isFree()) {
                runwayTimers[i]--;
                if (runwayTimers[i] <= 0) {
                    Flight finished = runway.getCurrentFlight();
                    runway.release();
                    finished.setStatus(FlightStatus.COMPLETED);
                    finished.setCompletedAtMinute(clockMinutes);

                    if (finished.getType() == FlightType.ARRIVAL) {
                        Gate freeGate = findFreeGate();
                        if (freeGate != null) {
                            freeGate.park(finished);
                            gateTimers[gateIndexOf(freeGate)] = GATE_TURNAROUND_MINUTES;
                            recordLog("T+" + clockMinutes + "m | RWY-" + runway.getNumber()
                                    + " landed " + finished.getFlightId() + " -> parked at Gate " + freeGate.getName());
                        } else {
                            recordLog("T+" + clockMinutes + "m | RWY-" + runway.getNumber()
                                    + " landed " + finished.getFlightId() + " (all gates full, apron hold)");
                        }
                    } else {
                        recordLog("T+" + clockMinutes + "m | RWY-" + runway.getNumber()
                                + " takeoff completed for " + finished.getFlightId()
                                + " -> " + finished.getDestinationCity());
                    }
                }
            }
        }

        // 2. Update occupied gates
        for (int g = 0; g < gates.length; g++) {
            Gate gate = gates[g];
            if (!gate.isFree()) {
                gateTimers[g]--;
                if (gateTimers[g] <= 0) {
                    Flight departingGate = gate.getParkedFlight();
                    gate.leave();
                    recordLog("T+" + clockMinutes + "m | Gate " + gate.getName()
                            + " vacated by " + departingGate.getFlightId());
                }
            }
        }

        // 3. Generate new flight traffic every 2 minutes or when queue runs low
        if (clockMinutes % 2 == 1 || scheduler.getWaitingCount() < 2) {
            Flight generated = nextUniqueFlight();
            scheduler.submit(generated);
            recordLog("T+" + clockMinutes + "m | New flight " + generated.getFlightId()
                    + " (" + generated.getType() + ", " + generated.getPriority()
                    + ", fuel " + generated.getFuelPercent() + "%)");
        }

        // 4. Holding arrivals burn fuel
        scheduler.burnFuel(clockMinutes);

        // 5. Assign flights to free runways that are open and suitable (never to a closed runway)
        for (int i = 0; i < runways.length; i++) {
            Runway runway = runways[i];
            if (runway.isFree() && runway.isAvailable()) {
                Flight next = scheduler.nextForRunway(runway, clockMinutes);
                if (next != null) {
                    next.setDelayMinutes(Math.max(0, clockMinutes - next.getScheduledTime()));
                    runway.assign(next);
                    runwayTimers[i] = RUNWAY_OCCUPANCY_MINUTES;
                    String tag = next.getPriority() == Priority.EMERGENCY ? "[EMERGENCY] " : "";
                    recordLog("T+" + clockMinutes + "m | " + tag + "RWY-" + runway.getNumber()
                            + " cleared " + next.getFlightId() + " (" + next.getType() + ", " + next.getPriority() + ")");
                }
            }
        }

        // 6. One reading for the analytics charts
        analytics.record(this);
    }

    /** Declares a general emergency via the Scheduler and logs the event. */
    public void triggerEmergency(String flightId) {
        triggerEmergency(flightId, EmergencyCategory.GENERAL);
    }

    /** Declares an emergency of a given category. Throws if the flight cannot be rescheduled. */
    public void triggerEmergency(String flightId, EmergencyCategory category) {
        scheduler.declareEmergency(flightId, category);
        recordLog("T+" + clockMinutes + "m | [ALERT] Emergency declared for " + flightId.trim().toUpperCase()
                + " (" + category.getLabel() + ")");
    }

    /** Undoes the last reversible scheduler action via UndoManager. */
    public boolean undoLastAction() {
        String description = undoManager.peekLastDescription();
        boolean undone = undoManager.undoLast();
        if (undone) {
            recordLog("T+" + clockMinutes + "m | Undone: " + description);
        }
        return undone;
    }

    public int getClockMinutes() { return clockMinutes; }
    public Runway[] getRunways() { return runways; }
    public int[] getRunwayTimers() { return runwayTimers; }
    public Gate[] getGates() { return gates; }
    public int[] getGateTimers() { return gateTimers; }
    public Scheduler getScheduler() { return scheduler; }
    public FlightRegistry getRegistry() { return registry; }
    public EventLogger getLogger() { return logger; }
    public UndoManager getUndoManager() { return undoManager; }
    // ---------- flight management (the Flights screen) ----------

    /**
     * Adds a flight made by hand: it goes into the registry (hash table) and the scheduler (heap and BST) and is
     * logged. Throws IllegalArgumentException when the ID already exists. Time: O(log n) plus a hash insert.
     */
    public void addFlight(Flight flight) {
        registry.add(flight);          // refuses a duplicate ID before anything else changes
        scheduler.submit(flight);
        recordLog("T+" + clockMinutes + "m | Flight added: " + flight.getFlightId() + " (" + flight.getType()
                + ", " + flight.getPriority() + ", fuel " + flight.getFuelPercent() + "%)");
    }

    /** Creates a random flight with an ID nobody uses yet and adds it. Returns it. */
    public Flight addRandomFlight() {
        Flight f = nextUniqueFlight();
        addFlight(f);
        return f;
    }

    /** Cancels a flight; the scheduler skips it from now on. False if it is unknown, already cancelled or completed. */
    public boolean cancelFlight(String flightId) {
        boolean cancelled = registry.cancel(flightId);
        if (cancelled) {
            recordLog("T+" + clockMinutes + "m | Flight cancelled: " + flightId.trim().toUpperCase());
        }
        return cancelled;
    }

    /**
     * Removes a flight from the registry (its hash slot is marked deleted). A flight that is still waiting is cancelled
     * first so the scheduler skips it. False if the flight does not exist.
     */
    public boolean removeFlight(String flightId) {
        registry.cancel(flightId);
        boolean removed = registry.remove(flightId);
        if (removed) {
            recordLog("T+" + clockMinutes + "m | Flight removed: " + flightId.trim().toUpperCase());
        }
        return removed;
    }

    /** Next generated flight whose ID is not already in the registry (a flight added by hand may use a generator ID). */
    private Flight nextUniqueFlight() {
        for (int attempt = 0; attempt < 1000; attempt++) {
            Flight f = generator.next(clockMinutes);
            if (registry.find(f.getFlightId()) == null) {
                return f;
            }
        }
        throw new IllegalStateException("Could not generate a flight with a free ID");
    }

    public FlightGenerator getGenerator() { return generator; }
    public RunwayManager getRunwayManager() { return runwayManager; }
    public AnalyticsRecorder getAnalytics() { return analytics; }

    /** Newest log entries first, at most count of them. */
    public String[] getRecentLogs(int count) {
        return logger.recent(count);
    }

    private void seedInitialTraffic() {
        Flight[] initial = generator.nextBatch(4, 0);
        for (Flight f : initial) {
            scheduler.submit(f);
        }
        recordLog("T+0m | Tower initialized with " + runways.length + " runways, "
                + gates.length + " gates, and " + initial.length + " scheduled flights");
    }

    private Gate findFreeGate() {
        for (Gate gate : gates) {
            if (gate.isFree()) {
                return gate;
            }
        }
        return null;
    }

    private int gateIndexOf(Gate target) {
        for (int i = 0; i < gates.length; i++) {
            if (gates[i] == target) {
                return i;
            }
        }
        return 0;
    }

    private Runway[] createRunways(int count) {
        int safeCount = Math.max(1, count);
        Runway[] arr = new Runway[safeCount];
        for (int i = 0; i < safeCount; i++) {
            arr[i] = new Runway(i + 1);
        }
        return arr;
    }

    private Gate[] createGates(int count) {
        int safeCount = Math.max(1, count);
        Gate[] arr = new Gate[safeCount];
        for (int i = 0; i < safeCount; i++) {
            char terminal = (char) ('A' + (i / 2));
            int num = (i % 2) + 1;
            arr[i] = new Gate("" + terminal + num);
        }
        return arr;
    }

    private void recordLog(String entry) {
        logger.log(entry);
    }
}
