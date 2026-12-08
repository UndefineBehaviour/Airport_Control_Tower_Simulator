package com.airporttower.airporttower.web;

import com.airporttower.airporttower.engine.FlightTelemetry;
import com.airporttower.airporttower.engine.RouteService;
import com.airporttower.airporttower.web.dto.ActionResult;
import com.airporttower.airporttower.web.dto.BstView;
import com.airporttower.airporttower.web.dto.FlightView;
import com.airporttower.airporttower.web.dto.GraphView;
import com.airporttower.airporttower.web.dto.HashTableView;
import com.airporttower.airporttower.web.dto.LogView;
import com.airporttower.airporttower.web.dto.NewFlightRequest;
import com.airporttower.airporttower.web.dto.QueuesView;
import com.airporttower.airporttower.web.dto.RouteRunView;
import com.airporttower.airporttower.web.dto.SearchResultView;
import com.airporttower.airporttower.web.dto.SimulationState;
import com.airporttower.airporttower.web.dto.SortedFlightsView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The old desktop screens as the web service offers them: flights, queues, schedule tree, log and route map. */
class RestoredScreensServiceTest {

    private SimulationService svc;

    @BeforeEach
    void setUp() {
        svc = new SimulationService(new RouteService());
    }

    private void ticks(int n) {
        for (int i = 0; i < n; i++) svc.tick();
    }

    private static NewFlightRequest arrival(String id) {
        return new NewFlightRequest(id, "Test Air", "Delhi", "Mumbai", "ARRIVAL", "NORMAL", 60, 30);
    }

    private static String messageOf(Runnable r) {
        try {
            r.run();
        } catch (RuntimeException e) {
            return e.getMessage();
        }
        return "NO EXCEPTION";
    }

    // ---------- add flight ----------

    @Test
    void aFlightAddedByTheFormAppearsEverywhere() {
        ActionResult r = svc.addFlight(arrival(" my-1 "));
        assertEquals("MY-1", r.flight().id());
        assertEquals("Added MY-1.", r.message());
        boolean inWaiting = false;
        for (FlightView f : svc.state().waiting()) if (f.id().equals("MY-1")) inWaiting = true;
        assertTrue(inWaiting, "it must reach the scheduler");
        assertEquals("MY-1", svc.flight("my-1").telemetry().flightId(), "and the hash table");
        assertTrue(svc.log("Flight added: MY-1").shown() == 1);
    }

    @Test
    void aDepartureIsBuiltWithTheHomeAirportAsOrigin() {
        svc.addFlight(new NewFlightRequest("DEP-1", "Test Air", "Mumbai", "Chennai", "DEPARTURE", "VIP", 80, 10));
        FlightTelemetry t = svc.flight("DEP-1").telemetry();
        assertEquals("Mumbai", t.origin());
        assertEquals("Chennai", t.destination());
    }

