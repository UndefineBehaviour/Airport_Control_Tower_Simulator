package com.airporttower.airporttower;

import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.Priority;

/** Small factory methods so every test builds flights the same way. */
public final class TestFlights {
    private TestFlights() {
    }

    /** NORMAL arrival, fuel 80. */
    public static Flight flight(String id, int time) {
        return new Flight(id, "Test Air", "Delhi", "Mumbai", FlightType.ARRIVAL, Priority.NORMAL, 80, time);
    }

    public static Flight flight(String id, Priority priority, int fuel, int time) {
        return new Flight(id, "Test Air", "Delhi", "Mumbai", FlightType.ARRIVAL, priority, fuel, time);
    }

    public static Flight departure(String id, Priority priority, int fuel, int time) {
        return new Flight(id, "Test Air", "Mumbai", "Delhi", FlightType.DEPARTURE, priority, fuel, time);
    }

    /** Comma separated flight IDs, handy for comparing an order in one assert. */
    public static String ids(Flight[] flights) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < flights.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(flights[i].getFlightId());
        }
        return sb.toString();
    }
}
