package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.Priority;

import java.util.Random;

/**
 * Creates random flights for the simulator and the demo. Arrivals land at HOME_AIRPORT and
 * departures leave from it. Emergencies are always arrivals with very low fuel.
 * Cities match the route network (Student 5). Owner: Student 2.
 */
public class FlightGenerator {

    public static final String HOME_AIRPORT = "Mumbai";
    public static final String[] CITIES = {"Mumbai", "Delhi", "Bengaluru", "Hyderabad", "Kolkata", "Chennai"};

    private static final String[] AIRLINES = {"Air India", "IndiGo", "Vistara", "SpiceJet", "Akasa Air"};
    private static final String[] CODES = {"AI", "6E", "UK", "SG", "QP"};

    private final Random random;
    private int nextNumber = 101;

    public FlightGenerator() { this.random = new Random(); }

    /** Same seed gives the same flights, which is handy for tests and demos. */
    public FlightGenerator(long seed) { this.random = new Random(seed); }

    /** One new flight scheduled 1 to 15 minutes after nowMinutes. IDs are unique per generator. */
    public Flight next(int nowMinutes) {
        int a = random.nextInt(AIRLINES.length);
        String id = CODES[a] + "-" + nextNumber++;
        FlightType type = random.nextBoolean() ? FlightType.ARRIVAL : FlightType.DEPARTURE;
        String other = randomCityExceptHome();

        Priority priority = randomPriority();
        if (type == FlightType.DEPARTURE && priority == Priority.EMERGENCY) {
            priority = Priority.NORMAL;
        }
        int fuel = priority == Priority.EMERGENCY ? 3 + random.nextInt(10) : 20 + random.nextInt(81);
        int time = nowMinutes + 1 + random.nextInt(15);

        String origin = type == FlightType.ARRIVAL ? other : HOME_AIRPORT;
        String destination = type == FlightType.ARRIVAL ? HOME_AIRPORT : other;
        return new Flight(id, AIRLINES[a], origin, destination, type, priority, fuel, time);
    }

    public Flight[] nextBatch(int count, int nowMinutes) {
        Flight[] flights = new Flight[count];
        for (int i = 0; i < count; i++) {
            flights[i] = next(nowMinutes);
        }
        return flights;
    }

    private Priority randomPriority() {
        int r = random.nextInt(100);
        if (r < 5) return Priority.EMERGENCY;
        if (r < 15) return Priority.VIP;
        if (r < 30) return Priority.CARGO;
        return Priority.NORMAL;
    }

    private String randomCityExceptHome() {
        String city;
        do {
            city = CITIES[random.nextInt(CITIES.length)];
        } while (city.equals(HOME_AIRPORT));
        return city;
    }
}