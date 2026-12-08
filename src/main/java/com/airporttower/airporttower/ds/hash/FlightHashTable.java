package com.airporttower.airporttower.ds.hash;

import com.airporttower.airporttower.model.Flight;

/**
 * Hash table that maps a flight ID to its Flight (Module 2). Used by FlightRegistry for instant lookup.
 * Open addressing with linear probe. A removed flight leaves a marker so later searches do not stop
 * too early. The table grows when the load factor would pass 0.7.
 * put / get / remove: O(1) on average, O(n) in the worst case. Owner: Student 2.
 */
public class FlightHashTable {

    /** The two address functions from the syllabus. */
    public enum HashMethod { MODULO_DIVISION, DIGIT_EXTRACTION }

    private static final double MAX_LOAD_FACTOR = 0.7;
    private static final int DEFAULT_CAPACITY = 11;
    private static final long KEY_MODULUS = 1_000_000_007L;

    private final HashMethod method;
    private Flight[] slots;
    private boolean[] deleted;   // true = a flight was removed from this slot (marker)
    private int size;            // live flights
    private int used;            // live flights + markers: this is what the load factor counts
    private int lastProbes;      // slots examined by the most recent lookup

    public FlightHashTable() {
        this(HashMethod.MODULO_DIVISION, DEFAULT_CAPACITY);
    }

    public FlightHashTable(HashMethod method, int capacity) {
        this.method = method;
        int cap = Math.max(3, capacity);
        this.slots = new Flight[cap];
        this.deleted = new boolean[cap];
    }

    /** Adds the flight, or replaces the flight that has the same ID. */
    public void put(Flight f) {
        if (f == null) {
            throw new IllegalArgumentException("Flight must not be null");
        }
        int existing = indexOf(f.getFlightId());
        if (existing >= 0) {
            slots[existing] = f;
            return;
        }
        if (used + 1 > MAX_LOAD_FACTOR * slots.length) {
            rehash();
        }
        insertNew(f);
    }

    /** Returns the flight with this ID, or null. */
    public Flight get(String flightId) {
        int i = indexOf(flightId);
        return i < 0 ? null : slots[i];
    }

    /** Removes the flight. Returns false when it is not in the table. */
    public boolean remove(String flightId) {
        int i = indexOf(flightId);
        if (i < 0) {
            return false;
        }
        slots[i] = null;
        deleted[i] = true;   // marker: keep probing past this slot when searching
        size--;
        return true;
    }

    public int size() { return size; }

    public int capacity() { return slots.length; }

    /** All live flights, in slot order (a copy). */
    public Flight[] values() {
        Flight[] out = new Flight[size];
        int k = 0;
        for (Flight f : slots) {
            if (f != null) {
                out[k++] = f;
            }
        }
        return out;
    }

    /** Slot where the flight is stored, or -1. */
    public int slotOf(String flightId) { return indexOf(flightId); }

    /** Number of slots examined to find (or fail to find) this ID. */
    public int probesFor(String flightId) {
        indexOf(flightId);
        return lastProbes;
    }

    /** First slot the address function picks for this ID. */
    public int homeSlot(String flightId) {
        return (int) (reduce(keyOf(flightId)) % slots.length);
    }

    /** Text picture of the table for the demo. */
    public String dump() {
        StringBuilder sb = new StringBuilder();
        sb.append("Hash table: ").append(method).append(", capacity ").append(slots.length)
                .append(", flights ").append(size).append('\n');
        for (int i = 0; i < slots.length; i++) {
            sb.append(String.format("[%2d] ", i));
            if (slots[i] != null) {
                String id = slots[i].getFlightId();
                sb.append(id);
                if (homeSlot(id) != i) {
                    sb.append("   (home slot ").append(homeSlot(id)).append(", moved by linear probe)");
                }
            } else if (deleted[i]) {
                sb.append("<deleted>");
            } else {
                sb.append("<empty>");
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    // ---- internals ----

    /** Walks the probe sequence. Stops at a never-used slot, but steps over deletion markers. */
    private int indexOf(String flightId) {
        lastProbes = 0;
        if (flightId == null) {
            return -1;
        }
        int home = homeSlot(flightId);
        for (int step = 0; step < slots.length; step++) {
            int i = (home + step) % slots.length;
            lastProbes++;
            if (slots[i] == null) {
                if (!deleted[i]) {
                    return -1;
                }
            } else if (slots[i].getFlightId().equals(flightId)) {
                return i;
            }
        }
        return -1;
    }

    /** Puts a flight that is known to be absent into the first free slot of its probe sequence. */
    private void insertNew(Flight f) {
        int i = homeSlot(f.getFlightId());
        while (slots[i] != null) {
            i = (i + 1) % slots.length;
        }
        if (!deleted[i]) {
            used++;          // a marker slot is already counted in "used"
        }
        deleted[i] = false;
        slots[i] = f;
        size++;
    }

    /** Grows to the next prime above double the size and re-inserts every live flight. */
    private void rehash() {
        Flight[] old = slots;
        int newCapacity = nextPrime(old.length * 2);
        slots = new Flight[newCapacity];
        deleted = new boolean[newCapacity];
        size = 0;
        used = 0;
        for (Flight f : old) {
            if (f != null) {
                insertNew(f);
            }
        }
    }

    /** Turns the flight ID text into a number (a polynomial of its characters). */
    private static long keyOf(String id) {
        long key = 0;
        for (int i = 0; i < id.length(); i++) {
            key = (key * 31 + id.charAt(i)) % KEY_MODULUS;
        }
        return key;
    }

    /** Modulo division uses the whole key. Digit extraction keeps the digits at 10^0, 10^2, 10^4, 10^6. */
    private long reduce(long key) {
        if (method == HashMethod.MODULO_DIVISION) {
            return key;
        }
        long d0 = key % 10;
        long d2 = (key / 100) % 10;
        long d4 = (key / 10_000) % 10;
        long d6 = (key / 1_000_000) % 10;
        return d6 * 1000 + d4 * 100 + d2 * 10 + d0;
    }

    private static int nextPrime(int n) {
        int p = n;
        while (!isPrime(p)) {
            p++;
        }
        return p;
    }

    private static boolean isPrime(int n) {
        if (n < 2) {
            return false;
        }
        for (int i = 2; (long) i * i <= n; i++) {
            if (n % i == 0) {
                return false;
            }
        }
        return true;
    }
}