package com.airporttower.airporttower.web;

import com.airporttower.airporttower.ds.graph.AirportGraph;
import com.airporttower.airporttower.ds.graph.AlgorithmResult;
import com.airporttower.airporttower.ds.graph.AlgorithmStep;
import com.airporttower.airporttower.ds.sorting.SortAlgorithm;
import com.airporttower.airporttower.ds.sorting.SortingAlgorithms;
import com.airporttower.airporttower.engine.AnalyticsRecorder;
import com.airporttower.airporttower.engine.EmergencyRecord;
import com.airporttower.airporttower.engine.FlightGenerator;
import com.airporttower.airporttower.engine.FlightQueues;
import com.airporttower.airporttower.engine.RouteService;
import com.airporttower.airporttower.engine.Scheduler;
import com.airporttower.airporttower.engine.FlightTelemetry;
import com.airporttower.airporttower.engine.FlightTracker;
import com.airporttower.airporttower.engine.PlannedSlot;
import com.airporttower.airporttower.engine.SchedulePlan;
import com.airporttower.airporttower.engine.Simulator;
import com.airporttower.airporttower.engine.TowerStats;
import com.airporttower.airporttower.model.Airport;
import com.airporttower.airporttower.model.EmergencyCategory;
import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.Priority;
import com.airporttower.airporttower.model.Runway;
import com.airporttower.airporttower.model.SortField;
import com.airporttower.airporttower.web.dto.AnalyticsView;
import com.airporttower.airporttower.web.dto.BstView;
import com.airporttower.airporttower.web.dto.GraphView;
import com.airporttower.airporttower.web.dto.HashTableView;
import com.airporttower.airporttower.web.dto.LogView;
import com.airporttower.airporttower.web.dto.QueuesView;
import com.airporttower.airporttower.web.dto.RouteRunView;
import com.airporttower.airporttower.web.dto.SearchResultView;
import com.airporttower.airporttower.web.dto.SimulationMapper;
import com.airporttower.airporttower.web.dto.SortedFlightsView;
import com.airporttower.airporttower.web.dto.EmergencyView;
import com.airporttower.airporttower.web.dto.FlightDetailView;
import com.airporttower.airporttower.web.dto.FlightView;
import com.airporttower.airporttower.web.dto.RadarMark;
import com.airporttower.airporttower.web.dto.RadarView;
import com.airporttower.airporttower.web.dto.TimelineView;

import java.util.Arrays;

/** Builds the JSON views for the tabs from the engine. Not thread-safe: SimulationService calls it under its lock. */
final class ViewFactory {
    private static final int MAX_FLIGHT_ROWS = 150;
    private static final int TIMELINE_BEFORE = 4;
    private static final int TIMELINE_AFTER = 40;

    private static final int MAX_QUEUE_ROWS = 15;
    private static final int MAX_SORTED_ROWS = 300;
    private static final int MAX_LOG_ROWS = 200;

    private final FlightTracker tracker;
    private final AirportGraph graph;
    private final RouteService routes;

    ViewFactory(RouteService routes) {
        this.routes = routes;
        this.graph = routes.getGraph();
        this.tracker = new FlightTracker(graph, FlightGenerator.HOME_AIRPORT);
    }

    // ---------- feature 1: flight tracking ----------

    RadarView radar(Simulator sim, SchedulePlan plan) {
        Flight[] all = sim.getRegistry().all();
        FlightTelemetry[] onRadar = new FlightTelemetry[all.length];
        int n = 0;
        for (Flight f : all) {
            FlightTelemetry t = tracker.track(f, sim.getClockMinutes(), plan);
            if (t.onRadar()) {
                onRadar[n++] = t;
            }
        }
        return new RadarView(sim.getClockMinutes(), FlightGenerator.HOME_AIRPORT,
                Arrays.copyOf(onRadar, n), marks());
    }

    /** All flights, newest first, at most MAX_FLIGHT_ROWS, for the searchable flight table. */
    FlightTelemetry[] flights(Simulator sim, SchedulePlan plan) {
        Flight[] all = sim.getRegistry().all();
        int count = Math.min(all.length, MAX_FLIGHT_ROWS);
        FlightTelemetry[] out = new FlightTelemetry[count];
        for (int i = 0; i < count; i++) {
            out[i] = tracker.track(all[all.length - 1 - i], sim.getClockMinutes(), plan);
        }
        return out;
    }

