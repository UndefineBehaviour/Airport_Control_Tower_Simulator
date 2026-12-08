package com.airporttower.airporttower.web;

import com.airporttower.airporttower.ds.sorting.SortAlgorithm;
import com.airporttower.airporttower.engine.DelayPredictor;
import com.airporttower.airporttower.engine.FlightGenerator;
import com.airporttower.airporttower.engine.FlightQueues;
import com.airporttower.airporttower.engine.RouteService;
import com.airporttower.airporttower.engine.Simulator;
import com.airporttower.airporttower.model.EmergencyCategory;
import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.Priority;
import com.airporttower.airporttower.model.SortField;
import com.airporttower.airporttower.model.RunwayMode;
import com.airporttower.airporttower.web.dto.ActionResult;
import com.airporttower.airporttower.web.dto.AnalyticsView;
import com.airporttower.airporttower.web.dto.BstView;
import com.airporttower.airporttower.web.dto.GraphView;
import com.airporttower.airporttower.web.dto.HashTableView;
import com.airporttower.airporttower.web.dto.LogView;
import com.airporttower.airporttower.web.dto.NewFlightRequest;
import com.airporttower.airporttower.web.dto.QueuesView;
import com.airporttower.airporttower.web.dto.RouteRunView;
import com.airporttower.airporttower.web.dto.SearchResultView;
import com.airporttower.airporttower.web.dto.SortedFlightsView;
import com.airporttower.airporttower.web.dto.EmergencyView;
import com.airporttower.airporttower.web.dto.FlightDetailView;
import com.airporttower.airporttower.web.dto.RadarView;
import com.airporttower.airporttower.web.dto.SimulationMapper;
import com.airporttower.airporttower.web.dto.SimulationState;
import com.airporttower.airporttower.web.dto.TimelineView;
import com.airporttower.airporttower.engine.FlightTelemetry;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Owns the one shared Simulator. The engine is not thread-safe, and HTTP requests plus the auto-run timer
 * run on different threads, so every method here is synchronized.
 */
@Service
public class SimulationService {

    private final ViewFactory views;
    private Simulator simulator = new Simulator();
    private FlightQueues queues = new FlightQueues();
    private boolean autoRun;

    public SimulationService(RouteService routes) {
        this.views = new ViewFactory(routes);
        queues.refresh(simulator);
    }

    // ---------- simulation control ----------

    public synchronized SimulationState state() {
        return SimulationMapper.toState(simulator, autoRun);
    }

    public synchronized SimulationState tick() {
        simulator.tick();
        queues.refresh(simulator);
        return state();
    }

    public synchronized SimulationState setAutoRun(boolean enabled) {
        this.autoRun = enabled;
        return state();
    }

    /** Throws IllegalArgumentException (unknown or blank ID, bad category) or IllegalStateException (cannot be rescheduled). */
    public synchronized SimulationState declareEmergency(String flightId, String category) {
        simulator.triggerEmergency(flightId, parseCategory(category));
        queues.refresh(simulator);
        return state();
    }

    /** Throws IllegalStateException when there is nothing to undo. */
    public synchronized SimulationState undo() {
        if (!simulator.undoLastAction()) {
            throw new IllegalStateException("Nothing to undo");
        }
        queues.refresh(simulator);
        return state();
    }

    public synchronized SimulationState reset() {
        this.simulator = new Simulator();
        this.queues = new FlightQueues();
        queues.refresh(simulator);
        this.autoRun = false;
        return state();
    }

    /** Advances one simulated minute per second while auto run is on. */
    @Scheduled(fixedRate = 1000)
    public synchronized void autoTick() {
        if (autoRun) {
            simulator.tick();
            queues.refresh(simulator);
        }
    }

    // ---------- feature 2: runway rules ----------

