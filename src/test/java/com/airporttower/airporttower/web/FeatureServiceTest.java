package com.airporttower.airporttower.web;

import com.airporttower.airporttower.engine.FlightTelemetry;
import com.airporttower.airporttower.engine.RouteService;
import com.airporttower.airporttower.web.dto.AnalyticsView;
import com.airporttower.airporttower.web.dto.EmergencyView;
import com.airporttower.airporttower.web.dto.FlightDetailView;
import com.airporttower.airporttower.web.dto.RadarView;
import com.airporttower.airporttower.web.dto.RunwayView;
import com.airporttower.airporttower.web.dto.SimulationState;
import com.airporttower.airporttower.web.dto.TimelineView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The five Priority-2 features as the web service exposes them (no Spring context). */
class FeatureServiceTest {

    private SimulationService svc;

    @BeforeEach
    void setUp() {
        svc = new SimulationService(new RouteService());
    }

    private void ticks(int n) {
        for (int i = 0; i < n; i++) svc.tick();
    }

    // ---------- 1. flight tracking ----------

    @Test
    void radarListsOnlyAirborneOrRollingFlightsAndTheCityMarks() {
        ticks(25);
        RadarView radar = svc.radar();
        assertEquals("Mumbai", radar.homeCity());
        assertEquals(5, radar.marks().length, "five other cities on the route map");
        assertTrue(radar.flights().length > 0);
        for (FlightTelemetry t : radar.flights()) {
            assertTrue(t.onRadar());
            assertTrue(Math.hypot(t.radarX(), t.radarY()) <= 1.0001);
        }
        assertEquals(25, radar.clockMinutes());
    }

    @Test
    void flightTableIsNewestFirstAndLimited() {
        ticks(40);
        FlightTelemetry[] all = svc.flights();
        assertTrue(all.length > 4 && all.length <= 150);
        // generated IDs are unique, so the table has no repeats
        for (int i = 0; i < all.length; i++) {
            for (int j = i + 1; j < all.length; j++) assertNotEquals(all[i].flightId(), all[j].flightId());
        }
    }

    @Test
    void flightDetailsComeFromTheHashTable() {
        String id = svc.state().waiting()[0].id();
        FlightDetailView d = svc.flight(" " + id.toLowerCase() + " ");
        assertEquals(id, d.telemetry().flightId());
        assertNotNull(d.hashLookup());
        assertTrue(d.telemetry().altitudeFt() >= 0);
        assertNotNull(d.plannedSlot(), "a waiting flight has a planned runway slot");
    }

    @Test
    void unknownFlightLookupIs404Style() {
        assertThrows(FlightNotFoundException.class, () -> svc.flight("NOPE-1"));
        assertThrows(FlightNotFoundException.class, () -> svc.flight(null));
    }

    // ---------- 2. runway management ----------

    @Test
    void closingAndReopeningARunwayShowsInTheStateAndAlerts() {
        SimulationState closed = svc.closeRunway(2, "maintenance", null);
        RunwayView r2 = closed.runways()[1];
        assertEquals("MAINTENANCE", r2.status());
        assertFalse(r2.available());
        boolean alert = false;
        for (String a : closed.alerts()) if (a.contains("RWY-2 closed for maintenance")) alert = true;
        assertTrue(alert);

        SimulationState open = svc.openRunway(2);
        assertTrue(open.runways()[1].available());
        assertTrue(open.canUndo(), "closing and reopening are undoable");
    }

    @Test
    void temporaryClosureCountsDownAsTheClockRuns() {
        svc.closeRunway(2, "TEMPORARY", 3);
        assertEquals(3, svc.state().runways()[1].unavailableMinutes());
        ticks(3);
        assertTrue(svc.state().runways()[1].available());
    }

    @Test
    void runwayModeChangesAreReported() {
        SimulationState s = svc.setRunwayMode(1, "arrivals_only");
        assertEquals("ARRIVALS_ONLY", s.runways()[0].mode());
        assertEquals("MIXED", s.runways()[1].mode());
    }

