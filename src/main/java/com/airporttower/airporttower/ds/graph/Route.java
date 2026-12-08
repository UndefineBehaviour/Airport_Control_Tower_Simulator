package com.airporttower.airporttower.ds.graph;

/** A path between airports and its total distance in km. Owner: Part 4. */
public class Route {
    private final String[] path;    // city names in order
    private final int totalKm;

    public Route(String[] path, int totalKm) {
        this.path = path;
        this.totalKm = totalKm;
    }

    public String[] getPath() { return path; }
    public int getTotalKm() { return totalKm; }
}