    /** reason is MAINTENANCE or TEMPORARY; minutes is required for TEMPORARY. */
    public synchronized SimulationState closeRunway(int number, String reason, Integer minutes) {
        String r = reason == null ? "" : reason.trim().toUpperCase();
        if (r.equals("MAINTENANCE")) {
            simulator.getRunwayManager().closeForMaintenance(number);
        } else if (r.equals("TEMPORARY")) {
            if (minutes == null) {
                throw new IllegalArgumentException("A temporary closure needs the number of minutes");
            }
            simulator.getRunwayManager().closeTemporarily(number, minutes);
        } else {
            throw new IllegalArgumentException("Reason must be MAINTENANCE or TEMPORARY");
        }
        return state();
    }

    public synchronized SimulationState openRunway(int number) {
        simulator.getRunwayManager().reopen(number);
        return state();
    }

    public synchronized SimulationState setRunwayMode(int number, String mode) {
        RunwayMode parsed;
        try {
            parsed = RunwayMode.valueOf(mode == null ? "" : mode.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Mode must be MIXED, ARRIVALS_ONLY or DEPARTURES_ONLY");
        }
        simulator.getRunwayManager().setMode(number, parsed);
        return state();
    }

    // ---------- feature 1: tracking ----------

    public synchronized RadarView radar() {
        return views.radar(simulator, DelayPredictor.plan(simulator));
    }

    public synchronized FlightTelemetry[] flights() {
        return views.flights(simulator, DelayPredictor.plan(simulator));
    }

    public synchronized FlightDetailView flight(String flightId) {
        return views.flight(simulator, DelayPredictor.plan(simulator), flightId);
    }

    // ---------- features 3, 4, 5 ----------

    public synchronized EmergencyView emergencies() {
        return views.emergencies(simulator, DelayPredictor.plan(simulator));
    }

    public synchronized AnalyticsView analytics() {
        return views.analytics(simulator, DelayPredictor.plan(simulator));
    }

    public synchronized TimelineView timeline() {
        return views.timeline(simulator, DelayPredictor.plan(simulator));
    }

    // ---------- restored screen: flights (add, random, cancel, remove, search, sort, hash table) ----------

    /** Validates the form like the old desktop screen did, then adds the flight to the registry and the scheduler. */
    public synchronized ActionResult addFlight(NewFlightRequest r) {
        if (r == null) {
            throw new IllegalArgumentException("Flight details are required.");
        }
        String id = r.flightId() == null ? "" : r.flightId().trim().toUpperCase();
        String airline = r.airline() == null ? "" : r.airline().trim();
        if (id.isEmpty() || airline.isEmpty()) {
            throw new IllegalArgumentException("Flight ID and airline are required.");
        }
        String origin = canonicalCity(r.origin());
        String destination = canonicalCity(r.destination());
        if (origin == null || destination == null || origin.equals(destination)) {
            throw new IllegalArgumentException("Choose two different cities.");
        }
        FlightType type = parseEnum(FlightType.class, r.type(), "Type must be ARRIVAL or DEPARTURE.");
        Priority priority = parseEnum(Priority.class, r.priority(), "Priority must be EMERGENCY, VIP, NORMAL or CARGO.");
        String home = FlightGenerator.HOME_AIRPORT;
        if (type == FlightType.ARRIVAL && !destination.equals(home)) {
            throw new IllegalArgumentException("An arrival must land at " + home + ".");
        }
        if (type == FlightType.DEPARTURE && !origin.equals(home)) {
            throw new IllegalArgumentException("A departure must leave from " + home + ".");
        }
        if (type == FlightType.DEPARTURE && priority == Priority.EMERGENCY) {
            throw new IllegalArgumentException("Emergency priority is for arrivals. Declare an emergency on the Emergencies tab instead.");
        }
        if (r.fuelPercent() == null || r.scheduledTime() == null) {
            throw new IllegalArgumentException("Fuel and time must be whole numbers.");
        }
        if (r.fuelPercent() < 0 || r.fuelPercent() > 100) {
            throw new IllegalArgumentException("Fuel must be between 0 and 100.");
        }
        if (r.scheduledTime() < 0) {
            throw new IllegalArgumentException("Time cannot be negative.");
        }
        Flight f = new Flight(id, airline, origin, destination, type, priority, r.fuelPercent(), r.scheduledTime());
        simulator.addFlight(f);          // throws if the ID already exists
        queues.refresh(simulator);
        return new ActionResult("Added " + f.getFlightId() + ".", SimulationMapper.toView(f));
    }

    public synchronized ActionResult addRandomFlight() {
        Flight f = simulator.addRandomFlight();
        queues.refresh(simulator);
        return new ActionResult("Added random flight " + f.getFlightId() + ".", SimulationMapper.toView(f));
    }

    /** Throws FlightNotFoundException (unknown) or IllegalStateException (already cancelled or completed). */
    public synchronized ActionResult cancelFlight(String flightId) {
        Flight f = requireFlight(flightId);
        if (!simulator.cancelFlight(flightId)) {
            throw new IllegalStateException(f.getFlightId() + " is already cancelled or completed.");
        }
        queues.refresh(simulator);
        return new ActionResult("Cancelled " + f.getFlightId() + ". The scheduler will skip it.", SimulationMapper.toView(f));
    }

    public synchronized ActionResult removeFlight(String flightId) {
        Flight f = requireFlight(flightId);
        simulator.removeFlight(flightId);
        queues.refresh(simulator);
        return new ActionResult("Removed " + f.getFlightId()
                + " from the registry. Its hash table slot is now marked deleted.", SimulationMapper.toView(f));
    }

    public synchronized SearchResultView searchFlights(String mode, String query) {
        return views.search(simulator, mode, query);
    }

    public synchronized SortedFlightsView sortedFlights(String field, String algorithm) {
        SortField f = parseEnum(SortField.class, field, "Sort field must be TIME, DELAY or PRIORITY.");
        SortAlgorithm a = parseEnum(SortAlgorithm.class, algorithm,
                "Algorithm must be BUBBLE, INSERTION, SELECTION or SHELL.");
        return views.sorted(simulator, DelayPredictor.plan(simulator), f, a);
    }

    public synchronized HashTableView hashTable() {
        return views.hashTable(simulator);
    }

    // ---------- restored screen: queues and lists, schedule tree, log ----------

    public synchronized QueuesView queues() {
        return views.queues(simulator, queues);
    }

    /** Moves the flight history cursor back (older) or forward (newer). Stays put at the ends. */
    public synchronized QueuesView moveHistory(boolean back) {
        if (back) {
            queues.getHistory().moveBack();
        } else {
            queues.getHistory().moveForward();
        }
        return queues();
    }

    public synchronized BstView bst(String order) {
        return views.bst(simulator, order);
    }

    public synchronized LogView log(String filter) {
        return views.log(simulator, filter);
    }

    // ---------- restored screen: route map ----------

    public GraphView graph() {
        return views.graph();
    }

    public RouteRunView route(String algorithm, String from, String to) {
        return views.route(algorithm, from, to);
    }

    // ---------- helpers ----------

    private Flight requireFlight(String flightId) {
        Flight f = simulator.getRegistry().find(flightId);
        if (f == null) {
            throw new FlightNotFoundException(flightId == null ? "" : flightId.trim().toUpperCase());
        }
        return f;
    }

    /** The city name as the generator spells it (case-insensitive), or null if it is not one of our cities. */
    private static String canonicalCity(String city) {
        if (city == null) {
            return null;
        }
        for (String c : FlightGenerator.CITIES) {
            if (c.equalsIgnoreCase(city.trim())) {
                return c;
            }
        }
        return null;
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value, String message) {
        try {
            return Enum.valueOf(type, value == null ? "" : value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(message);
        }
    }

    private static EmergencyCategory parseCategory(String category) {
        if (category == null || category.isBlank()) {
            return EmergencyCategory.GENERAL;
        }
        try {
            return EmergencyCategory.valueOf(category.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown emergency category: " + category);
        }
    }
}
