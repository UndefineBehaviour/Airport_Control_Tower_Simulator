package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.EmergencyCategory;
import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.FuelLevel;
import com.airporttower.airporttower.model.Priority;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FlightTrackerTest {

    private FlightTracker tracker;

    @BeforeEach
    void setUp() {
        tracker = new FlightTracker(new RouteService().getGraph(), FlightGenerator.HOME_AIRPORT);
    }

    private static Flight arrival(String id, String origin, int fuel, int scheduled) {
        return new Flight(id, "T", origin, "Mumbai", FlightType.ARRIVAL, Priority.NORMAL, fuel, scheduled);
    }

    private static Flight departure(String id, String dest, int scheduled) {
        return new Flight(id, "T", "Mumbai", dest, FlightType.DEPARTURE, Priority.NORMAL, 90, scheduled);
    }

    @Test
    void anArrivalBeforeItsTimeIsEnRouteHighAndFast() {
        Flight f = arrival("A-1", "Delhi", 80, 60);
        f.setStatus(FlightStatus.WAITING);
        FlightTelemetry t = tracker.track(f, 10, null);
        assertEquals(FlightPhase.EN_ROUTE, t.phase());
        assertEquals(36000, t.altitudeFt());
        assertEquals(450, t.groundSpeedKt());
        assertTrue(t.onRadar());
        assertEquals(50, t.minutesToEta());
        assertEquals(60, t.etaMinute());
    }

    @Test
    void aCloserArrivalIsLowerAndNearerTheCentre() {
        Flight far = arrival("A-1", "Delhi", 80, 50);
        Flight near = arrival("A-2", "Delhi", 80, 25);
        far.setStatus(FlightStatus.WAITING);
        near.setStatus(FlightStatus.WAITING);
        FlightTelemetry tf = tracker.track(far, 10, null);
        FlightTelemetry tn = tracker.track(near, 10, null);
        assertTrue(tn.altitudeFt() < tf.altitudeFt());
        assertTrue(Math.hypot(tn.radarX(), tn.radarY()) < Math.hypot(tf.radarX(), tf.radarY()));
        assertTrue(Math.hypot(tf.radarX(), tf.radarY()) <= 1.0);
    }

    @Test
    void anOverdueWaitingArrivalIsHoldingInAStackNearTheAirport() {
        Flight f = arrival("A-1", "Delhi", 50, 5);
        f.setStatus(FlightStatus.WAITING);
        FlightTelemetry t = tracker.track(f, 10, null);
        assertEquals(FlightPhase.HOLDING, t.phase());
        assertTrue(t.altitudeFt() >= 3000 && t.altitudeFt() <= 7000);
        assertEquals(210, t.groundSpeedKt());
        assertEquals(5, t.delayMinutes());
        assertTrue(Math.hypot(t.radarX(), t.radarY()) < 0.2);
        FlightTelemetry later = tracker.track(f, 11, null);
        assertTrue(t.radarX() != later.radarX() || t.radarY() != later.radarY(), "a holding aircraft circles");
    }

    @Test
    void clearedAndCompletedArrivalsAreOnTheGround() {
        Flight f = arrival("A-1", "Delhi", 50, 5);
        f.setStatus(FlightStatus.CLEARED);
        FlightTelemetry landing = tracker.track(f, 6, null);
        assertEquals(FlightPhase.LANDING, landing.phase());
        assertEquals(0, landing.altitudeFt());
        assertEquals(130, landing.groundSpeedKt());
        f.setStatus(FlightStatus.COMPLETED);
        f.setCompletedAtMinute(8);
        FlightTelemetry landed = tracker.track(f, 9, null);
        assertEquals(FlightPhase.LANDED, landed.phase());
        assertFalse(landed.onRadar());
        assertEquals(8, landed.etaMinute());
    }

    @Test
    void aDepartureClimbsAndLeavesTheRadarAfterFortyFiveMinutes() {
        Flight f = departure("D-1", "Delhi", 5);
        f.setStatus(FlightStatus.COMPLETED);
        f.setCompletedAtMinute(10);
        FlightTelemetry early = tracker.track(f, 12, null);
        FlightTelemetry later = tracker.track(f, 30, null);
        assertEquals(FlightPhase.CLIMBING, early.phase());
        assertTrue(later.altitudeFt() > early.altitudeFt());
        assertTrue(later.groundSpeedKt() > early.groundSpeedKt());
        assertTrue(Math.hypot(later.radarX(), later.radarY()) > Math.hypot(early.radarX(), early.radarY()));
        FlightTelemetry gone = tracker.track(f, 60, null);
        assertEquals(FlightPhase.DEPARTED, gone.phase());
        assertFalse(gone.onRadar());
    }

    @Test
    void departuresOnTheGroundAreBoardingThenAtTheHoldingPoint() {
        Flight f = departure("D-1", "Delhi", 20);
        f.setStatus(FlightStatus.WAITING);
        assertEquals(FlightPhase.BOARDING, tracker.track(f, 5, null).phase());
        assertEquals(FlightPhase.HOLDING_POINT, tracker.track(f, 25, null).phase());
        assertFalse(tracker.track(f, 5, null).onRadar());
        f.setStatus(FlightStatus.CLEARED);
        FlightTelemetry roll = tracker.track(f, 21, null);
        assertEquals(FlightPhase.TAKEOFF, roll.phase());
        assertEquals(150, roll.groundSpeedKt());
    }

    @Test
    void cancelledFlightsAreNotOnTheRadar() {
        Flight f = arrival("A-1", "Delhi", 80, 20);
        f.setStatus(FlightStatus.CANCELLED);
        FlightTelemetry t = tracker.track(f, 5, null);
        assertEquals(FlightPhase.CANCELLED, t.phase());
        assertFalse(t.onRadar());
    }

    @Test
    void headingPointsTowardsTheAirportForArrivalsAndAwayForDepartures() {
        // Delhi lies north-east of Mumbai on the route map, so an arrival from Delhi flies roughly south-west
        Flight in = arrival("A-1", "Delhi", 80, 40);
        in.setStatus(FlightStatus.WAITING);
        int inbound = tracker.track(in, 10, null).headingDeg();
        assertTrue(inbound > 180 && inbound < 270, "inbound heading " + inbound);
        Flight out = departure("D-1", "Delhi", 1);
        out.setStatus(FlightStatus.COMPLETED);
        out.setCompletedAtMinute(5);
        int outbound = tracker.track(out, 10, null).headingDeg();
        assertTrue(outbound > 0 && outbound < 90, "outbound heading " + outbound);
    }

    @Test
    void telemetryIsDeterministicAndStaysInsideTheRadar() {
        for (String city : FlightGenerator.CITIES) {
            for (int clock = 0; clock < 120; clock += 7) {
                Flight f = arrival("A-" + city, city, 60, 30);
                f.setStatus(FlightStatus.WAITING);
                FlightTelemetry a = tracker.track(f, clock, null);
                FlightTelemetry b = tracker.track(f, clock, null);
                assertEquals(a, b);
                assertTrue(Math.hypot(a.radarX(), a.radarY()) <= 1.0001, city + " at " + clock);
                assertTrue(a.headingDeg() >= 0 && a.headingDeg() < 360);
            }
        }
    }

    @Test
    void anUnknownCityStillGetsAPosition() {
        Flight f = arrival("A-1", "Atlantis", 80, 40);
        f.setStatus(FlightStatus.WAITING);
        FlightTelemetry t = tracker.track(f, 10, null);
        assertTrue(Math.hypot(t.radarX(), t.radarY()) <= 1.0);
    }

    @Test
    void fuelLevelEmergencyCategoryAndPlannedEtaAreReported() {
        Simulator sim = EngineTestSupport.emptySim(1, 1, 4);
        Flight f = arrival("A-1", "Delhi", 12, 5);
        sim.getScheduler().submit(f);
        sim.getScheduler().declareEmergency("A-1", EmergencyCategory.MEDICAL);
        SchedulePlan plan = DelayPredictor.plan(sim);
        FlightTelemetry t = tracker.track(f, sim.getClockMinutes(), plan);
        assertEquals(FuelLevel.LOW, t.fuelLevel());
        assertEquals("Medical", t.emergencyCategory());
        assertEquals(1, t.etaMinute(), "an emergency is planned for the next minute");
        assertEquals(1, t.runwayNumber());
        assertEquals(Priority.EMERGENCY, t.priority());
    }

    @Test
    void delayShownForFinishedFlightsIsTheRecordedDelay() {
        Flight f = arrival("A-1", "Delhi", 50, 5);
        f.setStatus(FlightStatus.COMPLETED);
        f.setDelayMinutes(7);
        f.setCompletedAtMinute(12);
        assertEquals(7, tracker.track(f, 20, null).delayMinutes());
    }
}
