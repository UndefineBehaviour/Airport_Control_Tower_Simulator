package com.airporttower.airporttower.engine;

/**
 * Integration Contract between Student 4 (Flight Generator / Control Tower Engine)
 * and Student 5 (Radar & Route Map UI).
 * Student 4's engine implements this interface so the Radar always displays real active flights.
 */
public interface RadarFlightFeed {
    RadarFlight[] getActiveFlights();
    int getActiveFlightCount();
    void tick(double deltaSeconds); // Advances flight positions/fuel each radar frame
}