package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.Gate;
import com.airporttower.airporttower.model.Priority;
import com.airporttower.airporttower.model.Runway;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SimulatorTest {

    /** A simulator with a fixed random seed, so every run of the test sees the same traffic. */
    private static Simulator seeded(long seed, int runways, int gates) {
        FlightRegistry registry = new FlightRegistry();
        EventLogger logger = new EventLogger();
        UndoManager undo = new UndoManager();
        Scheduler scheduler = new Scheduler(registry, logger, undo);
        return new Simulator(scheduler, registry, new FlightGenerator(seed), logger, undo, runways, gates);
    }

    @Test
    void startsWithFreeRunwaysFreeGatesAndTimeZero() {
        Simulator sim = seeded(1, 2, 4);
        assertEquals(0, sim.getClockMinutes());
        assertEquals(2, sim.getRunways().length);
        assertEquals(4, sim.getGates().length);
        for (Runway r : sim.getRunways()) assertTrue(r.isFree());
        for (Gate g : sim.getGates()) assertTrue(g.isFree());
    }

    @Test
    void standardConstructorSeedsInitialTraffic() {
        Simulator sim = new Simulator();
        assertEquals(2, sim.getRunways().length);
        assertEquals(4, sim.getGates().length);
        assertEquals(4, sim.getScheduler().getWaitingCount());
        assertTrue(sim.getLogger().size() > 0);
    }

    @Test
    void atLeastOneRunwayAndGateEvenIfZeroIsRequested() {
        Simulator sim = seeded(1, 0, -5);
        assertEquals(1, sim.getRunways().length);
        assertEquals(1, sim.getGates().length);
    }

    @Test
    void multipleTicksAdvanceTheClockAndMoveTraffic() {
        Simulator sim = seeded(7, 2, 4);
        for (int i = 0; i < 60; i++) {
            sim.tick();
        }
        assertEquals(60, sim.getClockMinutes());
        int completed = 0;
        for (Flight f : sim.getRegistry().all()) {
            if (f.getStatus() == FlightStatus.COMPLETED) completed++;
        }
        assertTrue(completed > 10, "flights should be landing and taking off, completed=" + completed);
        assertTrue(sim.getRegistry().size() >= completed);
    }

    @Test
    void aRunwayHoldsAtMostOneFlightAndAFlightNeverUsesTwoRunwaysAtOnce() {
        Simulator sim = seeded(11, 3, 4);
        for (int t = 0; t < 200; t++) {
            sim.tick();
            Runway[] runways = sim.getRunways();
            for (int i = 0; i < runways.length; i++) {
                Flight a = runways[i].getCurrentFlight();
                if (a == null) continue;
                assertEquals(FlightStatus.CLEARED, a.getStatus(), "a flight on a runway must be CLEARED");
                for (int j = i + 1; j < runways.length; j++) {
                    assertTrue(runways[j].getCurrentFlight() != a, "one flight on two runways at T+" + t);
                }
            }
        }
    }

    @Test
    void aFlightOccupiesARunwayForExactlyTwoMinutes() {
        Simulator sim = seeded(5, 1, 4);
        Flight previous = null;
        int streak = 0;
        for (int t = 0; t < 100; t++) {
            sim.tick();
            Flight now = sim.getRunways()[0].getCurrentFlight();
            if (now != null && now == previous) {
                streak++;
            } else {
                if (previous != null && now != previous) {
                    assertEquals(2, streak + 1, "flight " + previous.getFlightId() + " should hold the runway 2 ticks");
                }
                streak = 0;
            }
            previous = now;
        }
    }

    @Test
    void gateOverflowIsHandledAndNeverExceedsTheGateCount() {
        Simulator sim = seeded(3, 3, 1);
        boolean sawApronHold = false;
        for (int t = 0; t < 300; t++) {
            sim.tick();
            int busy = 0;
            for (Gate g : sim.getGates()) {
                if (!g.isFree()) busy++;
            }
            assertTrue(busy <= 1, "more parked flights than gates");
            for (String line : sim.getRecentLogs(8)) {
                if (line.contains("all gates full")) sawApronHold = true;
            }
        }
        assertTrue(sawApronHold, "with 3 runways and 1 gate an arrival must eventually find the gate full");
    }

    @Test
    void gatesAreReleasedAfterTheTurnaround() {
        Simulator sim = seeded(9, 2, 2);
        boolean sawVacated = false;
        for (int t = 0; t < 120; t++) {
            sim.tick();
            for (String line : sim.getRecentLogs(8)) {
                if (line.contains("vacated by")) sawVacated = true;
            }
        }
        assertTrue(sawVacated);
    }

    @Test
    void emergencyThenUndoThroughTheSimulator() {
        Simulator sim = seeded(21, 2, 4);
        Flight a = new Flight("TEST-1", "T", "Delhi", "Mumbai",
                com.airporttower.airporttower.model.FlightType.ARRIVAL, Priority.NORMAL, 90, 50);
        sim.getScheduler().submit(a);

        sim.triggerEmergency("test-1");
        assertEquals(Priority.EMERGENCY, a.getPriority());
        assertTrue(sim.getUndoManager().canUndo());
        assertTrue(sim.getRecentLogs(1)[0].contains("Emergency declared"));

        assertTrue(sim.undoLastAction());
        assertEquals(Priority.NORMAL, a.getPriority());
        assertEquals(90, a.getFuelPercent());
        assertTrue(sim.getRecentLogs(1)[0].contains("Undone: Emergency on TEST-1"));
        assertFalse(sim.undoLastAction(), "nothing left to undo");
    }

    @Test
    void emergencyOnUnknownFlightIsReportedNotSwallowed() {
        Simulator sim = seeded(2, 2, 4);
        assertThrows(IllegalArgumentException.class, () -> sim.triggerEmergency("NOPE-1"));
    }

    @Test
    void emergencyFlightIsClearedOnTheNextTick() {
        Simulator sim = seeded(8, 1, 2);
        for (int i = 0; i < 6; i++) sim.tick();
        Flight a = new Flight("EMG-1", "T", "Delhi", "Mumbai",
                com.airporttower.airporttower.model.FlightType.ARRIVAL, Priority.CARGO, 80, sim.getClockMinutes() + 30);
        sim.getScheduler().submit(a);
        sim.triggerEmergency("EMG-1");
        // the single runway may be busy for up to two more ticks; after that the emergency must be next
        for (int i = 0; i < 3; i++) sim.tick();
        boolean cleared = a.getStatus() == FlightStatus.CLEARED || a.getStatus() == FlightStatus.COMPLETED;
        assertTrue(cleared, "emergency flight should have been cleared, status=" + a.getStatus());
    }

    @Test
    void constructorRequiresItsCollaborators() {
        FlightRegistry reg = new FlightRegistry();
        EventLogger log = new EventLogger();
        UndoManager undo = new UndoManager();
        Scheduler sch = new Scheduler(reg, log, undo);
        assertThrows(NullPointerException.class, () -> new Simulator(null, reg, new FlightGenerator(1), log, undo, 1, 1));
        assertThrows(NullPointerException.class, () -> new Simulator(sch, null, new FlightGenerator(1), log, undo, 1, 1));
        assertThrows(NullPointerException.class, () -> new Simulator(sch, reg, null, log, undo, 1, 1));
        assertThrows(NullPointerException.class, () -> new Simulator(sch, reg, new FlightGenerator(1), null, undo, 1, 1));
        assertThrows(NullPointerException.class, () -> new Simulator(sch, reg, new FlightGenerator(1), log, null, 1, 1));
    }

    @Test
    void recentLogsAreNewestFirst() {
        Simulator sim = seeded(4, 2, 4);
        sim.tick();
        sim.tick();
        String[] logs = sim.getRecentLogs(50);
        assertTrue(logs.length > 0);
        assertTrue(logs[0].startsWith("T+2m"), logs[0]);
    }
}
