package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.Runway;
import com.airporttower.airporttower.model.RunwayMode;
import com.airporttower.airporttower.model.RunwayStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RunwayManagerTest {

    private Runway[] runways;
    private UndoManager undo;
    private EventLogger log;
    private RunwayManager manager;
    private int clock;

    @BeforeEach
    void setUp() {
        runways = new Runway[]{new Runway(1), new Runway(2)};
        undo = new UndoManager();
        log = new EventLogger();
        clock = 7;
        manager = new RunwayManager(runways, log, undo, () -> clock);
    }

    @Test
    void closeForMaintenanceBlocksTheRunwayAndIsLogged() {
        manager.closeForMaintenance(2);
        assertEquals(RunwayStatus.MAINTENANCE, runways[1].getStatus());
        assertEquals(1, manager.openRunways());
        assertTrue(log.recent(1)[0].startsWith("T+7m | RWY-2 closed"));
    }

    @Test
    void temporaryClosureReopensAfterItsMinutes() {
        manager.closeTemporarily(1, 2);
        assertEquals(1, manager.openRunways());
        manager.tick();
        assertFalse(runways[0].isAvailable());
        manager.tick();
        assertTrue(runways[0].isAvailable());
        assertTrue(log.recent(1)[0].contains("reopened after its temporary closure"));
    }

    @Test
    void unknownRunwayIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> manager.closeForMaintenance(9));
        assertThrows(IllegalArgumentException.class, () -> manager.reopen(0));
        assertThrows(IllegalArgumentException.class, () -> manager.setMode(-1, RunwayMode.MIXED));
    }

    @Test
    void badInputIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> manager.closeTemporarily(1, 0));
        assertThrows(IllegalArgumentException.class, () -> manager.closeTemporarily(1, 241));
        assertThrows(IllegalArgumentException.class, () -> manager.setMode(1, null));
        assertEquals(0, undo.historySize(), "failed operations must not leave undo entries");
    }

    @Test
    void closingTwiceAndReopeningAnOpenRunwayAreConflicts() {
        manager.closeForMaintenance(2);
        assertThrows(IllegalStateException.class, () -> manager.closeForMaintenance(2));
        assertThrows(IllegalStateException.class, () -> manager.closeTemporarily(2, 5));
        assertThrows(IllegalStateException.class, () -> manager.reopen(1));
        manager.reopen(2);
        assertThrows(IllegalStateException.class, () -> manager.setMode(1, RunwayMode.MIXED), "already mixed");
    }

    @Test
    void theLastRunwayThatAcceptsArrivalsCannotBeClosedOrRestricted() {
        manager.closeForMaintenance(1);
        assertThrows(IllegalStateException.class, () -> manager.closeForMaintenance(2));
        assertThrows(IllegalStateException.class, () -> manager.closeTemporarily(2, 10));
        assertThrows(IllegalStateException.class, () -> manager.setMode(2, RunwayMode.DEPARTURES_ONLY));
        assertTrue(runways[1].isAvailable());
        assertEquals(RunwayMode.MIXED, runways[1].getMode());
    }

    @Test
    void oneRunwayMayBeDeparturesOnlyWhileTheOtherTakesArrivals() {
        manager.setMode(1, RunwayMode.DEPARTURES_ONLY);
        assertEquals(1, manager.capacityFor(FlightType.ARRIVAL));
        assertEquals(2, manager.capacityFor(FlightType.DEPARTURE));
        assertThrows(IllegalStateException.class, () -> manager.setMode(2, RunwayMode.DEPARTURES_ONLY));
        manager.setMode(2, RunwayMode.ARRIVALS_ONLY);
        assertEquals(1, manager.capacityFor(FlightType.DEPARTURE));
    }

    @Test
    void closingARunwayThatTakesNoArrivalsIsAllowed() {
        manager.setMode(1, RunwayMode.DEPARTURES_ONLY);
        manager.closeForMaintenance(1);
        assertFalse(runways[0].isAvailable());
    }

    @Test
    void undoRestoresClosureReopenAndModeInReverseOrder() {
        manager.closeForMaintenance(2);
        manager.reopen(2);
        manager.setMode(2, RunwayMode.ARRIVALS_ONLY);
        assertEquals(3, undo.historySize());

        assertTrue(undo.undoLast());
        assertEquals(RunwayMode.MIXED, runways[1].getMode());
        assertTrue(undo.undoLast());
        assertEquals(RunwayStatus.MAINTENANCE, runways[1].getStatus(), "undoing the reopen closes it again");
        assertTrue(undo.undoLast());
        assertEquals(RunwayStatus.OPEN, runways[1].getStatus());
        assertFalse(undo.undoLast());
    }

    @Test
    void undoOfATemporaryClosureReopensTheRunway() {
        manager.closeTemporarily(1, 30);
        assertTrue(undo.undoLast());
        assertTrue(runways[0].isAvailable());
        assertEquals(0, runways[0].getUnavailableMinutes());
    }

    @Test
    void constructorRequiresItsCollaborators() {
        assertThrows(NullPointerException.class, () -> new RunwayManager(null, log, undo, () -> 0));
        assertThrows(NullPointerException.class, () -> new RunwayManager(runways, null, undo, () -> 0));
        assertThrows(NullPointerException.class, () -> new RunwayManager(runways, log, null, () -> 0));
        assertThrows(NullPointerException.class, () -> new RunwayManager(runways, log, undo, null));
    }
}