    /** Finds the flight with the hash table (FlightRegistry.find) and reports how the lookup went. */
    FlightDetailView flight(Simulator sim, SchedulePlan plan, String flightId) {
        Flight f = sim.getRegistry().find(flightId);
        if (f == null) {
            throw new FlightNotFoundException(flightId == null ? "" : flightId.trim().toUpperCase());
        }
        return new FlightDetailView(tracker.track(f, sim.getClockMinutes(), plan),
                sim.getRegistry().describeLookup(flightId), plan.slotFor(f.getFlightId()));
    }

    private RadarMark[] marks() {
        Airport home = null;
        for (int i = 0; i < graph.getAirportCount(); i++) {
            if (graph.getAirport(i).getCity().equalsIgnoreCase(FlightGenerator.HOME_AIRPORT)) {
                home = graph.getAirport(i);
            }
        }
        RadarMark[] marks = new RadarMark[graph.getAirportCount()];
        int n = 0;
        for (int i = 0; i < graph.getAirportCount(); i++) {
            Airport a = graph.getAirport(i);
            if (home == null || a == home) {
                continue;
            }
            double dx = a.getX() - home.getX();
            double dy = a.getY() - home.getY();
            double len = Math.sqrt(dx * dx + dy * dy);
            if (len > 0) {
                marks[n++] = new RadarMark(a.getCode(), a.getCity(), Math.round(dx / len * 1000) / 1000.0,
                        Math.round(dy / len * 1000) / 1000.0);
            }
        }
        return Arrays.copyOf(marks, n);
    }

    // ---------- feature 3: emergencies ----------

    EmergencyView emergencies(Simulator sim, SchedulePlan plan) {
        int clock = sim.getClockMinutes();
        Flight[] all = sim.getRegistry().all();
        FlightTelemetry[] active = new FlightTelemetry[all.length];
        int a = 0;
        for (Flight f : all) {
            boolean open = f.getStatus() != FlightStatus.COMPLETED && f.getStatus() != FlightStatus.CANCELLED;
            if (open && f.getPriority() == Priority.EMERGENCY) {
                active[a++] = tracker.track(f, clock, plan);
            }
        }
        Flight[] warned = sim.getScheduler().fuelWarnings();
        FlightTelemetry[] warnings = new FlightTelemetry[warned.length];
        for (int i = 0; i < warned.length; i++) {
            warnings[i] = tracker.track(warned[i], clock, plan);
        }
        EmergencyRecord[] records = sim.getScheduler().emergencyHistory();
        EmergencyView.EmergencyEntry[] history = new EmergencyView.EmergencyEntry[records.length];
        for (int i = 0; i < records.length; i++) {
            EmergencyRecord r = records[i];
            history[i] = new EmergencyView.EmergencyEntry(r.getMinute(), r.getFlightId(), r.getCategory().name(),
                    r.isAutoDeclared(), r.getPreviousPriority().name(), r.getFuelPercent(), r.isReverted());
        }
        String[] categories = new String[EmergencyCategory.values().length];
        for (int i = 0; i < categories.length; i++) {
            categories[i] = EmergencyCategory.values()[i].name();
        }
        return new EmergencyView(Arrays.copyOf(active, a), warnings, history, categoryCounts(sim), categories, heapOrder(sim));
    }

    private EmergencyView.CategoryCount[] categoryCounts(Simulator sim) {
        EmergencyCategory[] cats = EmergencyCategory.values();
        EmergencyView.CategoryCount[] counts = new EmergencyView.CategoryCount[cats.length];
        for (int i = 0; i < cats.length; i++) {
            counts[i] = new EmergencyView.CategoryCount(cats[i].name(), cats[i].getLabel(),
                    sim.getScheduler().emergencyCount(cats[i]));
        }
        return counts;
    }

    // ---------- feature 4: analytics ----------

