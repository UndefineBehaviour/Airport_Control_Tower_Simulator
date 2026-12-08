package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.EmergencyCategory;
import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.Priority;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.airporttower.airporttower.TestFlights.departure;
import static com.airporttower.airporttower.TestFlights.flight;
import static org.junit.jupiter.api.Assertions.*;

class EmergencyTest {

    private EventLogger log;
    private UndoManager undo;
    private Scheduler scheduler;

    @BeforeEach
    void setUp() {
        log = new EventLogger();
        undo = new UndoManager();
        scheduler = new Scheduler(new FlightRegistry(), log, undo);
    }

    // ---------- categories ----------

    @Test
    void emergenciesAreRankedByCategory() {
        Flight general = flight("G-1", Priority.NORMAL, 50, 5);
        Flight security = flight("S-1", Priority.NORMAL, 50, 5);
        Flight technical = flight("T-1", Priority.NORMAL, 50, 5);
        Flight fuel = flight("F-1", Priority.NORMAL, 50, 5);
        Flight medical = flight("M-1", Priority.NORMAL, 50, 5);
        for (Flight f : new Flight[]{general, security, technical, fuel, medical}) scheduler.submit(f);

        scheduler.declareEmergency("G-1", EmergencyCategory.GENERAL);
        scheduler.declareEmergency("S-1", EmergencyCategory.SECURITY);
        scheduler.declareEmergency("T-1", EmergencyCategory.TECHNICAL);
        scheduler.declareEmergency("F-1", EmergencyCategory.FUEL_CRITICAL);
        scheduler.declareEmergency("M-1", EmergencyCategory.MEDICAL);

        assertEquals("M-1", scheduler.nextForRunway().getFlightId());
        assertEquals("F-1", scheduler.nextForRunway().getFlightId());
        assertEquals("T-1", scheduler.nextForRunway().getFlightId());
        assertEquals("S-1", scheduler.nextForRunway().getFlightId());
        assertEquals("G-1", scheduler.nextForRunway().getFlightId());
    }

    @Test
    void anEmergencyAlwaysBeatsANonEmergencyEvenWithLowFuel() {
        scheduler.submit(flight("V-1", Priority.VIP, 1, 1));
        scheduler.submit(flight("N-1", Priority.NORMAL, 90, 9));
        scheduler.declareEmergency("N-1", EmergencyCategory.SECURITY);
        assertEquals("N-1", scheduler.nextForRunway().getFlightId());
    }

    @Test
    void theCategoryIsStoredOnTheFlightAndFuelRulesDependOnIt() {
        Flight medical = flight("M-1", Priority.NORMAL, 90, 5);
        Flight fuel = flight("F-1", Priority.NORMAL, 90, 5);
        Flight general = flight("G-1", Priority.NORMAL, 90, 5);
        scheduler.submit(medical);
        scheduler.submit(fuel);
        scheduler.submit(general);
        scheduler.declareEmergency("M-1", EmergencyCategory.MEDICAL);
        scheduler.declareEmergency("F-1", EmergencyCategory.FUEL_CRITICAL);
        scheduler.declareEmergency("G-1");

        assertEquals(EmergencyCategory.MEDICAL, medical.getEmergencyCategory());
        assertEquals(90, medical.getFuelPercent(), "a medical emergency does not change fuel");
        assertEquals(8, fuel.getFuelPercent());
        assertEquals(12, general.getFuelPercent(), "the original general emergency keeps its fuel rule");
        assertEquals(EmergencyCategory.GENERAL, general.getEmergencyCategory());
    }

    @Test
    void fuelEmergencyIsForArrivalsOnly() {
        Flight dep = departure("D-1", Priority.NORMAL, 80, 5);
        scheduler.submit(dep);
        assertThrows(IllegalArgumentException.class, () -> scheduler.declareEmergency("D-1", EmergencyCategory.FUEL_CRITICAL));
        assertEquals(Priority.NORMAL, dep.getPriority());
        assertNull(dep.getEmergencyCategory());
        scheduler.declareEmergency("D-1", EmergencyCategory.MEDICAL);
        assertEquals(Priority.EMERGENCY, dep.getPriority());
    }

