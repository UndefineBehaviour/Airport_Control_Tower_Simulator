package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.Priority;
import com.airporttower.airporttower.model.Runway;
import com.airporttower.airporttower.model.RunwayMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.airporttower.airporttower.TestFlights.departure;
import static com.airporttower.airporttower.TestFlights.flight;
import static org.junit.jupiter.api.Assertions.*;

class ConflictDetectorTest {

    private Runway[] runways;
    private RunwayManager manager;

    @BeforeEach
    void setUp() {
        runways = new Runway[]{new Runway(1), new Runway(2)};
        manager = new RunwayManager(runways, new EventLogger(), new UndoManager(), () -> 0);
    }

    private static Flight[] sorted(Flight... flights) {
        return flights;   // callers pass them in time order, as the BST would
    }

    @Test
    void flightsSpreadOutInTimeHaveNoConflict() {
        Flight[] f = sorted(flight("A-1", 1), flight("A-2", 3), flight("A-3", 5), flight("A-4", 7));
        assertEquals(0, ConflictDetector.detect(f, manager, 2).length);
    }

    @Test
    void emptyScheduleHasNoConflict() {
        assertEquals(0, ConflictDetector.detect(new Flight[0], manager, 2).length);
    }

    @Test
    void moreFlightsDueTogetherThanRunwaysIsAnOverload() {
        Flight[] f = sorted(flight("A-1", 10), flight("A-2", 10), flight("A-3", 11));
        RunwayConflict[] c = ConflictDetector.detect(f, manager, 2);
        assertTrue(c.length >= 1);
        RunwayConflict all = null;
        for (RunwayConflict x : c) if (x.pool().equals("ALL")) all = x;
        assertNotNull(all);
        assertEquals("OVERLOAD", all.kind());
        assertEquals(3, all.demand());
        assertEquals(2, all.capacity());
        assertEquals(10, all.startMinute());
        assertEquals(13, all.endMinute());
        assertArrayEquals(new String[]{"A-1", "A-2", "A-3"}, all.flightIds());
    }

    @Test
    void exactlyAsManyFlightsAsRunwaysIsFine() {
        Flight[] f = sorted(flight("A-1", 10), flight("A-2", 10));
        assertEquals(0, ConflictDetector.detect(f, manager, 2).length);
    }

    @Test
    void flightsJustOutsideTheWindowDoNotCollide() {
        Flight[] f = sorted(flight("A-1", 10), flight("A-2", 10), flight("A-3", 12));
        assertEquals(0, ConflictDetector.detect(f, manager, 2).length);
    }

    @Test
    void aClosedRunwayLowersTheCapacity() {
        manager.closeForMaintenance(2);
        Flight[] f = sorted(flight("A-1", 10), flight("A-2", 10));
        RunwayConflict[] c = ConflictDetector.detect(f, manager, 2);
        assertTrue(c.length >= 1);
        assertEquals(1, c[0].capacity());
    }

    @Test
    void oneLongBurstIsReportedOnceNotOncePerFlight() {
        Flight[] f = sorted(flight("A-1", 10), flight("A-2", 10), flight("A-3", 10), flight("A-4", 10));
        int allReports = 0;
        for (RunwayConflict c : ConflictDetector.detect(f, manager, 2)) if (c.pool().equals("ALL")) allReports++;
        assertEquals(1, allReports);
    }

    @Test
    void noRunwayAcceptingDeparturesIsReportedAsNoRunway() {
        manager.setMode(1, RunwayMode.ARRIVALS_ONLY);
        manager.setMode(2, RunwayMode.ARRIVALS_ONLY);
        Flight[] f = sorted(departure("D-1", Priority.NORMAL, 80, 5), flight("A-1", 20));
        RunwayConflict[] c = ConflictDetector.detect(f, manager, 2);
        RunwayConflict dep = null;
        for (RunwayConflict x : c) if (x.kind().equals("NO_RUNWAY")) dep = x;
        assertNotNull(dep);
        assertEquals("DEPARTURE", dep.pool());
        assertEquals(0, dep.capacity());
        assertArrayEquals(new String[]{"D-1"}, dep.flightIds());
    }

    @Test
    void arrivalsCanOverloadTheArrivalRunwaysEvenWhenTotalCapacityIsFine() {
        manager.setMode(1, RunwayMode.ARRIVALS_ONLY);
        manager.setMode(2, RunwayMode.DEPARTURES_ONLY);
        Flight[] f = sorted(flight("A-1", 10), flight("A-2", 10));
        RunwayConflict arrivalsConflict = null;
        for (RunwayConflict x : ConflictDetector.detect(f, manager, 2)) if (x.pool().equals("ARRIVAL")) arrivalsConflict = x;
        assertNotNull(arrivalsConflict);
        assertEquals(1, arrivalsConflict.capacity());
    }
}