    AnalyticsView analytics(Simulator sim, SchedulePlan plan) {
        TowerStats s = TowerStats.of(sim);
        AnalyticsRecorder rec = sim.getAnalytics();

        AnalyticsView.Utilisation[] runways = new AnalyticsView.Utilisation[sim.getRunways().length];
        for (int i = 0; i < runways.length; i++) {
            runways[i] = new AnalyticsView.Utilisation("RWY-" + sim.getRunways()[i].getNumber(),
                    round1(rec.runwayUtilisation(i) * 100));
        }
        AnalyticsView.Utilisation[] gates = new AnalyticsView.Utilisation[sim.getGates().length];
        for (int i = 0; i < gates.length; i++) {
            gates[i] = new AnalyticsView.Utilisation("Gate " + sim.getGates()[i].getName(),
                    round1(rec.gateUtilisation(i) * 100));
        }

        int waiting = 0;
        int onRunway = 0;
        for (Flight f : sim.getRegistry().all()) {
            if (f.getStatus() == FlightStatus.WAITING || f.getStatus() == FlightStatus.SCHEDULED) waiting++;
            if (f.getStatus() == FlightStatus.CLEARED) onRunway++;
        }
        AnalyticsView.StatusCount[] statuses = {
                new AnalyticsView.StatusCount("Completed", s.getCompleted()),
                new AnalyticsView.StatusCount("On runway", onRunway),
                new AnalyticsView.StatusCount("Waiting", waiting),
                new AnalyticsView.StatusCount("Cancelled", s.getCancelled())};

        AnalyticsView.Kpis kpis = new AnalyticsView.Kpis(s.getTotalFlights(), s.getCompleted(), s.getCancelled(),
                s.getWaiting(), s.getEmergencies(), round1(s.getAverageDelay()),
                round1(plan.averagePredictedDelay()), round1(rec.overallRunwayUtilisation() * 100),
                round1(rec.overallGateUtilisation() * 100), sim.getClockMinutes());
        return new AnalyticsView(kpis, rec.samples(), runways, gates, statuses, categoryCounts(sim));
    }

    // ---------- feature 5: timeline ----------

    TimelineView timeline(Simulator sim, SchedulePlan plan) {
        int clock = sim.getClockMinutes();
        Runway[] runways = sim.getRunways();
        PlannedSlot[] slots = plan.getSlots();
        TimelineView.Row[] rows = new TimelineView.Row[runways.length];
        for (int r = 0; r < runways.length; r++) {
            PlannedSlot[] mine = new PlannedSlot[slots.length];
            int n = 0;
            for (PlannedSlot s : slots) {
                if (s.runwayNumber() == runways[r].getNumber()) {
                    mine[n++] = s;
                }
            }
            rows[r] = new TimelineView.Row(runways[r].getNumber(), runways[r].getMode().name(),
                    runways[r].getStatus().name(), runways[r].getUnavailableMinutes(), Arrays.copyOf(mine, n));
        }
        PlannedSlot[] none = new PlannedSlot[slots.length];
        int u = 0;
        for (PlannedSlot s : slots) {
            if (s.runwayNumber() == 0) {
                none[u++] = s;
            }
        }
        int end = clock + TIMELINE_AFTER;
        for (PlannedSlot s : slots) {
            if (s.runwayNumber() != 0) {
                end = Math.max(end, s.endMinute());
            }
        }
        return new TimelineView(clock, Math.max(0, clock - TIMELINE_BEFORE), Math.min(end, clock + 90),
                rows, Arrays.copyOf(none, u), plan.getConflicts(), round1(plan.averagePredictedDelay()));
    }

    // ---------- restored screens: flights, search, sort, hash table ----------

    /** Waiting flights in the order the max-heap hands them out, next first (sorted with our shell sort). */
    FlightView[] heapOrder(Simulator sim) {
        Flight[] waiting = sim.getScheduler().waitingHeapSnapshot();
        int n = 0;
        for (Flight f : waiting) {
            if (f.getStatus() == FlightStatus.WAITING) {
                waiting[n++] = f;
            }
        }
        Flight[] queue = Arrays.copyOf(waiting, n);
        SortingAlgorithms.sort(queue, Scheduler.HEAP_COMPARATOR.reversed(), SortAlgorithm.SHELL);
        return views(queue, MAX_QUEUE_ROWS * 2);
    }

    /** All flights sorted by one of our four algorithms; also reports how long the sort took. */
    SortedFlightsView sorted(Simulator sim, SchedulePlan plan, SortField field, SortAlgorithm algorithm) {
        long start = System.nanoTime();
        Flight[] sorted = sim.getRegistry().allSortedBy(field, algorithm, sim.getClockMinutes());
        long micros = (System.nanoTime() - start) / 1000;
        int count = Math.min(sorted.length, MAX_SORTED_ROWS);
        FlightTelemetry[] out = new FlightTelemetry[count];
        for (int i = 0; i < count; i++) {
            out[i] = tracker.track(sorted[i], sim.getClockMinutes(), plan);
        }
        return new SortedFlightsView(field.name(), algorithm.name(), algorithm.toString(), complexity(algorithm),
                sorted.length, micros, out);
    }

