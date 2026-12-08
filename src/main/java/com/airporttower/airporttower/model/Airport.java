package com.airporttower.airporttower.model;

/** An airport in the route network with normalized (x, y) map coordinates. Owner: Part 4 / Student 5. */
public class Airport {
    private final String code;   // e.g. "DEL", "BOM"
    private final String city;   // e.g. "Delhi", "Mumbai"
    private final double x;      // X coordinate on the Route Map canvas (0.0 to 1.0 normalized)
    private final double y;      // Y coordinate on the Route Map canvas (0.0 to 1.0 normalized)

    public Airport(String code, String city) {
        this(code, city, 0.5, 0.5);
    }

    public Airport(String code, String city, double x, double y) {
        this.code = code.toUpperCase();
        this.city = city;
        this.x = x;
        this.y = y;
    }

    public String getCode() { return code; }
    public String getCity() { return city; }
    public double getX() { return x; }
    public double getY() { return y; }

    @Override
    public String toString() { return code + " (" + city + ")"; }
}
