package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.Priority;
import org.junit.jupiter.api.Test;

import static com.airporttower.airporttower.TestFlights.flight;
import static org.junit.jupiter.api.Assertions.*;

/** Add, random, cancel and remove: what the Flights screen does to the simulator. */
class FlightManagementTest {

    @Test
    void aFlightAddedByHandReachesTheRegistryTheSchedulerAndTheLog() {
        Simulator sim = EngineTestSupport.emptySim(1, 2, 4);
        Flight f = flight("MY-1", Priority.VIP, 70, 20);
        sim.addFlight(f);
        assertSame(f, sim.getRegistry().find("my-1"));
        assertEquals(1, sim.getScheduler().getWaitingCount());
        assertEquals(1, sim.getScheduler().getScheduledCount(), "also in the BST schedule");
        assertEquals(FlightStatus.WAITING, f.getStatus());
        assertTrue(sim.getRecentLogs(1)[0].contains("Flight added: MY-1"));
    }

    @Test
    void aDuplicateIdIsRefusedAndChangesNothing() {
        Simulator sim = EngineTestSupport.emptySim(1, 2, 4);
        sim.addFlight(flight("MY-1", 20));
        assertThrows(IllegalArgumentException.class, () -> sim.addFlight(flight("my-1", 30)));
        assertEquals(1, sim.getRegistry().size());
        assertEquals(1, sim.getScheduler().getWaitingCount());
    }

    @Test
    void aFlightAddedByHandIsEventuallyDispatched() {
        Simulator sim = EngineTestSupport.emptySim(3, 2, 4);
        Flight f = flight("MY-9", Priority.EMERGENCY, 8, 2);
        sim.addFlight(f);
        for (int t = 0; t < 6; t++) sim.tick();
        assertTrue(f.getStatus() == FlightStatus.CLEARED || f.getStatus() == FlightStatus.COMPLETED);
    }

    @Test
    void randomFlightsGetFreshIdsAndAreAdded() {
        Simulator sim = EngineTestSupport.emptySim(5, 2, 4);
        Flight a = sim.addRandomFlight();
        Flight b = sim.addRandomFlight();
        assertNotEquals(a.getFlightId(), b.getFlightId());
        assertEquals(2, sim.getRegistry().size());
        assertEquals(2, sim.getScheduler().getWaitingCount());
    }

    @Test
    void aGeneratedIdThatAUserAlreadyUsedIsSkippedInsteadOfCreatingTwoFlightsWithOneId() {
        long seed = 77;
        String nextGeneratedId = new FlightGenerator(seed).next(1).getFlightId();   // what tick 1 would create
        Simulator sim = EngineTestSupport.emptySim(seed, 2, 4);
        Flight mine = flight(nextGeneratedId, Priority.CARGO, 90, 40);
        sim.addFlight(mine);

        sim.tick();   // tick 1 generates a flight

        assertSame(mine, sim.getRegistry().find(nextGeneratedId), "the registry still holds my flight");
        // every flight waiting in the scheduler must be the one the registry knows under that ID
        for (Flight w : sim.getScheduler().waitingHeapSnapshot()) {
            assertSame(sim.getRegistry().find(w.getFlightId()), w, "scheduler and registry disagree about " + w.getFlightId());
        }
        assertTrue(sim.getRegistry().size() >= 2, "a generated flight with a different ID was still created");
    }

    @Test
    void cancelWorksOnceThenSaysNo() {
        Simulator sim = EngineTestSupport.emptySim(1, 2, 4);
        sim.addFlight(flight("MY-1", 20));
        assertTrue(sim.cancelFlight("MY-1"));
        assertEquals(FlightStatus.CANCELLED, sim.getRegistry().find("MY-1").getStatus());
        assertTrue(sim.getRecentLogs(1)[0].contains("Flight cancelled: MY-1"));
        assertFalse(sim.cancelFlight("MY-1"));
        assertFalse(sim.cancelFlight("NOPE-1"));
    }

    @Test
    void aCancelledFlightIsNeverDispatched() {
        Simulator sim = EngineTestSupport.emptySim(2, 1, 4);
        Flight f = flight("MY-1", Priority.EMERGENCY, 8, 1);
        sim.addFlight(f);
        sim.cancelFlight("MY-1");
        for (int t = 0; t < 10; t++) {
            sim.tick();
            assertTrue(sim.getRunways()[0].getCurrentFlight() != f);
        }
        assertEquals(FlightStatus.CANCELLED, f.getStatus());
    }

    @Test
    void removeTakesTheFlightOutOfTheRegistryAndTheSchedulerSkipsIt() {
        Simulator sim = EngineTestSupport.emptySim(2, 1, 4);
        Flight f = flight("MY-1", Priority.EMERGENCY, 8, 1);
        sim.addFlight(f);
        assertTrue(sim.removeFlight("MY-1"));
        assertNull(sim.getRegistry().find("MY-1"));
        assertTrue(sim.getRecentLogs(1)[0].contains("Flight removed: MY-1"));
        for (int t = 0; t < 10; t++) {
            sim.tick();
            assertTrue(sim.getRunways()[0].getCurrentFlight() != f, "a removed flight must not get a runway");
        }
        assertFalse(sim.removeFlight("MY-1"));
    }

    @Test
    void anIdCanBeReusedAfterTheFlightWasRemoved() {
        Simulator sim = EngineTestSupport.emptySim(2, 1, 4);
        sim.addFlight(flight("MY-1", 30));
        sim.removeFlight("MY-1");
        sim.addFlight(flight("MY-1", 40));
        assertEquals(40, sim.getRegistry().find("MY-1").getScheduledTime());
    }

    @Test
    void registryCapacityGrowsWithTheHashTable() {
        FlightRegistry r = new FlightRegistry();
        int start = r.capacity();
        for (int i = 0; i < 60; i++) r.add(flight("F-" + i, i));
        assertTrue(r.capacity() > start);
    }
}