    private static String complexity(SortAlgorithm a) {
        switch (a) {
            case BUBBLE: return "O(n^2) comparisons, O(1) extra space";
            case INSERTION: return "O(n^2) worst case, O(n) when nearly sorted";
            case SELECTION: return "O(n^2) comparisons, at most n swaps";
            default: return "about O(n^1.5) with the gap sequence used here";
        }
    }

    /** Search by ID (hash table), time (binary search) or airline (linear search). */
    SearchResultView search(Simulator sim, String mode, String query) {
        String m = mode == null ? "" : mode.trim().toUpperCase();
        String q = query == null ? "" : query.trim();
        if (q.isEmpty()) {
            throw new IllegalArgumentException("Type something to search for.");
        }
        int total = sim.getRegistry().size();
        switch (m) {
            case "ID": {
                Flight f = sim.getRegistry().find(q);
                String how = "Hash table: " + sim.getRegistry().describeLookup(q);
                return new SearchResultView(m, q, f != null, how, SimulationMapper.toView(f));
            }
            case "TIME": {
                int time;
                try {
                    time = Integer.parseInt(q);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Time must be a whole number of minutes.");
                }
                Flight f = sim.getRegistry().searchByTime(time);
                String how = "Binary search on " + total + " flights sorted by time: "
                        + (f != null ? "found a flight scheduled at " + fmt(time) : "no flight is scheduled at " + fmt(time));
                return new SearchResultView(m, q, f != null, how, SimulationMapper.toView(f));
            }
            case "AIRLINE": {
                Flight f = sim.getRegistry().findFirstByAirline(q);
                String how = "Linear search over " + total + " flights: "
                        + (f != null ? "first match is " + f.getFlightId() : "no flight of \"" + q + "\"");
                return new SearchResultView(m, q, f != null, how, SimulationMapper.toView(f));
            }
            default:
                throw new IllegalArgumentException("Search mode must be ID, TIME or AIRLINE.");
        }
    }

    HashTableView hashTable(Simulator sim) {
        int cap = sim.getRegistry().capacity();
        int size = sim.getRegistry().size();
        return new HashTableView(cap, size, cap == 0 ? 0 : Math.round((double) size / cap * 1000) / 1000.0,
                sim.getRegistry().dumpHashTable());
    }

    private static String fmt(int minutes) {
        return "T+" + minutes + "m";
    }

    // ---------- restored screens: queues, history, schedule tree, log ----------

    QueuesView queues(Simulator sim, FlightQueues q) {
        QueuesView.QueueSection landing = section("Landing holding pattern", "Circular queue (capacity "
                + FlightQueues.HOLDING_CAPACITY + ")", q.getLanding().size(), i -> q.getLanding().get(i));
        QueuesView.QueueSection takeoff = section("Takeoff queue", "Array queue", q.getTakeoff().size(),
                i -> q.getTakeoff().get(i));
        QueuesView.QueueSection priority = section("Next by priority", "Linked priority queue", q.getPriorityList().size(),
                i -> q.getPriorityList().get(i));
        QueuesView.QueueSection boarding = section("Gate boarding", "Linked deque (VIP and emergency at the front)",
                q.getBoarding().size(), i -> q.getBoarding().get(i));
        var h = q.getHistory();
        QueuesView.HistoryView history = new QueuesView.HistoryView(h.position(), h.size(),
                SimulationMapper.toView(h.current()), h.hasPrevious(), h.hasNext());
        return new QueuesView(landing, FlightQueues.HOLDING_CAPACITY, q.getLandingOverflow(), takeoff, priority, boarding,
                q.getNextRunway(), history);
    }

    private static QueuesView.QueueSection section(String title, String structure, int total,
                                                   java.util.function.IntFunction<Flight> at) {
        int shown = Math.min(total, MAX_QUEUE_ROWS);
        FlightView[] items = new FlightView[shown];
        for (int i = 0; i < shown; i++) {
            items[i] = SimulationMapper.toView(at.apply(i));
        }
        return new QueuesView.QueueSection(title, structure, total, items);
    }

    /** The schedule tree walked in INORDER (sorted by time), PREORDER or POSTORDER. */
    BstView bst(Simulator sim, String order) {
        String o = order == null ? "INORDER" : order.trim().toUpperCase();
        Scheduler s = sim.getScheduler();
        Flight[] walk;
        String label;
        switch (o) {
            case "INORDER": walk = s.scheduleInTimeOrder(); label = "In-order (sorted by time)"; break;
            case "PREORDER": walk = s.schedulePreorder(); label = "Pre-order (root first)"; break;
            case "POSTORDER": walk = s.schedulePostorder(); label = "Post-order (root last)"; break;
            default: throw new IllegalArgumentException("Order must be INORDER, PREORDER or POSTORDER.");
        }
        return new BstView(o, label, s.getScheduledCount(), SimulationMapper.toView(s.getEarliestFlight()),
                SimulationMapper.toView(s.getLatestFlight()), views(walk, MAX_SORTED_ROWS));
    }

