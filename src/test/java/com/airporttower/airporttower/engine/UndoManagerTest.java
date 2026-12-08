package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.Priority;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.airporttower.airporttower.TestFlights.flight;
import static org.junit.jupiter.api.Assertions.*;

class UndoManagerTest {

    private static UndoableAction action(List<String> log, String name) {
        return new UndoableAction() {
            @Override
            public void undo() {
                log.remove(name);
            }

            @Override
            public String describe() {
                return "Action " + name;
            }
        };
    }

    @Test
    void undoOnEmptyHistoryReturnsFalse() {
        UndoManager m = new UndoManager();
        assertFalse(m.canUndo());
        assertFalse(m.undoLast());
        assertNull(m.peekLastDescription());
        assertEquals(0, m.historySize());
    }

    @Test
    void actionsAreUndoneNewestFirst() {
        List<String> log = new ArrayList<>();
        UndoManager m = new UndoManager();
        m.record(action(log, "1"));
        log.add("1");
        m.record(action(log, "2"));
        log.add("2");

        assertEquals("Action 2", m.peekLastDescription());
        assertEquals(2, m.historySize());
        assertTrue(m.undoLast());
        assertEquals(1, log.size());
        assertEquals("1", log.get(0));
        assertTrue(m.undoLast());
        assertTrue(log.isEmpty());
        assertFalse(m.undoLast());
    }

    @Test
    void nullActionIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new UndoManager().record(null));
    }

    @Test
    void emergencyUndoRestoresPriorityFuelAndHeapOrder() {
        FlightRegistry registry = new FlightRegistry();
        UndoManager undo = new UndoManager();
        Scheduler s = new Scheduler(registry, new EventLogger(), undo);
        Flight normal = flight("NO-1", Priority.NORMAL, 90, 5);
        Flight vip = flight("VI-1", Priority.VIP, 70, 5);
        s.submit(normal);
        s.submit(vip);

        s.declareEmergency("NO-1");
        assertEquals("NO-1", s.peekNextFlight().getFlightId());
        assertEquals(1, undo.historySize());
        assertEquals("Emergency on NO-1", undo.peekLastDescription());

        assertTrue(undo.undoLast());
        assertEquals(Priority.NORMAL, normal.getPriority());
        assertEquals(90, normal.getFuelPercent());
        assertEquals("VI-1", s.peekNextFlight().getFlightId(), "VIP must be back in front");
        assertFalse(undo.canUndo());
    }

    @Test
    void undoingTwoEmergenciesRestoresThemInReverseOrder() {
        UndoManager undo = new UndoManager();
        Scheduler s = new Scheduler(new FlightRegistry(), new EventLogger(), undo);
        Flight a = flight("A-1", Priority.CARGO, 80, 1);
        Flight b = flight("B-1", Priority.NORMAL, 80, 2);
        s.submit(a);
        s.submit(b);
        s.declareEmergency("A-1");
        s.declareEmergency("B-1");
        assertEquals(2, undo.historySize());
        undo.undoLast();
        assertEquals(Priority.NORMAL, b.getPriority());
        assertEquals(Priority.EMERGENCY, a.getPriority());
        undo.undoLast();
        assertEquals(Priority.CARGO, a.getPriority());
    }
}
