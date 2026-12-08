package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.Priority;
import com.airporttower.airporttower.model.Runway;
import com.airporttower.airporttower.model.RunwayMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.airporttower.airporttower.TestFlights.departure;
import static com.airporttower.airporttower.TestFlights.flight;
import static org.junit.jupiter.api.Assertions.*;

/** nextForRunway(runway, clock): the runway's rules and the flight's scheduled time decide who may go. */
class SchedulerDispatchTest {

    private Scheduler scheduler;
    private Runway runway;

    @BeforeEach
    void setUp() {
        scheduler = new Scheduler();
        runway = new Runway(1);
    }

    @Test
    void aFlightIsNotClearedBeforeItsScheduledTime() {
        scheduler.submit(flight("A-1", Priority.NORMAL, 80, 10));
        assertNull(scheduler.nextForRunway(runway, 9));
        assertEquals(1, scheduler.getWaitingCount(), "the early flight stays in the heap");
        assertEquals("A-1", scheduler.nextForRunway(runway, 10).getFlightId());
    }

    @Test
    void anEmergencyIgnoresItsScheduledTime() {
        scheduler.submit(flight("E-1", Priority.EMERGENCY, 5, 50));
        assertEquals("E-1", scheduler.nextForRunway(runway, 1).getFlightId());
    }

    @Test
    void aClosedRunwayTakesNobody() {
        scheduler.submit(flight("A-1", Priority.EMERGENCY, 5, 1));
        runway.closeForMaintenance();
        assertNull(scheduler.nextForRunway(runway, 5));
        assertEquals(1, scheduler.getWaitingCount());
        runway.reopen();
        assertNotNull(scheduler.nextForRunway(runway, 5));
    }

    @Test
    void anArrivalsOnlyRunwaySkipsDeparturesButKeepsThem() {
        runway.setMode(RunwayMode.ARRIVALS_ONLY);
        scheduler.submit(departure("D-1", Priority.VIP, 80, 1));
        scheduler.submit(flight("A-1", Priority.CARGO, 80, 1));
        Flight next = scheduler.nextForRunway(runway, 5);
        assertEquals("A-1", next.getFlightId(), "the lower-priority arrival is the best flight this runway may take");
        assertNull(scheduler.nextForRunway(runway, 5));
        assertEquals(1, scheduler.getWaitingCount());
        assertEquals("D-1", scheduler.peekNextFlight().getFlightId());
        assertEquals(1, scheduler.getScheduledCount(), "skipped flights stay in the BST schedule");
    }

    @Test
    void aDeparturesOnlyRunwayTakesDeparturesOnly() {
        runway.setMode(RunwayMode.DEPARTURES_ONLY);
        scheduler.submit(flight("A-1", Priority.EMERGENCY, 5, 1));
        scheduler.submit(departure("D-1", Priority.CARGO, 80, 1));
        assertEquals("D-1", scheduler.nextForRunway(runway, 5).getFlightId());
        assertNull(scheduler.nextForRunway(runway, 5), "even an emergency arrival must not use a departures-only runway");
    }

    @Test
    void skippedFlightsKeepTheirPriorityOrderAfterBeingReinserted() {
        runway.setMode(RunwayMode.ARRIVALS_ONLY);
        scheduler.submit(departure("D-1", Priority.VIP, 80, 1));
        scheduler.submit(departure("D-2", Priority.NORMAL, 80, 1));
        scheduler.submit(departure("D-3", Priority.CARGO, 80, 1));
        scheduler.submit(flight("A-1", Priority.CARGO, 80, 1));
        scheduler.nextForRunway(runway, 5);
        assertEquals("D-1", scheduler.nextForRunway(new Runway(2), 5).getFlightId());
        assertEquals("D-2", scheduler.nextForRunway(new Runway(2), 5).getFlightId());
        assertEquals("D-3", scheduler.nextForRunway(new Runway(2), 5).getFlightId());
    }

    @Test
    void cancelledFlightsAreDroppedOnTheWay() {
        FlightRegistry registry = new FlightRegistry();
        Scheduler s = new Scheduler(registry, new EventLogger(), new UndoManager());
        s.submit(flight("A-1", Priority.VIP, 80, 1));
        s.submit(flight("B-1", Priority.NORMAL, 80, 1));
        registry.cancel("A-1");
        assertEquals("B-1", s.nextForRunway(runway, 5).getFlightId());
        assertEquals(0, s.getScheduledCount());
        assertEquals(0, s.getWaitingCount());
    }

    @Test
    void theChosenFlightIsClearedAndLeavesTheSchedule() {
        Flight f = flight("A-1", Priority.NORMAL, 80, 1);
        scheduler.submit(f);
        assertSame(f, scheduler.nextForRunway(runway, 5));
        assertEquals(FlightStatus.CLEARED, f.getStatus());
        assertEquals(0, scheduler.getScheduledCount());
    }

    @Test
    void nullRunwayIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> scheduler.nextForRunway(null, 1));
    }

    @Test
    void emptyHeapGivesNull() {
        assertNull(scheduler.nextForRunway(runway, 100));
    }
}
