package com.airporttower.airporttower.web.dto;

/** Everything the dashboard needs for one redraw. alerts are short non-blocking messages (closures, fuel, emergencies). */
public record SimulationState(
        int clockMinutes,
        boolean autoRun,
        RunwayView[] runways,
        GateView[] gates,
        FlightView[] waiting,
        String nextFlightId,
        StatsView stats,
        String[] recentLogs,
        String[] alerts,
        boolean canUndo,
        String undoDescription) {
}