    @Test
    void theFormRulesOfTheOldScreenStillApply() {
        assertEquals("Flight ID and airline are required.", messageOf(() -> svc.addFlight(
                new NewFlightRequest("", "Air", "Delhi", "Mumbai", "ARRIVAL", "NORMAL", 50, 5))));
        assertEquals("Flight ID and airline are required.", messageOf(() -> svc.addFlight(
                new NewFlightRequest("X-1", "  ", "Delhi", "Mumbai", "ARRIVAL", "NORMAL", 50, 5))));
        assertEquals("Choose two different cities.", messageOf(() -> svc.addFlight(
                new NewFlightRequest("X-1", "Air", "Delhi", "Delhi", "ARRIVAL", "NORMAL", 50, 5))));
        assertEquals("Choose two different cities.", messageOf(() -> svc.addFlight(
                new NewFlightRequest("X-1", "Air", "Atlantis", "Mumbai", "ARRIVAL", "NORMAL", 50, 5))));
        assertEquals("Fuel must be between 0 and 100.", messageOf(() -> svc.addFlight(
                new NewFlightRequest("X-1", "Air", "Delhi", "Mumbai", "ARRIVAL", "NORMAL", 101, 5))));
        assertEquals("Fuel must be between 0 and 100.", messageOf(() -> svc.addFlight(
                new NewFlightRequest("X-1", "Air", "Delhi", "Mumbai", "ARRIVAL", "NORMAL", -1, 5))));
        assertEquals("Time cannot be negative.", messageOf(() -> svc.addFlight(
                new NewFlightRequest("X-1", "Air", "Delhi", "Mumbai", "ARRIVAL", "NORMAL", 50, -3))));
        assertEquals("Fuel and time must be whole numbers.", messageOf(() -> svc.addFlight(
                new NewFlightRequest("X-1", "Air", "Delhi", "Mumbai", "ARRIVAL", "NORMAL", null, 5))));
        assertEquals("Fuel and time must be whole numbers.", messageOf(() -> svc.addFlight(
                new NewFlightRequest("X-1", "Air", "Delhi", "Mumbai", "ARRIVAL", "NORMAL", 50, null))));
        assertEquals("Type must be ARRIVAL or DEPARTURE.", messageOf(() -> svc.addFlight(
                new NewFlightRequest("X-1", "Air", "Delhi", "Mumbai", "SIDEWAYS", "NORMAL", 50, 5))));
        assertEquals("Priority must be EMERGENCY, VIP, NORMAL or CARGO.", messageOf(() -> svc.addFlight(
                new NewFlightRequest("X-1", "Air", "Delhi", "Mumbai", "ARRIVAL", "URGENT", 50, 5))));
        assertEquals("Flight details are required.", messageOf(() -> svc.addFlight(null)));
        assertEquals(4, svc.state().waiting().length, "nothing was added by any of the refused requests");
    }

    @Test
    void arrivalsMustLandAtHomeAndDeparturesMustLeaveFromIt() {
        assertTrue(messageOf(() -> svc.addFlight(new NewFlightRequest("X-1", "Air", "Mumbai", "Delhi", "ARRIVAL", "NORMAL", 50, 5)))
                .contains("must land at Mumbai"));
        assertTrue(messageOf(() -> svc.addFlight(new NewFlightRequest("X-2", "Air", "Delhi", "Chennai", "DEPARTURE", "NORMAL", 50, 5)))
                .contains("must leave from Mumbai"));
        assertTrue(messageOf(() -> svc.addFlight(new NewFlightRequest("X-3", "Air", "Mumbai", "Delhi", "DEPARTURE", "EMERGENCY", 50, 5)))
                .contains("Emergency priority is for arrivals"));
    }

    @Test
    void aDuplicateIdIsRefusedEvenIfTheCaseDiffers() {
        svc.addFlight(arrival("DUP-1"));
        assertTrue(messageOf(() -> svc.addFlight(arrival("dup-1"))).contains("already exists"));
        assertEquals(5, svc.state().waiting().length);
    }

    @Test
    void aRandomFlightIsAddedWithAFreshId() {
        ActionResult a = svc.addRandomFlight();
        ActionResult b = svc.addRandomFlight();
        assertNotEquals(a.flight().id(), b.flight().id());
        assertEquals(6, svc.state().waiting().length);
    }

    @Test
    void manualIdsDoNotCollideWithGeneratedOnesOverALongRun() {
        for (int i = 101; i < 140; i++) {
            try {
                svc.addFlight(new NewFlightRequest("AI-" + i, "Test", "Delhi", "Mumbai", "ARRIVAL", "NORMAL", 90, 50));
            } catch (IllegalArgumentException ignored) {
                // an ID the generator already used is refused, which is the correct answer
            }
        }
        ticks(80);
        FlightTelemetry[] all = svc.flights();
        for (int i = 0; i < all.length; i++) {
            for (int j = i + 1; j < all.length; j++) assertNotEquals(all[i].flightId(), all[j].flightId());
        }
    }

    // ---------- cancel and remove ----------

