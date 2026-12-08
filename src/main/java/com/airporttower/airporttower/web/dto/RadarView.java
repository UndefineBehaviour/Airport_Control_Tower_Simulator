package com.airporttower.airporttower.web.dto;

import com.airporttower.airporttower.engine.FlightTelemetry;

/** The flights that are on the radar right now, plus the home airport and the city marks. */
public record RadarView(int clockMinutes, String homeCity, FlightTelemetry[] flights, RadarMark[] marks) {
}
