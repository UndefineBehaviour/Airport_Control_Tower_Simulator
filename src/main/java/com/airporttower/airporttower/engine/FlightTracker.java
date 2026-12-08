package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.ds.graph.AirportGraph;
import com.airporttower.airporttower.model.Airport;
import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightStatus;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.FuelLevel;
import com.airporttower.airporttower.model.Priority;

/**
 * Turns a Flight into simulated telemetry for the radar and the flight panel. No randomness: the same flight at the
 * same minute always gives the same numbers. The radar is centred on the home airport; a flight sits on the bearing
 * of its other city (taken from the route map coordinates) and moves in as its scheduled time approaches.
 * The flight itself is found with the hash table in FlightRegistry. Time: O(1) per flight, plus O(w) for its slot.
 * Owner: Student 5.
 */
public class FlightTracker {
    /** Minutes of travel visible on the radar before landing or after take-off. */
    public static final int RADAR_WINDOW_MINUTES = 45;

    private final AirportGraph graph;
    private final String homeCity;

    public FlightTracker(AirportGraph graph, String homeCity) {
        this.graph = graph;
        this.homeCity = homeCity;
    }

    public FlightTelemetry track(Flight f, int clock, SchedulePlan plan) {
        FlightPhase phase = phaseOf(f, clock);
        PlannedSlot slot = plan == null ? null : plan.slotFor(f.getFlightId());
        boolean arrival = f.getType() == FlightType.ARRIVAL;
        boolean emergency = f.getPriority() == Priority.EMERGENCY;
        int minsToScheduled = Math.max(0, f.getScheduledTime() - clock);

        // bearing from the home airport to the other city
        String otherCity = arrival ? f.getOriginCity() : f.getDestinationCity();
        double[] dir = directionTo(otherCity);

        double radius = 0;
        double x = 0;
        double y = 0;
        int altitude = 0;
        int speed = 0;
        int heading = compass(arrival ? -dir[0] : dir[0], arrival ? -dir[1] : dir[1]);
        boolean onRadar = true;

        switch (phase) {
            case EN_ROUTE:
                radius = 0.12 + 0.83 * Math.min(1.0, minsToScheduled / (double) RADAR_WINDOW_MINUTES);
                altitude = Math.min(36000, roundTo100(5000 + minsToScheduled * 700));
                speed = minsToScheduled > 25 ? 450 : 300;
                break;
            case HOLDING: {
                int stack = Math.abs(f.getFlightId().hashCode()) % 5;
                double angle = Math.toRadians((Math.abs(f.getFlightId().hashCode()) % 360) + clock * 20.0);
                radius = 0.10 + 0.015 * stack;
                x = radius * Math.cos(angle);
                y = radius * Math.sin(angle);
                altitude = 3000 + 1000 * stack;
                speed = 210;
                heading = (int) ((Math.toDegrees(angle) + 90) % 360);
                break;
            }
            case LANDING:
                radius = 0.02;
                speed = 130;
                break;
            case TAKEOFF:
                radius = 0.03;
                speed = 150;
                break;
            case CLIMBING: {
                int since = Math.max(0, clock - Math.max(0, f.getCompletedAtMinute()));
                radius = 0.06 + 0.9 * Math.min(1.0, since / (double) RADAR_WINDOW_MINUTES);
                altitude = Math.min(36000, roundTo100(1500 + since * 900));
                speed = 300 + Math.min(150, since * 10);
                break;
            }
            default:
                onRadar = false;   // on the ground at a gate, boarding, departed, cancelled
                break;
        }
        if (phase != FlightPhase.HOLDING) {
            x = radius * dir[0];
            y = radius * dir[1];
        }

        int eta = etaOf(f, clock, slot);
        int delayNow = f.getStatus() == FlightStatus.WAITING || f.getStatus() == FlightStatus.SCHEDULED
                ? (emergency ? 0 : Math.max(0, clock - f.getScheduledTime()))
                : f.getDelayMinutes();
        int predicted = slot != null && !slot.current() ? slot.predictedDelay() : delayNow;
        int runway = slot == null ? 0 : slot.runwayNumber();

        return new FlightTelemetry(f.getFlightId(), f.getAirline(), f.getOriginCity(), f.getDestinationCity(),
                f.getType(), f.getPriority(), f.getStatus(), phase,
                f.getEmergencyCategory() == null ? null : f.getEmergencyCategory().getLabel(),
                altitude, speed, heading, f.getFuelPercent(), FuelLevel.of(f.getFuelPercent()),
                f.getScheduledTime(), eta, Math.max(0, eta - clock), delayNow, predicted, runway,
                round3(x), round3(y), onRadar);
    }

    public FlightPhase phaseOf(Flight f, int clock) {
        boolean arrival = f.getType() == FlightType.ARRIVAL;
        switch (f.getStatus()) {
            case CANCELLED:
                return FlightPhase.CANCELLED;
            case CLEARED:
                return arrival ? FlightPhase.LANDING : FlightPhase.TAKEOFF;
            case COMPLETED:
                if (arrival) {
                    return FlightPhase.LANDED;
                }
                int since = clock - Math.max(0, f.getCompletedAtMinute());
                return since >= RADAR_WINDOW_MINUTES ? FlightPhase.DEPARTED : FlightPhase.CLIMBING;
            default:
                boolean early = clock < f.getScheduledTime() && f.getPriority() != Priority.EMERGENCY;
                if (arrival) {
                    return early ? FlightPhase.EN_ROUTE : FlightPhase.HOLDING;
                }
                return early ? FlightPhase.BOARDING : FlightPhase.HOLDING_POINT;
        }
    }

    private int etaOf(Flight f, int clock, PlannedSlot slot) {
        switch (f.getStatus()) {
            case CLEARED:
                return clock;
            case COMPLETED:
                return f.getCompletedAtMinute() >= 0 ? f.getCompletedAtMinute() : clock;
            case CANCELLED:
                return f.getScheduledTime();
            default:
                return slot != null && slot.runwayNumber() != 0 ? slot.startMinute()
                        : Math.max(f.getScheduledTime(), clock + 1);
        }
    }

    /** Unit vector from the home airport towards a city on the route map; a fixed fallback if the city is unknown. */
    private double[] directionTo(String city) {
        Airport home = find(homeCity);
        Airport other = find(city);
        if (home == null || other == null) {
            double angle = Math.toRadians(Math.abs(String.valueOf(city).hashCode()) % 360);
            return new double[]{Math.cos(angle), Math.sin(angle)};
        }
        double dx = other.getX() - home.getX();
        double dy = other.getY() - home.getY();
        double len = Math.sqrt(dx * dx + dy * dy);
        if (len == 0) {
            return new double[]{0, -1};
        }
        return new double[]{dx / len, dy / len};
    }

    private Airport find(String city) {
        if (city == null) {
            return null;
        }
        for (int i = 0; i < graph.getAirportCount(); i++) {
            Airport a = graph.getAirport(i);
            if (a.getCity().equalsIgnoreCase(city.trim())) {
                return a;
            }
        }
        return null;
    }

    /** Compass heading in degrees (0 = north, clockwise) of a vector whose y axis points down. */
    private static int compass(double vx, double vy) {
        return (int) ((Math.toDegrees(Math.atan2(vx, -vy)) + 360) % 360);
    }

    private static int roundTo100(int v) { return (v / 100) * 100; }

    private static double round3(double v) { return Math.round(v * 1000.0) / 1000.0; }
}
