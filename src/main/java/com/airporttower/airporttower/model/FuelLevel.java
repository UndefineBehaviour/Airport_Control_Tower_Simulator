package com.airporttower.airporttower.model;

/** Fuel warning bands used for the fuel-critical alerts. */
public enum FuelLevel {
    NORMAL, LOW, CRITICAL;

    public static final int LOW_THRESHOLD = 20;
    public static final int CRITICAL_THRESHOLD = 10;

    public static FuelLevel of(int fuelPercent) {
        if (fuelPercent <= CRITICAL_THRESHOLD) return CRITICAL;
        if (fuelPercent <= LOW_THRESHOLD) return LOW;
        return NORMAL;
    }
}
