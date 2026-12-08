package com.airporttower.airporttower.web.dto;

/** Numbers for the statistics panel (built from TowerStats). */
public record StatsView(
        int totalFlights,
        int waiting,
        int completed,
        int cancelled,
        int emergencies,
        double averageDelay,
        int busyRunways,
        int runways,
        int busyGates,
        int gates,
        int undoSteps,
        double runwayUtilisation,
        double gateOccupancy) {
}
