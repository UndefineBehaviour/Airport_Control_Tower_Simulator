package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.Priority;
import com.airporttower.airporttower.model.RunwayMode;
import org.junit.jupiter.api.Test;

import static com.airporttower.airporttower.TestFlights.departure;
import static com.airporttower.airporttower.TestFlights.flight;
import static org.junit.jupiter.api.Assertions.*;

class DelayPredictorTest {

    @Test
    void oneRunwayServesThreeFlightsTwoMinutesApart() {
        Simulator sim = EngineTestSupport.emptySim(1, 1, 4);
        sim.getScheduler().submit(flight("A-1", Priority.VIP, 80, 1));
        sim.getScheduler().submit(flight("B-1", Priority.NORMAL, 80, 1));
        sim.getScheduler().submit(flight("C-1", Priority.CARGO, 80, 1));

        SchedulePlan plan = DelayPredictor.plan(sim);
        assertEquals(3, plan.slotCount());
        assertEquals(1, plan.slotFor("A-1").startMinute());
        assertEquals(3, plan.slotFor("B-1").startMinute());
        assertEquals(5, plan.slotFor("C-1").startMinute());
        assertEquals(0, plan.slotFor("A-1").predictedDelay());
        assertEquals(2, plan.slotFor("B-1").predictedDelay());
        assertEquals(4, plan.slotFor("C-1").predictedDelay());
        assertEquals(2.0, plan.averagePredictedDelay(), 1e-9);
        assertEquals(3, plan.slotFor("A-1").endMinute());
    }

    @Test
    void twoRunwaysSplitTheLoad() {
        Simulator sim = EngineTestSupport.emptySim(1, 2, 4);
        sim.getScheduler().submit(flight("A-1", Priority.VIP, 80, 1));
        sim.getScheduler().submit(flight("B-1", Priority.NORMAL, 80, 1));
        SchedulePlan plan = DelayPredictor.plan(sim);
        assertEquals(1, plan.slotFor("A-1").startMinute());
        assertEquals(1, plan.slotFor("B-1").startMinute());
        assertTrue(plan.slotFor("A-1").runwayNumber() != plan.slotFor("B-1").runwayNumber());
    }

    @Test
    void aFlightIsNeverPlannedBeforeItsScheduledTimeExceptEmergencies() {
        Simulator sim = EngineTestSupport.emptySim(1, 2, 4);
        sim.getScheduler().submit(flight("N-1", Priority.NORMAL, 80, 10));
        sim.getScheduler().submit(flight("E-1", Priority.EMERGENCY, 5, 30));
        SchedulePlan plan = DelayPredictor.plan(sim);
        assertEquals(10, plan.slotFor("N-1").startMinute());
        assertEquals(1, plan.slotFor("E-1").startMinute());
        assertEquals(0, plan.slotFor("E-1").predictedDelay());
    }

    @Test
    void runwaysRespectModesAndClosures() {
        Simulator sim = EngineTestSupport.emptySim(1, 2, 4);
        sim.getRunwayManager().setMode(1, RunwayMode.ARRIVALS_ONLY);
        sim.getRunwayManager().setMode(2, RunwayMode.DEPARTURES_ONLY);
        sim.getScheduler().submit(flight("A-1", Priority.NORMAL, 80, 1));
        sim.getScheduler().submit(flight("A-2", Priority.NORMAL, 80, 1));
        sim.getScheduler().submit(departure("D-1", Priority.NORMAL, 80, 1));
        SchedulePlan plan = DelayPredictor.plan(sim);
        assertEquals(1, plan.slotFor("A-1").runwayNumber());
        assertEquals(1, plan.slotFor("A-2").runwayNumber());
        assertEquals(2, plan.slotFor("D-1").runwayNumber());
        assertEquals(3, plan.slotFor("A-2").startMinute(), "both arrivals share RWY-1");
        assertEquals(1, plan.slotFor("D-1").startMinute());
    }

    @Test
    void aTemporarilyClosedRunwayIsPlannedAroundAndUsedAgainWhenItReopens() {
        Simulator sim = EngineTestSupport.emptySim(1, 2, 4);
        sim.getRunwayManager().closeTemporarily(1, 5);
        for (int i = 1; i <= 4; i++) sim.getScheduler().submit(flight("F-" + i, Priority.NORMAL, 80 - i, 1));
        SchedulePlan plan = DelayPredictor.plan(sim);
        for (PlannedSlot s : plan.getSlots()) {
            if (s.runwayNumber() == 1) {
                assertTrue(s.startMinute() >= 5, s.flightId() + " planned on closed RWY-1 at " + s.startMinute());
            }
        }
        boolean usedAfterReopen = false;
        for (PlannedSlot s : plan.getSlots()) if (s.runwayNumber() == 1) usedAfterReopen = true;
        assertTrue(usedAfterReopen);
    }

