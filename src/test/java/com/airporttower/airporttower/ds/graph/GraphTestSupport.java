package com.airporttower.airporttower.ds.graph;

import com.airporttower.airporttower.model.Airport;

/** Builds the six-city network used by the tests. Indexes: DEL 0, BOM 1, BLR 2, HYD 3, CCU 4, MAA 5. */
final class GraphTestSupport {
    private GraphTestSupport() {
    }

    static AirportGraph indiaNetwork() {
        AirportGraph g = new AirportGraph(10);
        g.addAirport(new Airport("DEL", "Delhi", 0.42, 0.20));
        g.addAirport(new Airport("BOM", "Mumbai", 0.25, 0.55));
        g.addAirport(new Airport("BLR", "Bengaluru", 0.42, 0.80));
        g.addAirport(new Airport("HYD", "Hyderabad", 0.48, 0.62));
        g.addAirport(new Airport("CCU", "Kolkata", 0.78, 0.45));
        g.addAirport(new Airport("MAA", "Chennai", 0.52, 0.82));
        g.addRoute("DEL", "BOM", 1150);
        g.addRoute("DEL", "HYD", 1260);
        g.addRoute("DEL", "CCU", 1300);
        g.addRoute("BOM", "HYD", 620);
        g.addRoute("BOM", "BLR", 840);
        g.addRoute("HYD", "BLR", 500);
        g.addRoute("HYD", "MAA", 520);
        g.addRoute("BLR", "MAA", 290);
        g.addRoute("CCU", "HYD", 1180);
        g.addRoute("CCU", "MAA", 1360);
        return g;
    }

    /** Two separate networks: A-B (100 km) and C-D (50 km). Indexes A 0, B 1, C 2, D 3. */
    static AirportGraph twoIslands() {
        AirportGraph g = new AirportGraph(6);
        g.addAirport(new Airport("AAA", "Alpha"));
        g.addAirport(new Airport("BBB", "Bravo"));
        g.addAirport(new Airport("CCC", "Charlie"));
        g.addAirport(new Airport("DDD", "Delta"));
        g.addRoute("AAA", "BBB", 100);
        g.addRoute("CCC", "DDD", 50);
        return g;
    }

    static AirportGraph single() {
        AirportGraph g = new AirportGraph(3);
        g.addAirport(new Airport("ONE", "Only"));
        return g;
    }
}