    @Test
    void nullCategoryIsRejected() {
        scheduler.submit(flight("A-1", Priority.NORMAL, 50, 5));
        assertThrows(IllegalArgumentException.class, () -> scheduler.declareEmergency("A-1", null));
    }

    @Test
    void declaringAgainOnAnEmergencyFlightChangesItsCategoryAndCanBeUndone() {
        Flight f = flight("A-1", Priority.EMERGENCY, 50, 5);
        scheduler.submit(f);
        scheduler.declareEmergency("A-1", EmergencyCategory.MEDICAL);
        assertEquals(EmergencyCategory.MEDICAL, f.getEmergencyCategory());
        assertTrue(undo.undoLast());
        assertNull(f.getEmergencyCategory());
        assertEquals(Priority.EMERGENCY, f.getPriority());
    }

    // ---------- only flights that can still be rescheduled ----------

    @Test
    void clearedCompletedAndCancelledFlightsCannotBecomeEmergencies() {
        Flight cleared = flight("C-1", Priority.NORMAL, 50, 5);
        scheduler.submit(cleared);
        scheduler.nextForRunway();   // status CLEARED
        assertEquals(FlightStatus.CLEARED, cleared.getStatus());
        assertThrows(IllegalStateException.class, () -> scheduler.declareEmergency("C-1", EmergencyCategory.MEDICAL));

        Flight done = flight("D-1", Priority.NORMAL, 50, 5);
        scheduler.submit(done);
        done.setStatus(FlightStatus.COMPLETED);
        assertThrows(IllegalStateException.class, () -> scheduler.declareEmergency("D-1", EmergencyCategory.MEDICAL));

        assertEquals(Priority.NORMAL, cleared.getPriority());
        assertEquals(0, scheduler.emergencyHistory().length, "refused declarations leave no history");
        assertEquals(0, undo.historySize());
    }

    // ---------- history ----------

    @Test
    void historyIsNewestFirstAndRecordsDetails() {
        scheduler.setClockMinutes(10);
        scheduler.submit(flight("A-1", Priority.CARGO, 70, 5));
        scheduler.submit(flight("B-1", Priority.NORMAL, 60, 5));
        scheduler.declareEmergency("A-1", EmergencyCategory.TECHNICAL);
        scheduler.setClockMinutes(12);
        scheduler.declareEmergency("B-1", EmergencyCategory.MEDICAL);

        EmergencyRecord[] h = scheduler.emergencyHistory();
        assertEquals(2, h.length);
        assertEquals("B-1", h[0].getFlightId());
        assertEquals(12, h[0].getMinute());
        assertEquals(EmergencyCategory.MEDICAL, h[0].getCategory());
        assertEquals(Priority.NORMAL, h[0].getPreviousPriority());
        assertFalse(h[0].isAutoDeclared());
        assertEquals("A-1", h[1].getFlightId());
        assertEquals(10, h[1].getMinute());
        assertEquals(1, scheduler.emergencyCount(EmergencyCategory.MEDICAL));
        assertEquals(0, scheduler.emergencyCount(EmergencyCategory.SECURITY));
    }

    @Test
    void undoMarksTheHistoryEntryRevertedAndItNoLongerCounts() {
        scheduler.submit(flight("A-1", Priority.NORMAL, 70, 5));
        scheduler.declareEmergency("A-1", EmergencyCategory.MEDICAL);
        undo.undoLast();
        EmergencyRecord[] h = scheduler.emergencyHistory();
        assertEquals(1, h.length);
        assertTrue(h[0].isReverted());
        assertEquals(0, scheduler.emergencyCount(EmergencyCategory.MEDICAL));
        assertEquals(Priority.NORMAL, scheduler.findFlight("A-1").getPriority());
    }

    @Test
    void historyKeepsAtMostTwoHundredEntries() {
        for (int i = 0; i < 230; i++) {
            Flight f = flight("H-" + i, Priority.NORMAL, 70, 5);
            scheduler.submit(f);
            scheduler.declareEmergency("H-" + i, EmergencyCategory.MEDICAL);
        }
        assertEquals(200, scheduler.emergencyHistory().length);
        assertEquals("H-229", scheduler.emergencyHistory()[0].getFlightId());
    }