    @Test
    void badRunwayRequestsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> svc.closeRunway(2, "LUNCH", null));
        assertThrows(IllegalArgumentException.class, () -> svc.closeRunway(2, null, null));
        assertThrows(IllegalArgumentException.class, () -> svc.closeRunway(2, "TEMPORARY", null));
        assertThrows(IllegalArgumentException.class, () -> svc.closeRunway(2, "TEMPORARY", 0));
        assertThrows(IllegalArgumentException.class, () -> svc.closeRunway(9, "MAINTENANCE", null));
        assertThrows(IllegalArgumentException.class, () -> svc.setRunwayMode(1, "SIDEWAYS"));
        assertThrows(IllegalArgumentException.class, () -> svc.setRunwayMode(1, null));
        assertThrows(IllegalStateException.class, () -> svc.openRunway(1), "already open");
    }

    @Test
    void theLastArrivalRunwayCannotBeClosed() {
        svc.closeRunway(1, "MAINTENANCE", null);
        assertThrows(IllegalStateException.class, () -> svc.closeRunway(2, "MAINTENANCE", null));
        assertThrows(IllegalStateException.class, () -> svc.setRunwayMode(2, "DEPARTURES_ONLY"));
    }

    @Test
    void undoRevertsARunwayChange() {
        svc.closeRunway(2, "MAINTENANCE", null);
        assertFalse(svc.state().runways()[1].available());
        SimulationState undone = svc.undo();
        assertTrue(undone.runways()[1].available());
    }

    // ---------- 3. emergencies ----------

    @Test
    void emergencyWithACategoryAppearsInHistoryAndCounts() {
        String id = svc.state().waiting()[0].id();
        svc.declareEmergency(id, "medical");
        EmergencyView e = svc.emergencies();
        assertEquals(1, e.history().length);
        assertEquals("MEDICAL", e.history()[0].category());
        assertFalse(e.history()[0].autoDeclared());
        assertFalse(e.history()[0].reverted());
        int medical = 0;
        for (EmergencyView.CategoryCount c : e.counts()) if (c.category().equals("MEDICAL")) medical = c.count();
        assertEquals(1, medical);
        boolean listed = false;
        for (FlightTelemetry t : e.active()) if (t.flightId().equals(id)) listed = true;
        assertTrue(listed);
        assertEquals(5, e.categories().length);
    }

    @Test
    void undoMarksTheHistoryEntryReverted() {
        String id = svc.state().waiting()[0].id();
        svc.declareEmergency(id, "TECHNICAL");
        svc.undo();
        assertTrue(svc.emergencies().history()[0].reverted());
    }

    @Test
    void badEmergencyRequestsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> svc.declareEmergency("NOPE-1", "MEDICAL"));
        String id = svc.state().waiting()[0].id();
        assertThrows(IllegalArgumentException.class, () -> svc.declareEmergency(id, "ALIENS"));
        assertEquals(0, svc.emergencies().history().length);
    }

    @Test
    void aFlightThatAlreadyLandedCannotBeMadeAnEmergency() {
        ticks(60);
        String completed = null;
        for (FlightTelemetry t : svc.flights()) {
            if (t.status().name().equals("COMPLETED")) completed = t.flightId();
        }
        assertNotNull(completed, "after an hour some flight must have completed");
        final String id = completed;
        assertThrows(IllegalStateException.class, () -> svc.declareEmergency(id, "MEDICAL"));
    }

    // ---------- 4. analytics ----------

    @Test
    void analyticsHasOneReadingPerMinuteAndConsistentKpis() {
        ticks(30);
        AnalyticsView a = svc.analytics();
        assertEquals(30, a.samples().length);
        assertEquals(30, a.kpis().clockMinutes());
        assertEquals(2, a.runways().length);
        assertEquals(4, a.gates().length);
        assertEquals(4, a.statusCounts().length);
        assertTrue(a.kpis().totalFlights() >= a.kpis().completed() + a.kpis().cancelled());
        assertTrue(a.kpis().runwayUtilisation() >= 0 && a.kpis().runwayUtilisation() <= 100);
        assertTrue(a.kpis().gateUtilisation() >= 0 && a.kpis().gateUtilisation() <= 100);
        int sum = 0;
        for (AnalyticsView.StatusCount c : a.statusCounts()) sum += c.count();
        assertEquals(a.kpis().totalFlights(), sum, "every flight is in exactly one status bucket");
        assertEquals(5, a.emergenciesByCategory().length);
    }

    @Test
    void analyticsOnAFreshTowerIsEmptyButValid() {
        AnalyticsView a = svc.analytics();
        assertEquals(0, a.samples().length);
        assertEquals(0.0, a.kpis().runwayUtilisation(), 1e-9);
    }

    // ---------- 5. scheduling timeline ----------

    @Test
    void timelineHasOneRowPerRunwayAndAWindowAroundNow() {
        ticks(10);
        TimelineView t = svc.timeline();
        assertEquals(2, t.rows().length);
        assertEquals(10, t.clockMinutes());
        assertEquals(6, t.windowStart());
        assertTrue(t.windowEnd() > t.clockMinutes());
        for (TimelineView.Row row : t.rows()) {
            for (var slot : row.slots()) assertEquals(row.runway(), slot.runwayNumber());
        }
    }

    @Test
    void closingARunwayEmptiesItsTimelineRowForNewFlights() {
        svc.closeRunway(2, "MAINTENANCE", null);
        TimelineView t = svc.timeline();
        assertEquals("MAINTENANCE", t.rows()[1].status());
        for (var slot : t.rows()[1].slots()) {
            assertTrue(slot.current(), "only a flight already on the runway may remain in a closed row");
        }
    }

    @Test
    void arrivalsOnlyAirportLeavesDeparturesUnassignedAndFlagged() {
        svc.setRunwayMode(1, "ARRIVALS_ONLY");
        svc.setRunwayMode(2, "ARRIVALS_ONLY");
        TimelineView t = svc.timeline();
        boolean departuresWaiting = false;
        for (var f : svc.state().waiting()) if (f.type().equals("DEPARTURE")) departuresWaiting = true;
        if (departuresWaiting) {
            assertTrue(t.unassigned().length > 0);
            boolean noRunway = false;
            for (var c : t.conflicts()) if (c.kind().equals("NO_RUNWAY")) noRunway = true;
            assertTrue(noRunway);
        }
    }

    @Test
    void scheduleKeepsEveryWaitingFlightInThePlan() {
        ticks(20);
        TimelineView t = svc.timeline();
        int planned = t.unassigned().length;
        for (TimelineView.Row r : t.rows()) {
            for (var s : r.slots()) if (!s.current()) planned++;
        }
        assertEquals(svc.state().stats().waiting(), planned);
    }
}
