package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.EmergencyCategory;
import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.Priority;
import com.airporttower.airporttower.model.Runway;
import com.airporttower.airporttower.model.RunwayMode;
import org.junit.jupiter.api.Test;

import static com.airporttower.airporttower.TestFlights.departure;
import static com.airporttower.airporttower.TestFlights.flight;
import static org.junit.jupiter.api.Assertions.*;

/** The runway rules, schedule gating, delay and emergency rules as the running simulator applies them. */
class SimulatorRulesTest {

    @Test
    void aClosedRunwayIsNeverAssignedAFlight() {
        Simulator sim = new Simulator(2, 4);
        sim.getRunwayManager().closeForMaintenance(2);
        for (int t = 0; t < 150; t++) {
            sim.tick();
            assertTrue(sim.getRunways()[1].isFree(), "closed RWY-2 got a flight at T+" + t);
        }
        assertTrue(sim.getRegistry().size() > 20);
    }

    @Test
    void arrivalsOnlyAndDeparturesOnlyRunwaysOnlyTakeTheirTraffic() {
        Simulator sim = new Simulator(2, 4);
        sim.getRunwayManager().setMode(1, RunwayMode.ARRIVALS_ONLY);
        sim.getRunwayManager().setMode(2, RunwayMode.DEPARTURES_ONLY);
        int arrivals = 0;
        int departures = 0;
        for (int t = 0; t < 200; t++) {
            sim.tick();
            Flight on1 = sim.getRunways()[0].getCurrentFlight();
            Flight on2 = sim.getRunways()[1].getCurrentFlight();
            if (on1 != null) {
                assertEquals(FlightType.ARRIVAL, on1.getType());
                arrivals++;
            }
            if (on2 != null) {
                assertEquals(FlightType.DEPARTURE, on2.getType());
                departures++;
            }
        }
        assertTrue(arrivals > 0 && departures > 0, "both runways should have been used");
    }

    @Test
    void temporaryClosureBlocksThenReopensAndFlightsResume() {
        Simulator sim = EngineTestSupport.emptySim(5, 2, 4);
        sim.getRunwayManager().closeTemporarily(2, 6);
        boolean used = false;
        for (int t = 1; t <= 30; t++) {
            sim.tick();
            if (t < 6) {
                assertTrue(sim.getRunways()[1].isFree(), "RWY-2 must stay empty while closed, T+" + t);
            } else if (!sim.getRunways()[1].isFree()) {
                used = true;
            }
        }
        assertTrue(sim.getRunways()[1].isAvailable());
        assertTrue(used, "RWY-2 should carry traffic again after it reopened");
    }

    @Test
    void closingABusyRunwayLetsTheFlightOnItFinish() {
        Simulator sim = EngineTestSupport.emptySim(3, 2, 4);
        Flight f = flight("BUSY-1", Priority.EMERGENCY, 9, 1);
        sim.getScheduler().submit(f);
        sim.tick();
        Runway busy = sim.getRunways()[0];
        assertSame(f, busy.getCurrentFlight());
        sim.getRunwayManager().closeForMaintenance(1);
        assertSame(f, busy.getCurrentFlight(), "closing does not throw the flight off");
        sim.tick();
        sim.tick();
        assertEquals(FlightStatus.COMPLETED, f.getStatus());
        assertTrue(busy.isFree());
        for (int i = 0; i < 20; i++) {
            sim.tick();
            assertTrue(busy.isFree(), "no new flight on the closed runway");
        }
    }

    @Test
    void flightsWaitForTheirScheduledTime() {
        Simulator sim = EngineTestSupport.emptySim(8, 1, 4);
        Flight late = flight("LATE-1", Priority.NORMAL, 90, 3);
        sim.getScheduler().submit(late);
        sim.tick();
        sim.tick();
        assertEquals(FlightStatus.WAITING, late.getStatus(), "scheduled for T+3, so not cleared at T+2");
        sim.tick();
        assertEquals(FlightStatus.CLEARED, late.getStatus(), "cleared as soon as it is due and the runway is free");
        assertEquals(0, late.getDelayMinutes());
    }

