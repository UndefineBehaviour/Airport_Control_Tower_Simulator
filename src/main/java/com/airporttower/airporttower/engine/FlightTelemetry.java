package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.FuelLevel;
import com.airporttower.airporttower.model.Priority;

/**
 * Everything the tracker shows for one flight. Altitude, speed, heading and radar position are SIMULATED from the
 * flight's phase and the clock. radarX and radarY are in -1..1 with the home airport at (0, 0), y pointing down.
 * etaMinute is the predicted landing (arrivals) or departure (departures) minute; delay is the delay so far.
 */
public record FlightTelemetry(
        String flightId, String airline, String origin, String destination,
        FlightType type, Priority priority, FlightStatus status,
        FlightPhase phase, String emergencyCategory,
        int altitudeFt, int groundSpeedKt, int headingDeg,
        int fuelPercent, FuelLevel fuelLevel,
        int scheduledTime, int etaMinute, int minutesToEta,
        int delayMinutes, int predictedDelayMinutes, int runwayNumber,
        double radarX, double radarY, boolean onRadar) {
}
