package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.Priority;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.airporttower.airporttower.TestFlights.departure;
import static com.airporttower.airporttower.TestFlights.flight;
import static com.airporttower.airporttower.TestFlights.ids;
import static org.junit.jupiter.api.Assertions.*;

class SchedulerTest {

    private FlightRegistry registry;
    private Scheduler scheduler;

    @BeforeEach
    void setUp() {
        registry = new FlightRegistry();
        scheduler = new Scheduler(registry, new EventLogger(), new UndoManager());
    }

    @Test
    void highestPriorityGoesFirst() {
        scheduler.submit(flight("N-1", Priority.NORMAL, 65, 8));
        scheduler.submit(flight("C-1", Priority.CARGO, 40, 12));
        scheduler.submit(departure("V-1", Priority.VIP, 75, 15));
        assertEquals("V-1", scheduler.nextForRunway().getFlightId());
        assertEquals("N-1", scheduler.nextForRunway().getFlightId());
        assertEquals("C-1", scheduler.nextForRunway().getFlightId());
        assertNull(scheduler.nextForRunway());
    }

    @Test
    void emergencyDeclarationJumpsTheQueue() {
        scheduler.submit(flight("N-1", Priority.NORMAL, 65, 8));
        scheduler.submit(flight("C-1", Priority.CARGO, 40, 12));
        scheduler.submit(departure("V-1", Priority.VIP, 75, 15));
        scheduler.declareEmergency("C-1");
        Flight first = scheduler.nextForRunway();
        assertEquals("C-1", first.getFlightId());
        assertEquals(Priority.EMERGENCY, first.getPriority());
        assertEquals(FlightStatus.CLEARED, first.getStatus());
    }

    @Test
    void emergencyOnAFlightWithAlreadyLowFuelKeepsItsFuel() {
        Flight f = flight("L-1", Priority.NORMAL, 9, 5);
        scheduler.submit(f);
        scheduler.declareEmergency("L-1");
        assertEquals(9, f.getFuelPercent());
    }

    @Test
    void emergencyIsLoggedAndCaseInsensitive() {
        EventLogger log = new EventLogger();
        Scheduler s = new Scheduler(new FlightRegistry(), log, new UndoManager());
        s.submit(flight("AB-1", Priority.NORMAL, 80, 5));
        s.declareEmergency("  ab-1 ");
        assertTrue(log.recent(1)[0].startsWith("EMERGENCY DECLARED: AB-1"));
    }

    @Test
    void cancelledFlightsAreSkipped() {
        scheduler.submit(flight("A-1", Priority.VIP, 50, 5));
        scheduler.submit(flight("B-1", Priority.NORMAL, 50, 6));
        assertTrue(registry.cancel("A-1"));
        Flight next = scheduler.nextForRunway();
        assertEquals("B-1", next.getFlightId());
        assertEquals(0, scheduler.getScheduledCount(), "cancelled flight must also leave the BST schedule");
        assertNull(scheduler.nextForRunway());
    }

    @Test
    void flightsThatAreAlreadyFinishedCannotBeSubmitted() {
        Flight done = flight("D-1", Priority.EMERGENCY, 5, 5);
        done.setStatus(FlightStatus.COMPLETED);
        Flight cancelled = flight("X-1", Priority.EMERGENCY, 5, 5);
        cancelled.setStatus(FlightStatus.CANCELLED);
        scheduler.submit(done);
        scheduler.submit(cancelled);
        assertEquals(0, scheduler.getWaitingCount());
        assertEquals(0, scheduler.getScheduledCount());
        assertNull(scheduler.nextForRunway());
    }

    @Test
    void emergencyOnACompletedOrCancelledFlightIsRefused() {
        Flight f = flight("D-1", Priority.NORMAL, 50, 5);
        scheduler.submit(f);
        f.setStatus(FlightStatus.COMPLETED);
        assertThrows(IllegalStateException.class, () -> scheduler.declareEmergency("D-1"));

        Flight g = flight("X-1", Priority.NORMAL, 50, 5);
        scheduler.submit(g);
        registry.cancel("X-1");
        assertThrows(IllegalStateException.class, () -> scheduler.declareEmergency("X-1"));
        assertEquals(Priority.NORMAL, g.getPriority(), "a refused emergency must not change the flight");
    }

    @Test
    void emergencyOnUnknownOrBlankIdIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> scheduler.declareEmergency("NOPE-1"));
        assertThrows(IllegalArgumentException.class, () -> scheduler.declareEmergency(""));
        assertThrows(IllegalArgumentException.class, () -> scheduler.declareEmergency(null));
    }

    @Test
    void submittingTheSameFlightTwiceDoesNotDuplicateIt() {
        Flight f = flight("A-1", Priority.NORMAL, 50, 5);
        scheduler.submit(f);
        scheduler.submit(f);
        assertEquals(1, scheduler.getWaitingCount());
        assertEquals(1, scheduler.getScheduledCount());
    }

    @Test
    void nullFlightIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> scheduler.submit(null));
    }

    @Test
    void scheduleIsAvailableInTimeOrderAndBstTraversals() {
        scheduler.submit(flight("A-1", Priority.NORMAL, 50, 30));
        scheduler.submit(flight("B-1", Priority.NORMAL, 50, 10));
        scheduler.submit(flight("C-1", Priority.NORMAL, 50, 20));
        assertEquals("B-1,C-1,A-1", ids(scheduler.scheduleInTimeOrder()));
        assertEquals(3, scheduler.schedulePreorder().length);
        assertEquals(3, scheduler.schedulePostorder().length);
        assertEquals("B-1", scheduler.getEarliestFlight().getFlightId());
        assertEquals("A-1", scheduler.getLatestFlight().getFlightId());
    }

    @Test
    void dispatchedFlightsLeaveTheSchedule() {
        scheduler.submit(flight("A-1", Priority.NORMAL, 50, 30));
        scheduler.submit(flight("B-1", Priority.VIP, 50, 10));
        assertEquals(2, scheduler.getWaitingCount());
        scheduler.nextForRunway();
        assertEquals(1, scheduler.getWaitingCount());
        assertEquals(1, scheduler.getScheduledCount());
    }

    @Test
    void findFlightLooksInTheRegistryFirst() {
        scheduler.submit(flight("A-1", Priority.NORMAL, 50, 30));
        assertNotNull(scheduler.findFlight(" a-1 "));
        assertNull(scheduler.findFlight("ZZ-9"));
        assertNull(scheduler.findFlight(null));
    }

    @Test
    void constructorsRequireTheirCollaborators() {
        assertThrows(NullPointerException.class, () -> new Scheduler(null, new EventLogger(), new UndoManager()));
        assertThrows(NullPointerException.class, () -> new Scheduler(new FlightRegistry(), null, new UndoManager()));
        assertThrows(NullPointerException.class, () -> new Scheduler(new FlightRegistry(), new EventLogger(), null));
    }

    @Test
    void waitingSnapshotIsACopy() {
        scheduler.submit(flight("A-1", Priority.NORMAL, 50, 30));
        Flight[] snap = scheduler.waitingHeapSnapshot();
        snap[0] = null;
        assertNotNull(scheduler.waitingHeapSnapshot()[0]);
    }
}
