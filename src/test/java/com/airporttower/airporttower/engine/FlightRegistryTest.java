package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.ds.sorting.SortAlgorithm;
import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.Priority;
import com.airporttower.airporttower.model.SortField;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.airporttower.airporttower.TestFlights.flight;
import static com.airporttower.airporttower.TestFlights.ids;
import static org.junit.jupiter.api.Assertions.*;

class FlightRegistryTest {

    private FlightRegistry r;

    private static Flight make(String id, String airline, Priority p, int fuel, int time, int delay) {
        Flight f = new Flight(id, airline, "Delhi", "Mumbai", FlightType.ARRIVAL, p, fuel, time);
        f.setDelayMinutes(delay);
        return f;
    }

    @BeforeEach
    void setUp() {
        r = new FlightRegistry();
        r.add(make("AI-101", "Air India", Priority.NORMAL, 60, 30, 5));
        r.add(make("6E-202", "IndiGo", Priority.EMERGENCY, 8, 10, 0));
        r.add(make("UK-303", "Vistara", Priority.VIP, 70, 20, 15));
        r.add(make("SG-404", "SpiceJet", Priority.NORMAL, 30, 10, 40));
    }

    @Test
    void duplicateIdIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> r.add(flight("AI-101", 1)));
        assertEquals(4, r.size());
    }

    @Test
    void blankOrNullFlightIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> r.add(null));
        assertThrows(IllegalArgumentException.class, () -> r.add(flight("  ", 1)));
    }

    @Test
    void findIgnoresCaseAndSpaces() {
        assertNotNull(r.find(" ai-101 "));
        assertNull(r.find("ZZ-999"));
        assertNull(r.find(null));
    }

    @Test
    void everySortAlgorithmGivesTheSameOrderForEveryField() {
        for (SortAlgorithm algo : SortAlgorithm.values()) {
            assertEquals("6E-202,SG-404,UK-303,AI-101", ids(r.allSortedBy(SortField.TIME, algo)), algo + " TIME");
            assertEquals("SG-404,UK-303,AI-101,6E-202", ids(r.allSortedBy(SortField.DELAY, algo)), algo + " DELAY");
            assertEquals("6E-202,UK-303,SG-404,AI-101", ids(r.allSortedBy(SortField.PRIORITY, algo)), algo + " PRIORITY");
        }
        assertEquals(4, r.allSortedBy(SortField.TIME).length);
    }

    @Test
    void binarySearchByTime() {
        assertEquals("UK-303", r.searchByTime(20).getFlightId());
        assertNull(r.searchByTime(21));
    }

    @Test
    void linearSearchByAirline() {
        assertNotNull(r.findFirstByAirline("indigo"));
        assertNull(r.findFirstByAirline("Nobody"));
    }

    @Test
    void cancelWorksOnceAndNotOnCompletedFlights() {
        assertTrue(r.cancel("AI-101"));
        assertEquals(FlightStatus.CANCELLED, r.find("AI-101").getStatus());
        assertFalse(r.cancel("AI-101"));
        assertFalse(r.cancel("NOPE-1"));

        r.find("UK-303").setStatus(FlightStatus.COMPLETED);
        assertFalse(r.cancel("UK-303"));
    }

    @Test
    void removeDeletesCompletely() {
        assertTrue(r.remove("SG-404"));
        assertEquals(3, r.size());
        assertNull(r.find("SG-404"));
        assertFalse(r.remove("SG-404"));
    }

    @Test
    void allReturnsACopyOfTheFlightList() {
        Flight[] all = r.all();
        all[0] = null;
        assertEquals(4, r.all().length);
        for (Flight f : r.all()) assertNotNull(f);
    }

    @Test
    void lookupDescriptionsWork() {
        assertNotNull(r.describeLookup("6E-202"));
        assertNotNull(r.describeLookup("NOPE-1"));
        assertTrue(r.dumpHashTable().contains("Hash table"));
    }
}
