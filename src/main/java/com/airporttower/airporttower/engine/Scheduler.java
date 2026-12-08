package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.ds.list.SinglyLinkedList;
import com.airporttower.airporttower.ds.tree.FlightBST;
import com.airporttower.airporttower.ds.tree.MaxHeap;
import com.airporttower.airporttower.model.EmergencyCategory;
import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.FuelLevel;
import com.airporttower.airporttower.model.Priority;
import com.airporttower.airporttower.model.Runway;

import java.util.Comparator;
import java.util.Objects;

/**
 * Scheduling Brain of the control tower.
 * Uses MaxHeap for priority runway dispatch and FlightBST for time-ordered schedules.
 */
public class Scheduler {

    /**
     * Heap ordering rule (ARCHITECTURE.md section 6):
     * 1. Higher Priority first (EMERGENCY > VIP > NORMAL > CARGO)
     * 2. Between two emergencies, the more urgent category first (medical > fuel > technical > security > general)
     * 3. Lower fuelPercent first
     * 4. Earlier scheduledTime first
     */
    public static final Comparator<Flight> HEAP_COMPARATOR = (a, b) -> {
        int prioCmp = Integer.compare(b.getPriority().ordinal(), a.getPriority().ordinal());
        if (prioCmp != 0) {
            return prioCmp;
        }
        if (a.getPriority() == Priority.EMERGENCY) {
            int rankCmp = Integer.compare(categoryRank(b), categoryRank(a));   // lower rank = more urgent = bigger
            if (rankCmp != 0) {
                return rankCmp;
            }
        }
        int fuelCmp = Integer.compare(b.getFuelPercent(), a.getFuelPercent());
        if (fuelCmp != 0) {
            return fuelCmp;
        }
        int timeCmp = Integer.compare(b.getScheduledTime(), a.getScheduledTime());
        if (timeCmp != 0) {
            return timeCmp;
        }
        return b.getFlightId().compareToIgnoreCase(a.getFlightId());
    };

    /** An emergency flight with no category (for example one created by the generator) ranks as GENERAL. */
    private static int categoryRank(Flight f) {
        EmergencyCategory c = f.getEmergencyCategory();
        return (c == null ? EmergencyCategory.GENERAL : c).getSeverityRank();
    }

    /** Waiting arrivals burn 1% fuel every this many minutes while they hold. */
    public static final int FUEL_BURN_INTERVAL_MINUTES = 2;
    private static final int MAX_HISTORY = 200;

    private final MaxHeap<Flight> priorityHeap;
    private final FlightBST scheduleTree;
    private final FlightRegistry registry;
    private final EventLogger logger;
    private final UndoManager undoManager;
    private final SinglyLinkedList<EmergencyRecord> emergencyHistory = new SinglyLinkedList<>();
    private int clockMinutes;

    /** Standalone constructor with internal registry, logger, and undo manager. */
    public Scheduler() {
        this(new FlightRegistry(), new EventLogger(), new UndoManager());
    }

    /** Integrated constructor sharing registry, event logger, and undo stack with other modules. */
    public Scheduler(FlightRegistry registry, EventLogger logger, UndoManager undoManager) {
        this.priorityHeap = new MaxHeap<>(HEAP_COMPARATOR);
        this.scheduleTree = new FlightBST();
        this.registry = Objects.requireNonNull(registry, "registry");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.undoManager = Objects.requireNonNull(undoManager, "undoManager");
    }

    /**
     * Submits a flight into both the priority MaxHeap and the time-ordered FlightBST.
     * Time: O(log n).
     */
    public void submit(Flight f) {
        if (f == null) {
            throw new IllegalArgumentException("Flight cannot be null");
        }
        if (f.getStatus() == FlightStatus.CANCELLED || f.getStatus() == FlightStatus.COMPLETED) {
            return;
        }
        if (f.getStatus() == FlightStatus.SCHEDULED) {
            f.setStatus(FlightStatus.WAITING);
        }
        if (registry.find(f.getFlightId()) == null) {
            registry.add(f);
        }
        if (!priorityHeap.contains(f)) {
            priorityHeap.insert(f);
        } else {
            priorityHeap.update(f);
        }
        scheduleTree.insert(f);
        logger.log("SUBMIT: " + f.getFlightId() + " (" + f.getType() + ", " + f.getPriority()
                + ", fuel " + f.getFuelPercent() + "%, T+" + f.getScheduledTime() + "m)");
    }

    /**
     * Pops and returns the highest-priority waiting flight for a free runway.
     * Skips cancelled or already completed flights. Time: O(log n).
     */
    public Flight nextForRunway() {
        while (!priorityHeap.isEmpty()) {
            Flight next = priorityHeap.deleteMax();
            if (next.getStatus() == FlightStatus.CANCELLED || next.getStatus() == FlightStatus.COMPLETED) {
                scheduleTree.delete(next.getFlightId());
                continue;
            }
            next.setStatus(FlightStatus.CLEARED);
            scheduleTree.delete(next.getFlightId());
            return next;
        }
        return null;
    }

