package com.airporttower.airporttower.web.dto;

/** The airport network. Airports are listed in index order; edges refer to those indexes. x and y are 0 to 1. homeCity is where this tower is. */
public record GraphView(String homeCity, Node[] airports, Edge[] edges) {

    public record Node(String code, String city, double x, double y) {
    }

    public record Edge(int from, int to, int km) {
    }
}