    LogView log(Simulator sim, String filter) {
        String f = filter == null ? "" : filter.trim().toLowerCase();
        String[] all = sim.getLogger().recent(sim.getLogger().size());
        String[] match = new String[Math.min(all.length, MAX_LOG_ROWS)];
        int n = 0;
        for (String line : all) {
            if (n < match.length && (f.isEmpty() || line.toLowerCase().contains(f))) {
                match[n++] = line;
            }
        }
        return new LogView(filter == null ? "" : filter.trim(), all.length, n, Arrays.copyOf(match, n));
    }

    private static FlightView[] views(Flight[] flights, int max) {
        int n = Math.min(flights.length, max);
        FlightView[] out = new FlightView[n];
        for (int i = 0; i < n; i++) {
            out[i] = SimulationMapper.toView(flights[i]);
        }
        return out;
    }

    // ---------- restored screens: route map ----------

    GraphView graph() {
        int n = graph.getAirportCount();
        GraphView.Node[] nodes = new GraphView.Node[n];
        GraphView.Edge[] edges = new GraphView.Edge[n * n];
        int e = 0;
        for (int i = 0; i < n; i++) {
            Airport a = graph.getAirport(i);
            nodes[i] = new GraphView.Node(a.getCode(), a.getCity(), a.getX(), a.getY());
            for (int j = i + 1; j < n; j++) {
                int km = graph.getDistance(i, j);
                if (km > 0) {
                    edges[e++] = new GraphView.Edge(i, j, km);
                }
            }
        }
        return new GraphView(FlightGenerator.HOME_AIRPORT, nodes, Arrays.copyOf(edges, e));
    }

    /** Runs BFS, DFS, DIJKSTRA (needs from and to) or MST (Prim) and returns every step for the animation. */
    RouteRunView route(String algorithm, String from, String to) {
        String a = algorithm == null ? "" : algorithm.trim().toUpperCase();
        AlgorithmResult r;
        switch (a) {
            case "BFS": r = routes.getReachableCitiesBFS(requireCode(from, "start")); break;
            case "DFS": r = routes.getReachableCitiesDFS(requireCode(from, "start")); break;
            case "MST": r = routes.getCheapestNetwork(requireCode(from, "start")); break;
            case "DIJKSTRA": r = routes.getShortestRoute(requireCode(from, "start"), requireCode(to, "destination")); break;
            default: throw new IllegalArgumentException("Algorithm must be BFS, DFS, DIJKSTRA or MST.");
        }
        if (r == null) {
            throw new IllegalArgumentException("Unknown airport code in " + from + (to == null ? "" : " / " + to));
        }
        String[] path = new String[r.getPathCount()];
        for (int i = 0; i < path.length; i++) {
            path[i] = graph.getAirport(r.getPathNode(i)).getCode();
        }
        RouteRunView.Step[] steps = new RouteRunView.Step[r.getStepCount()];
        for (int i = 0; i < steps.length; i++) {
            AlgorithmStep s = r.getStep(i);
            steps[i] = new RouteRunView.Step(s.getMessage(), s.getCurrentNode(), s.getFromNode(), s.getToNode(),
                    s.getVisitedSnapshot(), edgePairs(s.getHighlightedEdgesSnapshot()));
        }
        boolean found = !a.equals("DIJKSTRA") || r.getTotalCost() >= 0;
        String message = steps.length == 0 ? "" : steps[steps.length - 1].message();
        return new RouteRunView(a, from.trim().toUpperCase(), to == null ? null : to.trim().toUpperCase(), found,
                r.getTotalCost(), message, path, r.isSpanningTree(), r.getComponentCount(), steps);
    }

    private static String requireCode(String code, String role) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("The " + role + " airport code is required.");
        }
        return code;
    }

    private static int[][] edgePairs(boolean[][] m) {
        int[][] pairs = new int[m.length * m.length][];
        int n = 0;
        for (int i = 0; i < m.length; i++) {
            for (int j = i + 1; j < m.length; j++) {
                if (m[i][j]) {
                    pairs[n++] = new int[]{i, j};
                }
            }
        }
        return Arrays.copyOf(pairs, n);
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
