package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.ds.list.LinkedPriorityQueue;
import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.Priority;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Queue views, statistics and the radar feed checked against a running simulator. */
class SimulationIntegrationTest {

    @Test
    void queueViewsStatsAndRadarFeedStayConsistentForTwoHours() {
        Simulator sim = new Simulator(2, 4);
        FlightQueues queues = new FlightQueues();
        SimulatorFlightFeed feed = new SimulatorFlightFeed(sim);

        for (int t = 0; t < 120; t++) {
            sim.tick();
            queues.refresh(sim);
            feed.tick(0.016);

            Flight[] waiting = sim.getScheduler().waitingHeapSnapshot();
            int active = 0;
            for (Flight f : waiting) {
                if (f.getStatus() != FlightStatus.CANCELLED && f.getStatus() != FlightStatus.COMPLETED) active++;
            }
            int shown = queues.getLanding().size() + queues.getLandingOverflow() + queues.getTakeoff().size();
            assertEquals(active, shown, "queue views lost or invented a flight at T+" + t);
            assertEquals(active, queues.getPriorityList().size());
            assertTrue(queues.getLanding().size() <= FlightQueues.HOLDING_CAPACITY);
            for (int i = 0; i < queues.getLanding().size(); i++) {
                assertEquals(FlightType.ARRIVAL, queues.getLanding().get(i).getType());
            }
            for (int i = 0; i < queues.getTakeoff().size(); i++) {
                assertEquals(FlightType.DEPARTURE, queues.getTakeoff().get(i).getType());
            }
            if (queues.getPriorityList().size() > 0) {
                assertSame(sim.getScheduler().peekNextFlight(), queues.getPriorityList().peek(),
                        "linked priority list and heap disagree at T+" + t);
            }

            RadarFlight[] blips = feed.getActiveFlights();
            assertEquals(blips.length, feed.getActiveFlightCount());
            assertTrue(blips.length <= 12);
            for (RadarFlight b : blips) {
                assertTrue(b.getProgress() >= 0 && b.getProgress() <= 1);
                assertEquals(3, b.getOriginCode().length());
                assertEquals(3, b.getDestinationCode().length());
            }
        }

        assertTrue(queues.getHistory().size() > 0);
        assertNotNull(queues.getHistory().current());
        assertTrue(queues.getNextRunway() == 1 || queues.getNextRunway() == 2);
        assertTrue(sim.getLogger().size() > 0);

        TowerStats stats = TowerStats.of(sim);
        assertTrue(stats.getTotalFlights() >= stats.getCompleted() + stats.getCancelled());
        assertTrue(stats.runwayUtilisation() >= 0 && stats.runwayUtilisation() <= 1);
        assertTrue(stats.gateOccupancy() >= 0 && stats.gateOccupancy() <= 1);
        assertEquals(sim.getClockMinutes(), stats.getClockMinutes());
        assertEquals(2, stats.getRunways());
        assertEquals(4, stats.getGates());
    }

    @Test
    void emergencyComesFirstInBothTheHeapAndTheLinkedPriorityList() {
        Scheduler s = new Scheduler();
        Flight emergency = new Flight("EM-1", "Test", "Delhi", "Mumbai", FlightType.ARRIVAL, Priority.EMERGENCY, 5, 10);
        Flight normal = new Flight("NO-1", "Test", "Delhi", "Mumbai", FlightType.ARRIVAL, Priority.NORMAL, 90, 5);
        LinkedPriorityQueue<Flight> list = new LinkedPriorityQueue<>(Scheduler.HEAP_COMPARATOR);
        list.insert(normal);
        list.insert(emergency);
        s.submit(normal);
        s.submit(emergency);
        assertSame(emergency, list.peek());
        assertSame(emergency, s.nextForRunway());
    }

    @Test
    void statsCountCancelledAndEmergencyFlights() {
        Simulator sim = new Simulator(2, 4);
        Flight f = new Flight("ST-1", "T", "Delhi", "Mumbai", FlightType.ARRIVAL, Priority.NORMAL, 80, 40);
        sim.getScheduler().submit(f);
        sim.triggerEmergency("ST-1");
        sim.getRegistry().cancel("ST-1");   // cancelling after the emergency: the emergency count stays
        TowerStats stats = TowerStats.of(sim);
        assertEquals(1, stats.getCancelled());
        assertTrue(stats.getEmergencies() >= 1);
        assertEquals(1, stats.getUndoSteps());
    }

    @Test
    void routeServiceCheapestNetworkReportsUnknownStartInsteadOfGuessing() {
        RouteService routes = new RouteService();
        assertNull(routes.getCheapestNetwork("XXX"));
        assertNotNull(routes.getCheapestNetwork("DEL"));
        assertTrue(routes.getCheapestNetwork("DEL").isSpanningTree());
        assertEquals(3740, routes.getCheapestNetwork("del").getTotalCost());
        assertNull(routes.getShortestRoute("DEL", "XXX"));
        assertEquals(1780, routes.getShortestRoute("DEL", "MAA").getTotalCost());
        assertNull(routes.getReachableCitiesBFS("XXX"));
        assertEquals(6, routes.getReachableCitiesDFS("DEL").getPathCount());
    }
}
