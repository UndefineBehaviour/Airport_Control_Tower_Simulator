package com.airporttower.airporttower.ds.graph;

import com.airporttower.airporttower.model.Airport;

/**
 * Airport network stored as an adjacency matrix (Module 6). Airports are nodes, routes are
 * undirected edges weighted by distance in km. A weight of 0 means "no route".
 *
 * Encapsulation rules: the matrix never leaves this class. {@link #getAdjMatrix()} hands out a
 * copy, and the only ways to change the network are addAirport, addRoute and removeRoute.
 *
 * addRoute / removeRoute / getDistance: O(1) after the airport lookup. findAirportIndex: O(n).
 * getAdjMatrix: O(n^2) because it copies. Owner: Student 5.
 */
public class AirportGraph {
    private final int maxAirports;
    private final Airport[] airports;
    private final int[][] adjMatrix;
    private int airportCount;

    public AirportGraph(int maxAirports) {
        if (maxAirports <= 0) {
            throw new IllegalArgumentException("A graph needs room for at least one airport");
        }
        this.maxAirports = maxAirports;
        this.airports = new Airport[maxAirports];
        this.adjMatrix = new int[maxAirports][maxAirports];
        this.airportCount = 0;
    }

    /** Adds a new airport node. Returns false when the graph is full or the code already exists. */
    public boolean addAirport(Airport airport) {
        if (airport == null) {
            throw new IllegalArgumentException("Airport must not be null");
        }
        if (airportCount >= maxAirports) {
            return false;
        }
        if (findAirportIndex(airport.getCode()) != -1) {
            return false;
        }
        airports[airportCount] = airport;
        airportCount++;
        return true;
    }

    /** Index of the airport with this 3-letter code (case-insensitive linear search), or -1. */
    public int findAirportIndex(String code) {
        if (code == null) return -1;
        String target = code.trim().toUpperCase();
        for (int i = 0; i < airportCount; i++) {
            if (airports[i].getCode().equals(target)) {
                return i;
            }
        }
        return -1;
    }

    /** Adds an undirected weighted route in km. Returns false for unknown airports, loops or distance <= 0. */
    public boolean addRoute(String fromCode, String toCode, int distanceKm) {
        int u = findAirportIndex(fromCode);
        int v = findAirportIndex(toCode);
        if (u == -1 || v == -1 || u == v || distanceKm <= 0) {
            return false;
        }
        adjMatrix[u][v] = distanceKm;
        adjMatrix[v][u] = distanceKm;
        return true;
    }

    /** Removes a route (for example when airspace closes). Returns false for unknown airports. */
    public boolean removeRoute(String fromCode, String toCode) {
        int u = findAirportIndex(fromCode);
        int v = findAirportIndex(toCode);
        if (u == -1 || v == -1) {
            return false;
        }
        adjMatrix[u][v] = 0;
        adjMatrix[v][u] = 0;
        return true;
    }

    /** True when index refers to an airport that exists in this graph. */
    public boolean isValidIndex(int index) {
        return index >= 0 && index < airportCount;
    }

    /** Route distance in km between two airports, or 0 when there is no direct route. */
    public int getDistance(int u, int v) {
        requireValidIndex(u);
        requireValidIndex(v);
        return adjMatrix[u][v];
    }

    /** Airport at this index, or null when the index is outside 0..count-1. Airport is immutable. */
    public Airport getAirport(int index) {
        if (!isValidIndex(index)) return null;
        return airports[index];
    }

    public int getAirportCount() {
        return airportCount;
    }

    public int getMaxAirports() {
        return maxAirports;
    }

    /** A copy of the matrix (airportCount x airportCount). Changing the copy never changes the graph. */
    public int[][] getAdjMatrix() {
        int[][] copy = new int[airportCount][airportCount];
        for (int i = 0; i < airportCount; i++) {
            System.arraycopy(adjMatrix[i], 0, copy[i], 0, airportCount);
        }
        return copy;
    }

    /** Prints the matrix to the console for debugging. */
    public void printMatrix() {
        System.out.print("      ");
        for (int i = 0; i < airportCount; i++) {
            System.out.printf("%-6s", airports[i].getCode());
        }
        System.out.println();

        for (int i = 0; i < airportCount; i++) {
            System.out.printf("%-6s", airports[i].getCode());
            for (int j = 0; j < airportCount; j++) {
                System.out.printf("%-6d", adjMatrix[i][j]);
            }
            System.out.println();
        }
    }

    private void requireValidIndex(int index) {
        if (!isValidIndex(index)) {
            throw new IllegalArgumentException(
                    "Airport index " + index + " is outside 0.." + (airportCount - 1));
        }
    }
}