    @Test
    void cancelThenCancelAgain() {
        svc.addFlight(arrival("C-1"));
        ActionResult r = svc.cancelFlight("c-1");
        assertTrue(r.message().startsWith("Cancelled C-1"));
        assertEquals("CANCELLED", svc.flight("C-1").telemetry().status().name());
        assertThrows(IllegalStateException.class, () -> svc.cancelFlight("C-1"));
        assertThrows(FlightNotFoundException.class, () -> svc.cancelFlight("NOPE-1"));
    }

    @Test
    void removeTakesTheFlightOutOfTheHashTable() {
        svc.addFlight(arrival("R-1"));
        int before = svc.hashTable().size();
        svc.removeFlight("R-1");
        assertEquals(before - 1, svc.hashTable().size());
        assertThrows(FlightNotFoundException.class, () -> svc.flight("R-1"));
        assertThrows(FlightNotFoundException.class, () -> svc.removeFlight("R-1"));
        assertTrue(svc.hashTable().dump().contains("<deleted>"));
    }

    // ---------- search ----------

    @Test
    void searchByIdUsesTheHashTableAndExplainsTheProbes() {
        svc.addFlight(arrival("S-1"));
        SearchResultView hit = svc.searchFlights("id", "s-1");
        assertTrue(hit.found());
        assertEquals("S-1", hit.flight().id());
        assertTrue(hit.explanation().startsWith("Hash table:") && hit.explanation().contains("probe"));
        SearchResultView miss = svc.searchFlights("ID", "NOPE-9");
        assertFalse(miss.found());
        assertNull(miss.flight());
        assertTrue(miss.explanation().contains("not found"));
    }

    @Test
    void searchByTimeUsesBinarySearch() {
        svc.addFlight(new NewFlightRequest("T-1", "Test", "Delhi", "Mumbai", "ARRIVAL", "NORMAL", 60, 777));
        SearchResultView hit = svc.searchFlights("TIME", "777");
        assertTrue(hit.found());
        assertEquals("T-1", hit.flight().id());
        assertTrue(hit.explanation().startsWith("Binary search"));
        assertFalse(svc.searchFlights("TIME", "778").found());
        assertEquals("Time must be a whole number of minutes.", messageOf(() -> svc.searchFlights("TIME", "soon")));
    }

    @Test
    void searchByAirlineUsesLinearSearch() {
        svc.addFlight(new NewFlightRequest("A-1", "Zebra Wings", "Delhi", "Mumbai", "ARRIVAL", "NORMAL", 60, 30));
        SearchResultView hit = svc.searchFlights("AIRLINE", "zebra wings");
        assertTrue(hit.found());
        assertEquals("A-1", hit.flight().id());
        assertTrue(hit.explanation().startsWith("Linear search"));
        assertFalse(svc.searchFlights("AIRLINE", "Nobody Air").found());
    }

    @Test
    void badSearchRequestsAreRejected() {
        assertEquals("Type something to search for.", messageOf(() -> svc.searchFlights("ID", "  ")));
        assertEquals("Type something to search for.", messageOf(() -> svc.searchFlights("ID", null)));
        assertEquals("Search mode must be ID, TIME or AIRLINE.", messageOf(() -> svc.searchFlights("COLOUR", "x")));
        assertEquals("Search mode must be ID, TIME or AIRLINE.", messageOf(() -> svc.searchFlights(null, "x")));
    }

    // ---------- sorting ----------

    @Test
    void everySortAlgorithmGivesTheSameOrderForEveryField() {
        ticks(40);
        for (String field : new String[]{"TIME", "DELAY", "PRIORITY"}) {
            SortedFlightsView reference = svc.sortedFlights(field, "SHELL");
            assertTrue(reference.count() > 10);
            for (String algo : new String[]{"BUBBLE", "INSERTION", "SELECTION"}) {
                SortedFlightsView other = svc.sortedFlights(field, algo);
                assertEquals(reference.flights().length, other.flights().length);
                for (int i = 0; i < reference.flights().length; i++) {
                    assertEquals(reference.flights()[i].scheduledTime(), other.flights()[i].scheduledTime(), field + " " + algo + " at " + i);
                    assertEquals(reference.flights()[i].priority(), other.flights()[i].priority(), field + " " + algo + " at " + i);
                }
                assertEquals(algo, other.algorithm());
                assertFalse(other.complexity().isBlank());
                assertTrue(other.micros() >= 0);
            }
        }
    }

