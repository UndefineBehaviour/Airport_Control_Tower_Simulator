package com.airporttower.airporttower.model;

/** Which kind of traffic a runway accepts. */
public enum RunwayMode {
    MIXED, ARRIVALS_ONLY, DEPARTURES_ONLY;

    public boolean accepts(FlightType type) {
        switch (this) {
            case ARRIVALS_ONLY:
                return type == FlightType.ARRIVAL;
            case DEPARTURES_ONLY:
                return type == FlightType.DEPARTURE;
            default:
                return true;
        }
    }
}
