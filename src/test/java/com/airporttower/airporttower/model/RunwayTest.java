package com.airporttower.airporttower.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RunwayTest {

    @Test
    void newRunwayIsOpenFreeAndMixed() {
        Runway r = new Runway(1);
        assertTrue(r.isFree());
        assertTrue(r.isAvailable());
        assertEquals(RunwayStatus.OPEN, r.getStatus());
        assertEquals(RunwayMode.MIXED, r.getMode());
        assertTrue(r.canHandle(FlightType.ARRIVAL));
        assertTrue(r.canHandle(FlightType.DEPARTURE));
    }

    @Test
    void modesFilterTheTrafficTheRunwayAccepts() {
        Runway r = new Runway(1);
        r.setMode(RunwayMode.ARRIVALS_ONLY);
        assertTrue(r.canHandle(FlightType.ARRIVAL));
        assertFalse(r.canHandle(FlightType.DEPARTURE));
        r.setMode(RunwayMode.DEPARTURES_ONLY);
        assertFalse(r.canHandle(FlightType.ARRIVAL));
        assertTrue(r.canHandle(FlightType.DEPARTURE));
        assertThrows(IllegalArgumentException.class, () -> r.setMode(null));
    }

    @Test
    void closedRunwaysAcceptNothing() {
        Runway r = new Runway(1);
        r.closeForMaintenance();
        assertFalse(r.isAvailable());
        assertFalse(r.canHandle(FlightType.ARRIVAL));
        assertEquals(RunwayStatus.MAINTENANCE, r.getStatus());
        r.reopen();
        assertTrue(r.canHandle(FlightType.ARRIVAL));
    }

    @Test
    void temporaryClosureCountsDownAndReopensByItself() {
        Runway r = new Runway(1);
        r.closeTemporarily(3);
        assertEquals(RunwayStatus.TEMPORARILY_UNAVAILABLE, r.getStatus());
        assertFalse(r.tickAvailability());
        assertEquals(2, r.getUnavailableMinutes());
        assertFalse(r.tickAvailability());
        assertTrue(r.tickAvailability(), "third minute ends the closure");
        assertTrue(r.isAvailable());
        assertEquals(0, r.getUnavailableMinutes());
        assertFalse(r.tickAvailability(), "an open runway has nothing to count down");
    }

    @Test
    void maintenanceClosureDoesNotCountDown() {
        Runway r = new Runway(1);
        r.closeForMaintenance();
        for (int i = 0; i < 100; i++) assertFalse(r.tickAvailability());
        assertEquals(RunwayStatus.MAINTENANCE, r.getStatus());
    }

    @Test
    void temporaryClosureNeedsAtLeastOneMinute() {
        Runway r = new Runway(1);
        assertThrows(IllegalArgumentException.class, () -> r.closeTemporarily(0));
        assertThrows(IllegalArgumentException.class, () -> r.closeTemporarily(-5));
        assertTrue(r.isAvailable());
    }

    @Test
    void closingABusyRunwayKeepsItsFlight() {
        Runway r = new Runway(1);
        Flight f = new Flight("A-1", "T", "Delhi", "Mumbai", FlightType.ARRIVAL, Priority.NORMAL, 50, 1);
        r.assign(f);
        r.closeForMaintenance();
        assertFalse(r.isFree());
        assertSame(f, r.getCurrentFlight());
    }

    @Test
    void emergencyCategoriesAreRankedAndFuelIsArrivalOnly() {
        assertTrue(EmergencyCategory.MEDICAL.getSeverityRank() < EmergencyCategory.FUEL_CRITICAL.getSeverityRank());
        assertTrue(EmergencyCategory.FUEL_CRITICAL.getSeverityRank() < EmergencyCategory.TECHNICAL.getSeverityRank());
        assertTrue(EmergencyCategory.TECHNICAL.getSeverityRank() < EmergencyCategory.SECURITY.getSeverityRank());
        assertTrue(EmergencyCategory.SECURITY.getSeverityRank() < EmergencyCategory.GENERAL.getSeverityRank());
        assertTrue(EmergencyCategory.FUEL_CRITICAL.isArrivalOnly());
        assertFalse(EmergencyCategory.MEDICAL.isArrivalOnly());
    }

    @Test
    void fuelLevelBands() {
        assertEquals(FuelLevel.NORMAL, FuelLevel.of(21));
        assertEquals(FuelLevel.LOW, FuelLevel.of(20));
        assertEquals(FuelLevel.LOW, FuelLevel.of(11));
        assertEquals(FuelLevel.CRITICAL, FuelLevel.of(10));
        assertEquals(FuelLevel.CRITICAL, FuelLevel.of(0));
    }
}
