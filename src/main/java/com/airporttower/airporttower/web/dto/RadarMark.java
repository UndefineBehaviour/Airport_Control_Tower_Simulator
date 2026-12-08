package com.airporttower.airporttower.web.dto;

/** A city label on the radar rim: x, y is the unit direction from the home airport (y points down). */
public record RadarMark(String code, String city, double x, double y) {
}
