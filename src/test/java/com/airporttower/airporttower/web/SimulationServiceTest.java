package com.airporttower.airporttower.web;

import com.airporttower.airporttower.engine.RouteService;
import com.airporttower.airporttower.web.dto.FlightView;
import com.airporttower.airporttower.web.dto.SimulationState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Plain unit test: no Spring context is started. */
class SimulationServiceTest {

    @Test
    void initialStateHasTheDefaultTower() {
        SimulationState s = new SimulationService(new RouteService()).state();
        assertEquals(0, s.clockMinutes());
        assertFalse(s.autoRun());
        assertEquals(2, s.runways().length);
        assertEquals(4, s.gates().length);
        assertEquals(4, s.waiting().length);
        assertNotNull(s.nextFlightId());
        assertFalse(s.canUndo());
    }

    @Test
    void tickAdvancesTheClock() {
        SimulationService svc = new SimulationService(new RouteService());
        svc.tick();
        SimulationState s = svc.tick();
        assertEquals(2, s.clockMinutes());
        assertTrue(s.recentLogs().length > 0);
    }

    @Test
    void autoTickOnlyRunsWhenAutoRunIsOn() {
        SimulationService svc = new SimulationService(new RouteService());
        svc.autoTick();
        assertEquals(0, svc.state().clockMinutes());
        svc.setAutoRun(true);
        svc.autoTick();
        svc.autoTick();
        assertEquals(2, svc.state().clockMinutes());
        assertTrue(svc.state().autoRun());
    }

    @Test
    void emergencyThenUndo() {
        SimulationService svc = new SimulationService(new RouteService());
        FlightView target = svc.state().waiting()[0];
        SimulationState after = svc.declareEmergency(target.id(), "GENERAL");
        assertTrue(after.canUndo());
        String priority = null;
        for (FlightView f : after.waiting()) {
            if (f.id().equals(target.id())) priority = f.priority();
        }
        assertEquals("EMERGENCY", priority);

        SimulationState undone = svc.undo();
        assertFalse(undone.canUndo());
    }

    @Test
    void undoWithNothingToUndoIsAConflict() {
        assertThrows(IllegalStateException.class, () -> new SimulationService(new RouteService()).undo());
    }

    @Test
    void emergencyOnUnknownFlightIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SimulationService(new RouteService()).declareEmergency("NOPE-1", "GENERAL"));
    }

    @Test
    void resetStartsAFreshTowerAndSwitchesAutoRunOff() {
        SimulationService svc = new SimulationService(new RouteService());
        svc.setAutoRun(true);
        svc.tick();
        svc.tick();
        SimulationState s = svc.reset();
        assertEquals(0, s.clockMinutes());
        assertFalse(s.autoRun());
    }

    @Test
    void stateIsASnapshotAndDoesNotChangeLater() {
        SimulationService svc = new SimulationService(new RouteService());
        SimulationState before = svc.state();
        svc.tick();
        svc.tick();
        assertEquals(0, before.clockMinutes());
    }
}