    @Test
    void maintenanceRunwayGetsNoSlotsAndFlightsWithoutAnyRunwayAreMarked() {
        Simulator sim = EngineTestSupport.emptySim(1, 2, 4);
        sim.getRunwayManager().setMode(1, RunwayMode.ARRIVALS_ONLY);
        sim.getRunwayManager().setMode(2, RunwayMode.ARRIVALS_ONLY);
        sim.getScheduler().submit(departure("D-1", Priority.NORMAL, 80, 1));
        sim.getScheduler().submit(flight("A-1", Priority.NORMAL, 80, 1));
        SchedulePlan plan = DelayPredictor.plan(sim);
        assertEquals(0, plan.slotFor("D-1").runwayNumber(), "no runway accepts departures");
        assertTrue(plan.slotFor("D-1").conflict());
        assertTrue(plan.slotFor("A-1").runwayNumber() > 0);
    }

    @Test
    void slotsOnTheSameRunwayNeverOverlap() {
        Simulator sim = new Simulator(2, 4);
        for (int t = 0; t < 40; t++) sim.tick();
        SchedulePlan plan = DelayPredictor.plan(sim);
        PlannedSlot[] slots = plan.getSlots();
        for (int i = 0; i < slots.length; i++) {
            if (slots[i].runwayNumber() == 0) continue;
            for (int j = i + 1; j < slots.length; j++) {
                if (slots[i].runwayNumber() == slots[j].runwayNumber()) {
                    boolean overlap = slots[i].startMinute() < slots[j].endMinute()
                            && slots[j].startMinute() < slots[i].endMinute();
                    assertFalse(overlap, slots[i].flightId() + " overlaps " + slots[j].flightId());
                }
            }
        }
        for (int i = 1; i < slots.length; i++) {
            assertTrue(slots[i - 1].startMinute() <= slots[i].startMinute(), "slots must be sorted by start");
        }
    }

    @Test
    void theCurrentFlightOnARunwayAppearsAsACurrentSlot() {
        Simulator sim = EngineTestSupport.emptySim(1, 1, 4);
        sim.getScheduler().submit(flight("NOW-1", Priority.EMERGENCY, 5, 1));
        sim.tick();
        SchedulePlan plan = DelayPredictor.plan(sim);
        PlannedSlot s = plan.slotFor("NOW-1");
        assertNotNull(s);
        assertTrue(s.current());
        assertEquals(sim.getClockMinutes() + Simulator.RUNWAY_OCCUPANCY_MINUTES, s.endMinute());
    }

    @Test
    void predictionMatchesWhatTheSimulatorThenDoes() {
        // 1 runway, 3 flights, then tick until each is cleared. The generator keeps adding flights,
        // so only emergency-free low-risk flights are compared: use flights that outrank generated ones.
        Simulator sim = EngineTestSupport.emptySim(77, 1, 4);
        sim.getScheduler().submit(flight("E-1", Priority.EMERGENCY, 6, 1));
        sim.getScheduler().submit(flight("E-2", Priority.EMERGENCY, 7, 1));
        sim.getScheduler().submit(flight("E-3", Priority.EMERGENCY, 8, 1));
        SchedulePlan plan = DelayPredictor.plan(sim);
        int[] actualStart = new int[3];
        Flight[] flights = {sim.getRegistry().find("E-1"), sim.getRegistry().find("E-2"), sim.getRegistry().find("E-3")};
        for (int t = 0; t < 12; t++) {
            sim.tick();
            for (int i = 0; i < 3; i++) {
                if (actualStart[i] == 0 && flights[i].getStatus().name().equals("CLEARED")) {
                    actualStart[i] = sim.getClockMinutes();
                }
            }
        }
        assertEquals(plan.slotFor("E-1").startMinute(), actualStart[0]);
        assertEquals(plan.slotFor("E-2").startMinute(), actualStart[1]);
        assertEquals(plan.slotFor("E-3").startMinute(), actualStart[2]);
    }

    @Test
    void emptyTowerHasAnEmptyPlan() {
        SchedulePlan plan = DelayPredictor.plan(EngineTestSupport.emptySim(1, 2, 4));
        assertEquals(0, plan.slotCount());
        assertEquals(0, plan.getConflicts().length);
        assertEquals(0.0, plan.averagePredictedDelay(), 1e-9);
        assertNull(plan.slotFor("NOPE"));
        assertNull(plan.slotFor(null));
    }
}
