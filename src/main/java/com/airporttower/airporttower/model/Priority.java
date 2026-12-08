package com.airporttower.airporttower.model;

/** Flight priority. Declared highest first, so a lower ordinal means a higher priority. */
public enum Priority {
    EMERGENCY, VIP, NORMAL, CARGO;

    public boolean isHigherThan(Priority other) {
        return this.ordinal() < other.ordinal();
    }
}