    /**
     * Pops the highest-priority flight that this runway may take right now: the runway must accept the flight's
     * type, and the flight must be due (scheduled time reached) unless it is an emergency. Flights skipped on the
     * way go back into the heap. Cancelled or completed flights are dropped. Time: O(k log n) for k skipped flights.
     */
    public Flight nextForRunway(Runway runway, int clockMinutes) {
        if (runway == null) {
            throw new IllegalArgumentException("Runway must not be null");
        }
        Flight[] skipped = new Flight[priorityHeap.size()];
        int skippedCount = 0;
        Flight chosen = null;
        while (!priorityHeap.isEmpty()) {
            Flight f = priorityHeap.deleteMax();
            if (f.getStatus() == FlightStatus.CANCELLED || f.getStatus() == FlightStatus.COMPLETED) {
                scheduleTree.delete(f.getFlightId());
                continue;
            }
            if (isDue(f, clockMinutes) && runway.canHandle(f.getType())) {
                chosen = f;
                break;
            }
            skipped[skippedCount++] = f;
        }
        for (int i = 0; i < skippedCount; i++) {
            priorityHeap.insert(skipped[i]);
        }
        if (chosen != null) {
            chosen.setStatus(FlightStatus.CLEARED);
            scheduleTree.delete(chosen.getFlightId());
        }
        return chosen;
    }

    /** A flight is due when its scheduled time has come. Emergencies are always due. */
    public static boolean isDue(Flight f, int clockMinutes) {
        return f.getPriority() == Priority.EMERGENCY || f.getScheduledTime() <= clockMinutes;
    }

    /** The simulator tells the scheduler what time it is, so history entries carry the right minute. */
    public void setClockMinutes(int clockMinutes) {
        this.clockMinutes = clockMinutes;
    }

    /** Declares a general emergency (the original button). */
    public void declareEmergency(String flightId) {
        declareEmergency(flightId, EmergencyCategory.GENERAL);
    }

    /**
     * Escalates a flight to EMERGENCY priority with a reason and updates its place in the MaxHeap.
     * Only flights that can still be rescheduled qualify: completed, cancelled and already-cleared flights are refused,
     * and fuel emergencies apply to arrivals only. Records an undo action and an emergency-history entry. Time: O(n).
     */
    public void declareEmergency(String flightId, EmergencyCategory category) {
        if (flightId == null || flightId.isBlank()) {
            throw new IllegalArgumentException("Flight ID is required");
        }
        if (category == null) {
            throw new IllegalArgumentException("Emergency category is required");
        }
        Flight flight = findFlight(flightId);
        if (flight == null) {
            throw new IllegalArgumentException("Flight not found: " + flightId.trim().toUpperCase());
        }
        if (flight.getStatus() == FlightStatus.COMPLETED || flight.getStatus() == FlightStatus.CANCELLED) {
            throw new IllegalStateException("Flight " + flight.getFlightId() + " is already " + flight.getStatus());
        }
        if (flight.getStatus() == FlightStatus.CLEARED) {
            throw new IllegalStateException("Flight " + flight.getFlightId()
                    + " is already cleared for a runway and can no longer be rescheduled");
        }
        if (category.isArrivalOnly() && flight.getType() != FlightType.ARRIVAL) {
            throw new IllegalArgumentException(category.getLabel() + " emergencies apply to arriving flights only");
        }
        applyEmergency(flight, category, false);
    }

    private void applyEmergency(Flight flight, EmergencyCategory category, boolean auto) {
        final Priority previousPriority = flight.getPriority();
        final int previousFuel = flight.getFuelPercent();
        final EmergencyCategory previousCategory = flight.getEmergencyCategory();

        flight.setPriority(Priority.EMERGENCY);
        flight.setEmergencyCategory(category);
        if (category == EmergencyCategory.FUEL_CRITICAL) {
            flight.setFuelPercent(Math.min(flight.getFuelPercent(), 8));
        } else if (category == EmergencyCategory.GENERAL && flight.getFuelPercent() > 15) {
            flight.setFuelPercent(12);
        }

        if (priorityHeap.contains(flight)) {
            priorityHeap.update(flight);
        } else if (flight.getStatus() == FlightStatus.WAITING || flight.getStatus() == FlightStatus.SCHEDULED) {
            flight.setStatus(FlightStatus.WAITING);
            priorityHeap.insert(flight);
        }

        final EmergencyRecord record = new EmergencyRecord(clockMinutes, flight.getFlightId(), category, auto,
                previousPriority, flight.getFuelPercent());
        emergencyHistory.addFirst(record);
        if (emergencyHistory.size() > MAX_HISTORY) {
            emergencyHistory.removeLast();
        }

        if (!auto) {
            undoManager.record(new UndoableAction() {
                @Override
                public void undo() {
                    flight.setPriority(previousPriority);
                    flight.setFuelPercent(previousFuel);
                    flight.setEmergencyCategory(previousCategory);
                    if (priorityHeap.contains(flight)) {
                        priorityHeap.update(flight);
                    }
                    record.markReverted();
                    logger.log("UNDO EMERGENCY: " + flight.getFlightId() + " restored to " + previousPriority);
                }

                @Override
                public String describe() {
                    return "Emergency on " + flight.getFlightId();
                }
            });
            logger.log("EMERGENCY DECLARED: " + flight.getFlightId() + " elevated from "
                    + previousPriority + " to EMERGENCY (fuel " + flight.getFuelPercent() + "%) ["
                    + category.getLabel() + "]");
        } else {
            logger.log("AUTO-EMERGENCY: " + flight.getFlightId() + " fuel critical at "
                    + flight.getFuelPercent() + "%, elevated from " + previousPriority + " to EMERGENCY");
        }
    }

