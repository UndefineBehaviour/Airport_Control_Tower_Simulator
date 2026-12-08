package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.Flight;
import com.airporttower.airporttower.model.FlightType;
import com.airporttower.airporttower.model.Priority;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FlightGeneratorTest {

    @Test
    void sameSeedGivesTheSameFlights() {
        Flight[] a = new FlightGenerator(42).nextBatch(300, 100);
        Flight[] b = new FlightGenerator(42).nextBatch(300, 100);
        for (int i = 0; i < a.length; i++) {
            assertEquals(a[i].toString(), b[i].toString());
        }
    }

    @Test
    void generatedFlightsAreValidAndUnique() {
        Flight[] flights = new FlightGenerator(42).nextBatch(300, 100);
        FlightRegistry unique = new FlightRegistry();
        for (Flight f : flights) {
            String homeEnd = f.getType() == FlightType.ARRIVAL ? f.getDestinationCity() : f.getOriginCity();
            assertEquals(FlightGenerator.HOME_AIRPORT, homeEnd);
            assertTrue(!f.getOriginCity().equals(f.getDestinationCity()));
            assertTrue(f.getFuelPercent() >= 0 && f.getFuelPercent() <= 100);
            assertTrue(f.getScheduledTime() >= 101 && f.getScheduledTime() <= 115);
            if (f.getPriority() == Priority.EMERGENCY) {
                assertEquals(FlightType.ARRIVAL, f.getType());
                assertTrue(f.getFuelPercent() < 15);
            }
            unique.add(f);   // throws if an ID repeats
        }
        assertEquals(300, unique.size());
    }
}