    // ---------- fuel burn and warnings ----------

    @Test
    void holdingArrivalsBurnOnePercentEveryTwoMinutes() {
        Flight f = flight("A-1", Priority.NORMAL, 50, 5);
        scheduler.submit(f);
        scheduler.burnFuel(4);   // due (5 > 4 is false -> still en route) so nothing burns
        assertEquals(50, f.getFuelPercent());
        scheduler.burnFuel(6);   // due and an even minute
        assertEquals(49, f.getFuelPercent());
        scheduler.burnFuel(7);   // odd minute
        assertEquals(49, f.getFuelPercent());
        scheduler.burnFuel(8);
        assertEquals(48, f.getFuelPercent());
    }

    @Test
    void departuresEnRouteAndClearedFlightsDoNotBurnFuel() {
        Flight dep = departure("D-1", Priority.NORMAL, 50, 1);
        Flight early = flight("E-1", Priority.NORMAL, 50, 100);
        scheduler.submit(dep);
        scheduler.submit(early);
        scheduler.burnFuel(10);
        assertEquals(50, dep.getFuelPercent());
        assertEquals(50, early.getFuelPercent());
    }

    @Test
    void criticalFuelAutomaticallyEscalatesToAFuelEmergency() {
        Flight f = flight("A-1", Priority.NORMAL, 11, 1);
        scheduler.submit(f);
        scheduler.setClockMinutes(2);
        scheduler.burnFuel(2);   // 11 -> 10 = critical
        assertEquals(Priority.EMERGENCY, f.getPriority());
        assertEquals(EmergencyCategory.FUEL_CRITICAL, f.getEmergencyCategory());
        EmergencyRecord[] h = scheduler.emergencyHistory();
        assertEquals(1, h.length);
        assertTrue(h[0].isAutoDeclared());
        assertEquals(0, undo.historySize(), "automatic escalation is not an undoable user action");
        assertTrue(log.recent(1)[0].startsWith("AUTO-EMERGENCY: A-1"));
    }

    @Test
    void autoEscalatedFlightMovesToTheFrontOfTheHeap() {
        Flight vip = flight("V-1", Priority.VIP, 80, 1);
        Flight low = flight("L-1", Priority.NORMAL, 11, 1);
        scheduler.submit(vip);
        scheduler.submit(low);
        assertEquals("V-1", scheduler.peekNextFlight().getFlightId());
        scheduler.burnFuel(2);
        assertEquals("L-1", scheduler.peekNextFlight().getFlightId());
    }

    @Test
    void lowFuelWarningIsLoggedOnceWhenCrossingTheLine() {
        Flight f = flight("A-1", Priority.NORMAL, 21, 1);
        scheduler.submit(f);
        scheduler.burnFuel(2);   // 21 -> 20
        assertTrue(log.recent(1)[0].startsWith("FUEL WARNING: A-1"));
        int logSize = log.size();
        scheduler.burnFuel(4);   // 20 -> 19 : no new warning
        assertEquals(logSize, log.size());
        assertEquals(1, scheduler.fuelWarnings().length);
    }

    @Test
    void fuelWarningsListLowAndCriticalWaitingArrivalsOnly() {
        scheduler.submit(flight("OK-1", Priority.NORMAL, 80, 1));
        scheduler.submit(flight("LOW-1", Priority.NORMAL, 18, 1));
        scheduler.submit(flight("CRIT-1", Priority.EMERGENCY, 6, 1));
        scheduler.submit(departure("DEP-1", Priority.NORMAL, 5, 1));
        assertEquals(2, scheduler.fuelWarnings().length);
    }

    @Test
    void fuelNeverGoesBelowZero() {
        Flight f = flight("A-1", Priority.EMERGENCY, 1, 1);
        scheduler.submit(f);
        for (int t = 2; t < 20; t += 2) scheduler.burnFuel(t);
        assertEquals(0, f.getFuelPercent());
    }
}
