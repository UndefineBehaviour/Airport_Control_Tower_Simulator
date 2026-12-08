package com.airporttower.airporttower.engine;

/** Builders for simulators with a fixed seed. */
final class EngineTestSupport {
    private EngineTestSupport() {
    }

    /** Simulator with a fixed random seed and NO seeded initial traffic, clock at 0. */
    static Simulator emptySim(long seed, int runways, int gates) {
        FlightRegistry registry = new FlightRegistry();
        EventLogger logger = new EventLogger();
        UndoManager undo = new UndoManager();
        Scheduler scheduler = new Scheduler(registry, logger, undo);
        return new Simulator(scheduler, registry, new FlightGenerator(seed), logger, undo, runways, gates);
    }
}
