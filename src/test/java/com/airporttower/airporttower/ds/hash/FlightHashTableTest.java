package com.airporttower.airporttower.ds.hash;

import com.airporttower.airporttower.model.Flight;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.airporttower.airporttower.TestFlights.flight;
import static org.junit.jupiter.api.Assertions.*;

class FlightHashTableTest {

    /** Finds three IDs whose first (home) slot is the same, to force collisions. */
    private static String[] collidingIds(FlightHashTable table) {
        String[] same = new String[3];
        int found = 0;
        int target = table.homeSlot("X-0");
        for (int i = 0; found < 3 && i < 5000; i++) {
            String id = "X-" + i;
            if (table.homeSlot(id) == target) {
                same[found++] = id;
            }
        }
        assertEquals(3, found, "could not find three colliding IDs");
        return same;
    }

    @Test
    @DisplayName("colliding flights are all found; later ones are moved by linear probe")
    void collisionsResolvedByLinearProbe() {
        for (FlightHashTable.HashMethod method : FlightHashTable.HashMethod.values()) {
            FlightHashTable t = new FlightHashTable(method, 11);
            String[] same = collidingIds(t);
            t.put(flight(same[0], 10));
            t.put(flight(same[1], 20));
            t.put(flight(same[2], 30));
            assertNotNull(t.get(same[0]));
            assertNotNull(t.get(same[1]));
            assertNotNull(t.get(same[2]));
            assertEquals(t.homeSlot(same[0]), t.slotOf(same[0]));
            assertTrue(t.slotOf(same[1]) != t.homeSlot(same[1]), method + ": 2nd flight must be probed away");
            assertTrue(t.probesFor(same[2]) >= 3, method + ": 3rd flight needs at least 3 probes");
        }
    }

    @Test
    @DisplayName("deleting leaves a marker so flights behind it are still found")
    void deletionKeepsLaterFlightsReachable() {
        for (FlightHashTable.HashMethod method : FlightHashTable.HashMethod.values()) {
            FlightHashTable t = new FlightHashTable(method, 11);
            String[] same = collidingIds(t);
            t.put(flight(same[0], 10));
            t.put(flight(same[1], 20));
            t.put(flight(same[2], 30));

            assertTrue(t.remove(same[0]));
            assertNull(t.get(same[0]));
            assertNotNull(t.get(same[2]), method + ": flight behind the marker must still be found");
            assertEquals(2, t.size());
            assertTrue(t.dump().contains("<deleted>"));

            t.put(flight(same[0], 11));
            assertEquals(3, t.size());
            assertNotNull(t.get(same[0]));
        }
    }

    @Test
    @DisplayName("removing an unknown or null ID returns false and changes nothing")
    void removeAbsent() {
        FlightHashTable t = new FlightHashTable();
        t.put(flight("AI-1", 1));
        assertFalse(t.remove("NOPE-1"));
        assertFalse(t.remove(null));
        assertEquals(1, t.size());
    }

    @Test
    @DisplayName("duplicate ID replaces the flight and keeps the size")
    void duplicateIdReplaces() {
        FlightHashTable t = new FlightHashTable();
        t.put(flight("AI-1", 10));
        t.put(flight("AI-1", 99));
        assertEquals(1, t.size());
        assertEquals(99, t.get("AI-1").getScheduledTime());
    }

    @Test
    @DisplayName("table grows to a larger prime and keeps every flight; load factor stays <= 0.7")
    void resizingKeepsEverything() {
        for (FlightHashTable.HashMethod method : FlightHashTable.HashMethod.values()) {
            FlightHashTable t = new FlightHashTable(method, 11);
            int start = t.capacity();
            for (int i = 0; i < 60; i++) {
                t.put(flight("F-" + i, i));
            }
            for (int i = 0; i < 60; i++) {
                assertNotNull(t.get("F-" + i), "lost F-" + i);
            }
            assertTrue(t.capacity() > start);
            assertEquals(60, t.size());
            assertTrue(t.size() <= 0.7 * t.capacity(), "load factor passed 0.7");
            assertEquals(60, t.values().length);
            assertTrue(isPrime(t.capacity()), "capacity " + t.capacity() + " should be prime after a rehash");
        }
    }

    @Test
    @DisplayName("lookups of missing or null IDs return null; null flight is rejected")
    void invalidInputs() {
        FlightHashTable t = new FlightHashTable();
        assertNull(t.get("ZZ-999"));
        assertNull(t.get(null));
        assertEquals(-1, t.slotOf("ZZ-999"));
        assertThrows(IllegalArgumentException.class, () -> t.put(null));
    }

    @Test
    @DisplayName("tiny requested capacity is raised to a safe minimum")
    void minimumCapacity() {
        FlightHashTable t = new FlightHashTable(FlightHashTable.HashMethod.MODULO_DIVISION, 0);
        assertTrue(t.capacity() >= 3);
        t.put(flight("A-1", 1));
        assertNotNull(t.get("A-1"));
    }

    @Test
    @DisplayName("repeated add and remove never fills the table with markers")
    void markersDoNotBreakLookups() {
        FlightHashTable t = new FlightHashTable();
        for (int round = 0; round < 200; round++) {
            t.put(flight("R-" + round, round));
            assertTrue(t.remove("R-" + round));
        }
        assertEquals(0, t.size());
        assertNull(t.get("R-5"));
        t.put(flight("LAST-1", 1));
        assertNotNull(t.get("LAST-1"));
    }

    private static boolean isPrime(int n) {
        if (n < 2) return false;
        for (int i = 2; (long) i * i <= n; i++) {
            if (n % i == 0) return false;
        }
        return true;
    }
}
