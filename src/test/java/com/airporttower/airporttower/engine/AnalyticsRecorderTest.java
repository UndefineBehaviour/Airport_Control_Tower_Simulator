package com.airporttower.airporttower.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AnalyticsRecorderTest {

    @Test
    void startsEmpty() {
        AnalyticsRecorder r = new AnalyticsRecorder(2, 4);
        assertEquals(0, r.samples().length);
        assertEquals(0.0, r.overallRunwayUtilisation(), 1e-9);
        assertEquals(0.0, r.overallGateUtilisation(), 1e-9);
        assertEquals(0.0, r.runwayUtilisation(0), 1e-9);
    }

    @Test
    void keepsOnlyTheLastSixtyReadingsOldestFirst() {
        Simulator sim = new Simulator(2, 4);
        for (int t = 0; t < 100; t++) sim.tick();
        AnalyticsSample[] s = sim.getAnalytics().samples();
        assertEquals(AnalyticsRecorder.CAPACITY, s.length);
        assertEquals(41, s[0].minute());
        assertEquals(100, s[s.length - 1].minute());
        for (int i = 1; i < s.length; i++) {
            assertEquals(s[i - 1].minute() + 1, s[i].minute());
        }
        assertEquals(100, sim.getAnalytics().getRecordedMinutes(), "utilisation counts every minute, not just the last 60");
    }

    @Test
    void readingsAreConsistent() {
        Simulator sim = new Simulator(2, 4);
        for (int t = 0; t < 80; t++) {
            sim.tick();
            AnalyticsSample s = sim.getAnalytics().samples()[sim.getAnalytics().samples().length - 1];
            assertTrue(s.busyRunways() >= 0 && s.busyRunways() <= 2);
            assertTrue(s.busyGates() >= 0 && s.busyGates() <= 4);
            assertTrue(s.waiting() >= 0 && s.completed() >= 0 && s.cancelled() >= 0);
            assertTrue(s.averageDelay() >= 0);
            assertEquals(t + 1, s.minute());
        }
        AnalyticsRecorder a = sim.getAnalytics();
        for (int i = 0; i < 2; i++) {
            assertTrue(a.runwayUtilisation(i) >= 0 && a.runwayUtilisation(i) <= 1);
        }
        assertTrue(a.overallRunwayUtilisation() > 0, "runways were used");
        assertTrue(a.overallGateUtilisation() >= 0 && a.overallGateUtilisation() <= 1);
    }

    @Test
    void completedFlightsOnlyGoUp() {
        Simulator sim = new Simulator(2, 4);
        int last = 0;
        for (int t = 0; t < 60; t++) {
            sim.tick();
            AnalyticsSample[] s = sim.getAnalytics().samples();
            int now = s[s.length - 1].completed();
            assertTrue(now >= last);
            last = now;
        }
        assertTrue(last > 0);
    }

    @Test
    void aClosedRunwayShowsZeroUtilisation() {
        Simulator sim = new Simulator(2, 4);
        sim.getRunwayManager().closeForMaintenance(2);
        for (int t = 0; t < 60; t++) sim.tick();
        assertEquals(0.0, sim.getAnalytics().runwayUtilisation(1), 1e-9);
        assertTrue(sim.getAnalytics().runwayUtilisation(0) > 0);
    }
}