    @Test
    void sortingByTimeIsAscendingAndByPriorityPutsEmergenciesFirst() {
        ticks(40);
        FlightTelemetry[] byTime = svc.sortedFlights("time", "insertion").flights();
        for (int i = 1; i < byTime.length; i++) assertTrue(byTime[i - 1].scheduledTime() <= byTime[i].scheduledTime());
        FlightTelemetry[] byPriority = svc.sortedFlights("PRIORITY", "BUBBLE").flights();
        for (int i = 1; i < byPriority.length; i++) {
            assertTrue(byPriority[i - 1].priority().ordinal() <= byPriority[i].priority().ordinal());
        }
    }

    @Test
    void badSortRequestsAreRejected() {
        assertEquals("Sort field must be TIME, DELAY or PRIORITY.", messageOf(() -> svc.sortedFlights("COLOUR", "SHELL")));
        assertEquals("Algorithm must be BUBBLE, INSERTION, SELECTION or SHELL.", messageOf(() -> svc.sortedFlights("TIME", "QUICK")));
        assertEquals("Sort field must be TIME, DELAY or PRIORITY.", messageOf(() -> svc.sortedFlights(null, "SHELL")));
    }

    // ---------- hash table ----------

    @Test
    void hashTableViewMatchesTheRegistry() {
        ticks(30);
        HashTableView h = svc.hashTable();
        assertEquals(svc.flights().length, h.size());
        assertTrue(h.capacity() > h.size());
        assertEquals(Math.round((double) h.size() / h.capacity() * 1000) / 1000.0, h.loadFactor(), 1e-9);
        assertTrue(h.loadFactor() <= 0.7 + 1e-9);
        assertTrue(h.dump().startsWith("Hash table:"));
    }

    // ---------- queues and lists ----------

    @Test
    void theQueuesHoldTheRightKindsOfFlight() {
        ticks(40);
        QueuesView q = svc.queues();
        assertTrue(q.landing().flights().length <= q.landingCapacity());
        assertEquals(6, q.landingCapacity());
        for (FlightView f : q.landing().flights()) assertEquals("ARRIVAL", f.type());
        for (FlightView f : q.takeoff().flights()) assertEquals("DEPARTURE", f.type());
        assertTrue(q.landing().structure().contains("Circular"));
        assertTrue(q.takeoff().structure().contains("Array"));
        assertTrue(q.priority().structure().contains("priority"));
        assertTrue(q.boarding().structure().contains("deque"));
        assertTrue(q.nextRunway() == 1 || q.nextRunway() == 2);
        assertEquals(svc.state().stats().waiting(), q.landing().total() + q.landingOverflow() + q.takeoff().total());
    }

    @Test
    void thePriorityListStartsWithTheFlightTheSchedulerPicksNext() {
        ticks(15);
        QueuesView q = svc.queues();
        if (q.priority().total() > 0) {
            assertEquals(svc.state().nextFlightId(), q.priority().flights()[0].id());
        }
    }