    /**
     * Fuel burn for arrivals that are holding (scheduled time passed, still waiting for a runway). Every
     * FUEL_BURN_INTERVAL_MINUTES they lose 1%. Crossing the low-fuel line logs a warning; reaching the critical line
     * automatically escalates a non-emergency flight to a FUEL_CRITICAL emergency (not undoable). Time: O(n log n).
     */
    public void burnFuel(int clockMinutes) {
        if (clockMinutes % FUEL_BURN_INTERVAL_MINUTES != 0) {
            return;
        }
        Flight[] waiting = waitingHeapSnapshot();
        for (Flight f : waiting) {
            boolean holding = f.getType() == FlightType.ARRIVAL && f.getStatus() == FlightStatus.WAITING
                    && f.getScheduledTime() <= clockMinutes;
            if (!holding || f.getFuelPercent() <= 0) {
                continue;
            }
            FuelLevel before = FuelLevel.of(f.getFuelPercent());
            f.setFuelPercent(f.getFuelPercent() - 1);
            FuelLevel after = FuelLevel.of(f.getFuelPercent());
            priorityHeap.update(f);
            if (before == FuelLevel.NORMAL && after == FuelLevel.LOW) {
                logger.log("FUEL WARNING: " + f.getFlightId() + " is holding with " + f.getFuelPercent() + "% fuel");
            }
            if (after == FuelLevel.CRITICAL && f.getPriority() != Priority.EMERGENCY) {
                applyEmergency(f, EmergencyCategory.FUEL_CRITICAL, true);
            }
        }
    }

    /** Waiting arrivals whose fuel is low or critical, for the warning panel. Time: O(n). */
    public Flight[] fuelWarnings() {
        Flight[] waiting = waitingHeapSnapshot();
        Flight[] out = new Flight[waiting.length];
        int n = 0;
        for (Flight f : waiting) {
            if (f.getType() == FlightType.ARRIVAL && f.getStatus() == FlightStatus.WAITING
                    && FuelLevel.of(f.getFuelPercent()) != FuelLevel.NORMAL) {
                out[n++] = f;
            }
        }
        return java.util.Arrays.copyOf(out, n);
    }

    /** Emergency history, newest first. Time: O(n). */
    public EmergencyRecord[] emergencyHistory() {
        return emergencyHistory.toArray(new EmergencyRecord[emergencyHistory.size()]);
    }

    /** Number of emergencies of this category that were not undone. Time: O(n). */
    public int emergencyCount(EmergencyCategory category) {
        int count = 0;
        for (EmergencyRecord r : emergencyHistory()) {
            if (!r.isReverted() && r.getCategory() == category) {
                count++;
            }
        }
        return count;
    }

    /** Returns all scheduled waiting flights in chronological order via BST inorder traversal. Time: O(n). */
    public Flight[] scheduleInTimeOrder() {
        return scheduleTree.inorder();
    }

    /** Returns BST preorder traversal (Root -> Left -> Right). Time: O(n). */
    public Flight[] schedulePreorder() {
        return scheduleTree.preorder();
    }

    /** Returns BST postorder traversal (Left -> Right -> Root). Time: O(n). */
    public Flight[] schedulePostorder() {
        return scheduleTree.postorder();
    }

    /** Returns the earliest scheduled waiting flight from the BST. Time: O(h). */
    public Flight getEarliestFlight() {
        return scheduleTree.smallest();
    }

    /** Returns the latest scheduled waiting flight from the BST. Time: O(h). */
    public Flight getLatestFlight() {
        return scheduleTree.largest();
    }

    /** Returns the number of flights currently in the BST schedule. Time: O(1). */
    public int getScheduledCount() {
        return scheduleTree.count();
    }

    /** Returns the number of flights waiting in the MaxHeap. Time: O(1). */
    public int getWaitingCount() {
        return priorityHeap.size();
    }

    /** Peeks at the next flight to be cleared without removing it. Time: O(1). */
    public Flight peekNextFlight() {
        return priorityHeap.peek();
    }

    /** Returns a copy of the flights currently waiting in the MaxHeap. Time: O(n). */
    public Flight[] waitingHeapSnapshot() {
        Flight[] arr = new Flight[priorityHeap.size()];
        return priorityHeap.toArray(arr);
    }

    /** Finds a flight by ID from registry or BST. Time: O(1) avg via hash registry, O(n) fallback. */
    public Flight findFlight(String flightId) {
        if (flightId == null) {
            return null;
        }
        String normalized = flightId.trim().toUpperCase();
        Flight f = registry.find(normalized);
        if (f != null) {
            return f;
        }
        return scheduleTree.searchById(normalized);
    }
}
