package com.airporttower.airporttower.engine;

/** One reading of the tower, taken every simulated minute for the charts. */
public record AnalyticsSample(int minute, int waiting, int completed, int cancelled, int emergencies,
                              int busyRunways, int busyGates, double averageDelay) {
}
