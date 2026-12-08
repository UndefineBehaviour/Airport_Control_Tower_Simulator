package com.airporttower.airporttower.ds.tree;

import com.airporttower.airporttower.engine.Scheduler;
import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.Priority;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.airporttower.airporttower.TestFlights.flight;
import static org.junit.jupiter.api.Assertions.*;

class MaxHeapTest {

    private MaxHeap<Flight> heap;

    @BeforeEach
    void setUp() {
        heap = new MaxHeap<>(Scheduler.HEAP_COMPARATOR);
    }

    @Test
    void priorityOrderingEmergencyVipNormalCargo() {
        heap.insert(flight("C-1", Priority.CARGO, 50, 5));
        heap.insert(flight("N-1", Priority.NORMAL, 50, 5));
        heap.insert(flight("V-1", Priority.VIP, 50, 5));
        heap.insert(flight("E-1", Priority.EMERGENCY, 50, 5));
        assertEquals("E-1", heap.deleteMax().getFlightId());
        assertEquals("V-1", heap.deleteMax().getFlightId());
        assertEquals("N-1", heap.deleteMax().getFlightId());
        assertEquals("C-1", heap.deleteMax().getFlightId());
        assertTrue(heap.isEmpty());
    }

    @Test
    void sameStatusLowerFuelWinsThenEarlierTime() {
        heap.insert(flight("A-1", Priority.NORMAL, 60, 15));
        heap.insert(flight("B-1", Priority.NORMAL, 25, 20));
        heap.insert(flight("C-1", Priority.NORMAL, 25, 10));
        assertEquals("C-1", heap.deleteMax().getFlightId());   // fuel 25, earlier time
        assertEquals("B-1", heap.deleteMax().getFlightId());   // fuel 25, later time
        assertEquals("A-1", heap.deleteMax().getFlightId());   // fuel 60
    }

    @Test
    void emergencyUpdateBubblesToTheRoot() {
        Flight vip = flight("V-1", Priority.VIP, 80, 12);
        Flight cargo = flight("C-1", Priority.CARGO, 50, 5);
        heap.insert(vip);
        heap.insert(cargo);
        heap.insert(flight("N-1", Priority.NORMAL, 60, 15));
        assertEquals("V-1", heap.peek().getFlightId());

        cargo.setPriority(Priority.EMERGENCY);
        cargo.setFuelPercent(8);
        heap.update(cargo);
        assertEquals("C-1", heap.peek().getFlightId());
        assertEquals(3, heap.size());
    }

    @Test
    void emptyHeapBehaviour() {
        assertTrue(heap.isEmpty());
        assertEquals(0, heap.size());
        assertNull(heap.peek());
        assertThrows(IllegalStateException.class, () -> heap.deleteMax());
        assertFalse(heap.delete(flight("X-1", 1)));
        assertFalse(heap.contains(flight("X-1", 1)));
    }

    @Test
    void invalidInputsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new MaxHeap<Flight>(null));
        assertThrows(IllegalArgumentException.class, () -> heap.insert(null));
        assertThrows(IllegalArgumentException.class, () -> heap.update(null));
        assertFalse(heap.delete(null));
    }

    @Test
    void deleteSpecificItemKeepsHeapOrder() {
        Flight a = flight("A-1", Priority.NORMAL, 60, 15);
        Flight b = flight("B-1", Priority.VIP, 80, 12);
        Flight c = flight("C-1", Priority.CARGO, 50, 5);
        heap.insert(a);
        heap.insert(b);
        heap.insert(c);
        assertTrue(heap.delete(a));
        assertEquals(2, heap.size());
        assertFalse(heap.contains(a));
        assertEquals("B-1", heap.deleteMax().getFlightId());
        assertEquals("C-1", heap.deleteMax().getFlightId());
        assertFalse(heap.delete(a), "deleting twice returns false");
    }

    @Test
    void updateOfAFlightThatIsNotInTheHeapDoesNothing() {
        heap.update(flight("GHOST-1", 1));
        assertTrue(heap.isEmpty());
    }

    @Test
    void growsPastDefaultCapacityAndDrainsInSortedOrder() {
        // 100 flights, fuel 1..100: the heap must hand them out lowest fuel first
        for (int i = 100; i >= 1; i--) {
            heap.insert(flight("F-" + i, Priority.NORMAL, i, 10));
        }
        assertEquals(100, heap.size());
        int previousFuel = 0;
        while (!heap.isEmpty()) {
            Flight f = heap.deleteMax();
            assertTrue(f.getFuelPercent() > previousFuel, "heap returned flights out of order");
            previousFuel = f.getFuelPercent();
        }
    }

    @Test
    void toArrayCopiesOnlyWhatFits() {
        heap.insert(flight("A-1", 1));
        heap.insert(flight("B-1", 2));
        Flight[] target = new Flight[1];
        heap.toArray(target);
        assertNotNull(target[0]);
        assertEquals(2, heap.size());
    }

    @Test
    void departuresAndArrivalsShareOneOrdering() {
        heap.insert(new Flight("D-1", "T", "Mumbai", "Delhi", FlightType.DEPARTURE, Priority.VIP, 70, 5));
        heap.insert(new Flight("A-1", "T", "Delhi", "Mumbai", FlightType.ARRIVAL, Priority.EMERGENCY, 9, 9));
        assertEquals("A-1", heap.peek().getFlightId());
    }
}