    @Test
    void aFlightThatHadToWaitForARunwayGetsADelay() {
        Simulator sim = EngineTestSupport.emptySim(8, 2, 4);
        sim.getRunwayManager().closeTemporarily(2, 20);
        sim.getRunwayManager().setMode(1, RunwayMode.ARRIVALS_ONLY);
        Flight a = flight("FIRST-1", Priority.VIP, 90, 1);
        Flight b = flight("SECOND-1", Priority.NORMAL, 90, 1);
        sim.getScheduler().submit(a);
        sim.getScheduler().submit(b);
        for (int t = 0; t < 8; t++) sim.tick();
        assertEquals(0, a.getDelayMinutes());
        assertTrue(b.getDelayMinutes() >= 2, "SECOND-1 waited behind FIRST-1, delay=" + b.getDelayMinutes());
    }

    @Test
    void completionMinuteIsRecorded() {
        Simulator sim = EngineTestSupport.emptySim(1, 2, 4);
        Flight f = departure("DEP-1", Priority.EMERGENCY, 50, 1);
        sim.getScheduler().submit(f);
        assertEquals(-1, f.getCompletedAtMinute());
        for (int t = 0; t < 4; t++) sim.tick();
        assertEquals(FlightStatus.COMPLETED, f.getStatus());
        assertTrue(f.getCompletedAtMinute() > 0 && f.getCompletedAtMinute() <= 4);
    }

    @Test
    void emergencyCategoryFlowsThroughTheSimulatorAndLogsIt() {
        Simulator sim = EngineTestSupport.emptySim(2, 2, 4);
        Flight f = flight("MED-1", Priority.NORMAL, 70, 50);
        sim.getScheduler().submit(f);
        sim.triggerEmergency("med-1", EmergencyCategory.MEDICAL);
        assertEquals(EmergencyCategory.MEDICAL, f.getEmergencyCategory());
        assertTrue(sim.getRecentLogs(1)[0].contains("Medical"));
        sim.tick();
        assertEquals(FlightStatus.CLEARED, f.getStatus(), "an emergency is cleared before its scheduled time");
    }

    @Test
    void emergencyOnAClearedFlightThroughTheSimulatorIsRefused() {
        Simulator sim = EngineTestSupport.emptySim(2, 2, 4);
        Flight f = flight("GO-1", Priority.EMERGENCY, 8, 1);
        sim.getScheduler().submit(f);
        sim.tick();
        assertEquals(FlightStatus.CLEARED, f.getStatus());
        assertThrows(IllegalStateException.class, () -> sim.triggerEmergency("GO-1", EmergencyCategory.TECHNICAL));
    }

    @Test
    void holdingFlightsOnAClosedAirportEventuallyBecomeFuelEmergencies() {
        Simulator sim = EngineTestSupport.emptySim(4, 1, 4);
        // Weather closes the only runway. The manager would refuse this, so close it on the model directly.
        sim.getRunways()[0].closeTemporarily(60);
        Flight f = flight("HOLD-1", Priority.NORMAL, 14, 1);
        sim.getScheduler().submit(f);
        for (int t = 0; t < 12; t++) sim.tick();

        assertEquals(Priority.EMERGENCY, f.getPriority());
        assertEquals(EmergencyCategory.FUEL_CRITICAL, f.getEmergencyCategory());
        assertEquals(FlightStatus.WAITING, f.getStatus(), "no runway was open, so it is still holding");
        EmergencyRecord[] history = sim.getScheduler().emergencyHistory();
        boolean auto = false;
        for (EmergencyRecord r : history) {
            if (r.getFlightId().equals("HOLD-1") && r.isAutoDeclared()) auto = true;
        }
        assertTrue(auto, "the escalation must appear in the emergency history");
        assertTrue(f.getFuelPercent() <= 10);
    }

    @Test
    void analyticsGetsOneReadingPerTick() {
        Simulator sim = new Simulator(2, 4);
        for (int t = 0; t < 10; t++) sim.tick();
        assertEquals(10, sim.getAnalytics().samples().length);
        assertEquals(10, sim.getAnalytics().getRecordedMinutes());
    }
}
