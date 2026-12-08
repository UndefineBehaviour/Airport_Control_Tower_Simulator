package com.airporttower.airporttower.web.dto;

/** Body of POST /api/flights, the add-flight form. Numbers are Integer so a missing field can be reported. */
public record NewFlightRequest(String flightId, String airline, String origin, String destination,
                               String type, String priority, Integer fuelPercent, Integer scheduledTime) {
}