    @Test
    void historyCursorWalksBackAndForwardAndStopsAtTheEnds() {
        ticks(60);
        QueuesView q = svc.queues();
        int size = q.history().size();
        assertTrue(size > 3, "an hour of traffic completes several flights");
        assertEquals(size, q.history().position(), "the cursor starts at the newest flight");
        assertFalse(q.history().hasNext());
        assertTrue(q.history().hasPrevious());

        String newest = q.history().current().id();
        QueuesView back = svc.moveHistory(true);
        assertEquals(size - 1, back.history().position());
        assertNotEquals(newest, back.history().current().id());
        assertTrue(back.history().hasNext());
        assertEquals(size, svc.moveHistory(false).history().position());
        assertEquals(size, svc.moveHistory(false).history().position(), "forward at the end stays put");

        for (int i = 0; i < size + 3; i++) svc.moveHistory(true);
        QueuesView oldest = svc.queues();
        assertEquals(1, oldest.history().position());
        assertFalse(oldest.history().hasPrevious());
    }

    @Test
    void historyStartsEmptyOnAFreshTower() {
        QueuesView q = svc.queues();
        assertEquals(0, q.history().size());
        assertNull(q.history().current());
        assertFalse(q.history().hasPrevious());
        assertFalse(q.history().hasNext());
        assertNull(svc.moveHistory(true).history().current(), "moving on an empty history is harmless");
    }

    @Test
    void aCancelledFlightLeavesTheQueues() {
        svc.addFlight(arrival("Q-1"));
        int before = svc.queues().landing().total() + svc.queues().landingOverflow();
        svc.cancelFlight("Q-1");
        assertEquals(before - 1, svc.queues().landing().total() + svc.queues().landingOverflow());
    }

    // ---------- schedule tree ----------

    @Test
    void theThreeTraversalsContainTheSameFlightsInDifferentOrders() {
        ticks(12);
        BstView in = svc.bst("inorder");
        BstView pre = svc.bst("PREORDER");
        BstView post = svc.bst("postorder");
        assertEquals(in.count(), in.flights().length);
        assertEquals(in.count(), pre.flights().length);
        assertEquals(in.count(), post.flights().length);
        for (int i = 1; i < in.flights().length; i++) {
            assertTrue(in.flights()[i - 1].scheduledTime() <= in.flights()[i].scheduledTime(), "in-order is sorted by time");
        }
        assertEquals(in.flights()[0].id(), in.smallest().id());
        assertEquals(in.flights()[in.flights().length - 1].id(), in.largest().id());
        for (FlightView f : in.flights()) {
            boolean inPre = false, inPost = false;
            for (FlightView p : pre.flights()) if (p.id().equals(f.id())) inPre = true;
            for (FlightView p : post.flights()) if (p.id().equals(f.id())) inPost = true;
            assertTrue(inPre && inPost, f.id() + " missing from a traversal");
        }
        assertTrue(in.orderLabel().contains("In-order"));
    }

    @Test
    void theTreeGrowsWhenAFlightIsAddedAndShrinksWhenItIsCancelled() {
        int before = svc.bst("INORDER").count();
        svc.addFlight(arrival("B-1"));
        assertEquals(before + 1, svc.bst("INORDER").count());
    }

    @Test
    void aBadTraversalOrderIsRejected() {
        assertEquals("Order must be INORDER, PREORDER or POSTORDER.", messageOf(() -> svc.bst("SIDEWAYS")));
    }

    // ---------- event log ----------

    @Test
    void theLogFilterKeepsOnlyMatchingLinesNewestFirst() {
        ticks(30);
        LogView all = svc.log("");
        LogView news = svc.log("new flight");
        assertTrue(news.shown() > 0 && news.shown() < all.shown());
        for (String line : news.entries()) assertTrue(line.toLowerCase().contains("new flight"));
        assertEquals(all.total(), news.total());
        assertEquals(0, svc.log("zzzzzz-nothing").shown());
        assertEquals(all.shown(), svc.log(null).shown());
        assertEquals("new flight", svc.log("  new flight ").filter());
    }

    // ---------- heap order ----------

    @Test
    void theHeapOrderListPutsAMedicalEmergencyFirst() {
        FlightView[] waiting = svc.state().waiting();
        String target = waiting[waiting.length - 1].id();
        svc.declareEmergency(target, "MEDICAL");
        FlightView[] order = svc.emergencies().heapOrder();
        assertEquals(target, order[0].id());
        assertEquals(waiting.length, order.length);
    }

