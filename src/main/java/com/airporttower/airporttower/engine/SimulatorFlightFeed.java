package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.Runway;

/**
 * Radar feed backed by the real simulation: the radar shows the flights on the runways and the
 * flights waiting in the scheduler, instead of the demo flights. Rebuilt on every radar frame.
 * Implements the contract in RadarFlightFeed. Owner: Student 4.
 */
public class SimulatorFlightFeed implements RadarFlightFeed {

    private static final int MAX_BLIPS = 12;

    private final Simulator simulator;
    private RadarFlight[] blips = new RadarFlight[0];

    public SimulatorFlightFeed(Simulator simulator) {
        this.simulator = simulator;
        rebuild();
    }

    @Override
    public RadarFlight[] getActiveFlights() {
        return blips;
    }

    @Override
    public int getActiveFlightCount() {
        return blips.length;
    }

    /** The radar calls this once per frame, so the blips follow the simulation clock. */
    @Override
    public void tick(double deltaSeconds) {
        rebuild();
    }

    private void rebuild() {
        RadarFlight[] next = new RadarFlight[MAX_BLIPS];
        int count = 0;

        for (Runway runway : simulator.getRunways()) {
            Flight f = runway.getCurrentFlight();
            if (f != null && count < MAX_BLIPS) {
                boolean landing = f.getType() == FlightType.ARRIVAL;
                next[count++] = toBlip(f, landing ? "LANDING" : "TAKEOFF", landing ? 0.97 : 0.12);
            }
        }

        int clock = simulator.getClockMinutes();
        Flight[] waiting = simulator.getScheduler().waitingHeapSnapshot();
        for (int i = 0; i < waiting.length && count < MAX_BLIPS; i++) {
            Flight f = waiting[i];
            if (f.getStatus() == FlightStatus.CANCELLED || f.getStatus() == FlightStatus.COMPLETED) {
                continue;
            }
            if (f.getType() == FlightType.ARRIVAL) {
                int remaining = f.getScheduledTime() - clock;   // minutes until its slot
                double progress = Math.max(0.15, Math.min(0.90, 0.90 - remaining * 0.04));
                next[count++] = toBlip(f, remaining <= 0 ? "HOLDING" : "EN_ROUTE", progress);
            } else {
                next[count++] = toBlip(f, "HOLDING", 0.35);
            }
        }

        RadarFlight[] exact = new RadarFlight[count];
        for (int i = 0; i < count; i++) {
            exact[i] = next[i];
        }
        blips = exact;
    }

    private static RadarFlight toBlip(Flight f, String status, double progress) {
        return new RadarFlight(f.getFlightId(), f.getAirline(), codeOf(f.getOriginCity()),
                codeOf(f.getDestinationCity()), f.getPriority().name(), f.getFuelPercent(), progress, status);
    }

    /** Airport codes used by the route map (RouteService). */
    private static String codeOf(String city) {
        return switch (city) {
            case "Mumbai" -> "BOM";
            case "Delhi" -> "DEL";
            case "Bengaluru" -> "BLR";
            case "Hyderabad" -> "HYD";
            case "Kolkata" -> "CCU";
            case "Chennai" -> "MAA";
            default -> city.length() >= 3 ? city.substring(0, 3).toUpperCase() : city.toUpperCase();
        };
    }
}