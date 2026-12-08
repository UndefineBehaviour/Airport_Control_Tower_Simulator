package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.Runway;
import com.airporttower.airporttower.model.RunwayMode;
import com.airporttower.airporttower.model.RunwayStatus;

import java.util.Objects;
import java.util.function.IntSupplier;

/**
 * Runway rules: closing for maintenance, temporary unavailability, and arrival/departure suitability.
 * Every change is logged and can be undone with the undo stack. Safety rule: at least one OPEN runway
 * must always accept arrivals, so an emergency can always land.
 * Time: O(r) for r runways per operation. Owner: Student 4.
 */
public class RunwayManager {
    private final Runway[] runways;
    private final EventLogger logger;
    private final UndoManager undoManager;
    private final IntSupplier clock;

    public RunwayManager(Runway[] runways, EventLogger logger, UndoManager undoManager, IntSupplier clock) {
        this.runways = Objects.requireNonNull(runways, "runways");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.undoManager = Objects.requireNonNull(undoManager, "undoManager");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Runway with this number (1-based), or IllegalArgumentException. */
    public Runway get(int number) {
        for (Runway r : runways) {
            if (r.getNumber() == number) {
                return r;
            }
        }
        throw new IllegalArgumentException("Unknown runway " + number);
    }

    public void closeForMaintenance(int number) {
        Runway r = get(number);
        requireOpen(r);
        requireArrivalRunwayRemains(r, false, r.getMode());
        final RunwayStatus prevStatus = r.getStatus();
        final int prevMinutes = r.getUnavailableMinutes();
        r.closeForMaintenance();
        log("RWY-" + number + " closed for MAINTENANCE");
        recordUndo(r, "Close RWY-" + number, () -> r.restore(prevStatus, prevMinutes));
    }

    public void closeTemporarily(int number, int minutes) {
        if (minutes <= 0 || minutes > 240) {
            throw new IllegalArgumentException("Temporary closure must be 1 to 240 minutes");
        }
        Runway r = get(number);
        requireOpen(r);
        requireArrivalRunwayRemains(r, false, r.getMode());
        final RunwayStatus prevStatus = r.getStatus();
        final int prevMinutes = r.getUnavailableMinutes();
        r.closeTemporarily(minutes);
        log("RWY-" + number + " temporarily unavailable for " + minutes + " min");
        recordUndo(r, "Close RWY-" + number, () -> r.restore(prevStatus, prevMinutes));
    }

    public void reopen(int number) {
        Runway r = get(number);
        if (r.isAvailable()) {
            throw new IllegalStateException("RWY-" + number + " is already open");
        }
        final RunwayStatus prevStatus = r.getStatus();
        final int prevMinutes = r.getUnavailableMinutes();
        r.reopen();
        log("RWY-" + number + " reopened");
        recordUndo(r, "Reopen RWY-" + number, () -> r.restore(prevStatus, prevMinutes));
    }

    public void setMode(int number, RunwayMode mode) {
        if (mode == null) {
            throw new IllegalArgumentException("Runway mode is required");
        }
        Runway r = get(number);
        if (r.getMode() == mode) {
            throw new IllegalStateException("RWY-" + number + " is already " + mode);
        }
        requireArrivalRunwayRemains(r, r.isAvailable(), mode);
        final RunwayMode prevMode = r.getMode();
        r.setMode(mode);
        log("RWY-" + number + " now accepts " + mode);
        recordUndo(r, "Set RWY-" + number + " to " + mode, () -> r.setMode(prevMode));
    }

    /** One simulated minute: temporary closures count down and reopen by themselves. */
    public void tick() {
        for (Runway r : runways) {
            if (r.tickAvailability()) {
                log("RWY-" + r.getNumber() + " reopened after its temporary closure");
            }
        }
    }

    /** Number of open runways that accept this kind of flight. */
    public int capacityFor(FlightType type) {
        int count = 0;
        for (Runway r : runways) {
            if (r.canHandle(type)) {
                count++;
            }
        }
        return count;
    }

    /** Number of open runways of any mode. */
    public int openRunways() {
        int count = 0;
        for (Runway r : runways) {
            if (r.isAvailable()) {
                count++;
            }
        }
        return count;
    }

    private void requireOpen(Runway r) {
        if (!r.isAvailable()) {
            throw new IllegalStateException("RWY-" + r.getNumber() + " is already closed (" + r.getStatus() + ")");
        }
    }

    /** After the planned change, some open runway must still accept arrivals. */
    private void requireArrivalRunwayRemains(Runway changing, boolean willBeOpen, RunwayMode willHaveMode) {
        for (Runway r : runways) {
            boolean open = r == changing ? willBeOpen : r.isAvailable();
            RunwayMode mode = r == changing ? willHaveMode : r.getMode();
            if (open && mode.accepts(FlightType.ARRIVAL)) {
                return;
            }
        }
        throw new IllegalStateException("At least one open runway must accept arrivals");
    }

    private void recordUndo(Runway r, String description, Runnable restore) {
        undoManager.record(new UndoableAction() {
            @Override
            public void undo() {
                restore.run();
                log("UNDO: " + description + " (RWY-" + r.getNumber() + " is " + r.getStatus()
                        + ", " + r.getMode() + ")");
            }

            @Override
            public String describe() {
                return description;
            }
        });
    }

    private void log(String message) {
        logger.log("T+" + clock.getAsInt() + "m | " + message);
    }
}