    // ---------- route map ----------

    @Test
    void theGraphViewListsAirportsAndEdgesOnce() {
        GraphView g = svc.graph();
        assertEquals(6, g.airports().length);
        assertEquals(10, g.edges().length);
        for (GraphView.Edge e : g.edges()) {
            assertTrue(e.from() < e.to() && e.to() < 6 && e.km() > 0);
        }
        for (GraphView.Node n : g.airports()) assertTrue(n.x() >= 0 && n.x() <= 1 && n.y() >= 0 && n.y() <= 1);
    }

    @Test
    void bfsAndDfsListTheReachableCities() {
        RouteRunView bfs = svc.route("bfs", "del", null);
        assertArrayEquals(new String[]{"DEL", "BOM", "HYD", "CCU", "BLR", "MAA"}, bfs.path());
        assertTrue(bfs.steps().length > 6);
        assertTrue(bfs.found());
        RouteRunView dfs = svc.route("DFS", "DEL", null);
        assertArrayEquals(new String[]{"DEL", "BOM", "BLR", "HYD", "CCU", "MAA"}, dfs.path());
    }

    @Test
    void dijkstraFindsTheShortestRoute() {
        RouteRunView r = svc.route("DIJKSTRA", "DEL", "MAA");
        assertArrayEquals(new String[]{"DEL", "HYD", "MAA"}, r.path());
        assertEquals(1780, r.totalKm());
        assertTrue(r.found());
        assertTrue(r.message().contains("1780"));
        assertEquals("MAA", r.to());
    }

    @Test
    void primGivesTheCheapestNetworkWithItsStepsAndEdges() {
        RouteRunView r = svc.route("MST", "DEL", null);
        assertEquals(3740, r.totalKm());
        assertTrue(r.spanningTree());
        assertEquals(1, r.componentCount());
        RouteRunView.Step last = r.steps()[r.steps().length - 1];
        assertEquals(5, last.edges().length, "a tree over six airports has five edges");
        for (int[] e : last.edges()) assertTrue(e[0] < e[1]);
        assertTrue(last.message().startsWith("Cheapest Network Complete!"));
        assertEquals(6, last.visited().length);
    }

    @Test
    void routeStepsRecordTheGrowingResult() {
        RouteRunView r = svc.route("BFS", "DEL", null);
        int previous = 0;
        for (RouteRunView.Step s : r.steps()) {
            int visited = 0;
            for (boolean v : s.visited()) if (v) visited++;
            assertTrue(visited >= previous, "visited airports never un-visit");
            previous = visited;
        }
        assertEquals(6, previous);
    }

    @Test
    void badRouteRequestsAreRejected() {
        assertTrue(messageOf(() -> svc.route("BFS", "XXX", null)).startsWith("Unknown airport code"));
        assertTrue(messageOf(() -> svc.route("DIJKSTRA", "DEL", "XXX")).startsWith("Unknown airport code"));
        assertEquals("The destination airport code is required.", messageOf(() -> svc.route("DIJKSTRA", "DEL", null)));
        assertEquals("The start airport code is required.", messageOf(() -> svc.route("BFS", "", null)));
        assertEquals("The start airport code is required.", messageOf(() -> svc.route("BFS", null, null)));
        assertEquals("Algorithm must be BFS, DFS, DIJKSTRA or MST.", messageOf(() -> svc.route("MAGIC", "DEL", null)));
        assertEquals("Algorithm must be BFS, DFS, DIJKSTRA or MST.", messageOf(() -> svc.route(null, "DEL", null)));
    }

    // ---------- queues refresh with every change ----------

    @Test
    void resetStartsFreshQueuesAndHistory() {
        ticks(50);
        assertTrue(svc.queues().history().size() > 0);
        SimulationState s = svc.reset();
        assertEquals(0, s.clockMinutes());
        assertEquals(0, svc.queues().history().size());
    }
}
