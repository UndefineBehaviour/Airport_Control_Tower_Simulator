package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.ds.queue.CircularQueue;

/**
 * Keeps the last CAPACITY readings in our CircularQueue (the oldest reading is dropped when it is full) and
 * counts how many minutes each runway and gate was busy. record: O(n) in the number of flights. Owner: Student 1.
 */
public class AnalyticsRecorder {
    public static final int CAPACITY = 60;

    private final CircularQueue<AnalyticsSample> samples = new CircularQueue<>(CAPACITY);
    private final int[] runwayBusyMinutes;
    private final int[] gateBusyMinutes;
    private int recordedMinutes;

    public AnalyticsRecorder(int runwayCount, int gateCount) {
        this.runwayBusyMinutes = new int[runwayCount];
        this.gateBusyMinutes = new int[gateCount];
    }

    /** Called once at the end of every tick. */
    public void record(Simulator sim) {
        TowerStats s = TowerStats.of(sim);
        if (samples.isFull()) {
            samples.dequeue();
        }
        samples.enqueue(new AnalyticsSample(sim.getClockMinutes(), s.getWaiting(), s.getCompleted(), s.getCancelled(),
                s.getEmergencies(), s.getBusyRunways(), s.getBusyGates(), s.getAverageDelay()));

        for (int i = 0; i < runwayBusyMinutes.length; i++) {
            if (!sim.getRunways()[i].isFree()) {
                runwayBusyMinutes[i]++;
            }
        }
        for (int i = 0; i < gateBusyMinutes.length; i++) {
            if (!sim.getGates()[i].isFree()) {
                gateBusyMinutes[i]++;
            }
        }
        recordedMinutes++;
    }

    /** The stored readings, oldest first. */
    public AnalyticsSample[] samples() {
        AnalyticsSample[] out = new AnalyticsSample[samples.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = samples.get(i);
        }
        return out;
    }

    public int getRecordedMinutes() { return recordedMinutes; }

    /** Share of recorded minutes that runway index (0-based) was busy, 0.0 to 1.0. */
    public double runwayUtilisation(int index) {
        return recordedMinutes == 0 ? 0 : (double) runwayBusyMinutes[index] / recordedMinutes;
    }

    public double gateUtilisation(int index) {
        return recordedMinutes == 0 ? 0 : (double) gateBusyMinutes[index] / recordedMinutes;
    }

    /** Average over all runways. */
    public double overallRunwayUtilisation() {
        return average(runwayBusyMinutes);
    }

    public double overallGateUtilisation() {
        return average(gateBusyMinutes);
    }

    private double average(int[] busy) {
        if (recordedMinutes == 0 || busy.length == 0) {
            return 0;
        }
        long sum = 0;
        for (int b : busy) {
            sum += b;
        }
        return (double) sum / ((double) busy.length * recordedMinutes);
    }
}
