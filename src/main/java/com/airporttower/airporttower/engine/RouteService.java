package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.model.Airport;
import com.airporttower.airporttower.ds.graph.AirportGraph;
import com.airporttower.airporttower.ds.graph.AlgorithmResult;
import com.airporttower.airporttower.ds.graph.GraphAlgorithms;

public class RouteService {
    private final AirportGraph graph;
    private RadarFlightFeed flightFeed;

    public RouteService() {
        this.graph = new AirportGraph(12);
        loadDefaultNetwork();
        this.flightFeed = new DefaultCorridorFlightFeed();
    }

    public RouteService(AirportGraph customGraph) {
        this.graph = customGraph;
        this.flightFeed = new DefaultCorridorFlightFeed();
    }

    // Allows Student 4's live flight controller to plug directly into the Radar
    public void setFlightFeed(RadarFlightFeed feed) {
        if (feed != null) {
            this.flightFeed = feed;
        }
    }

    public RadarFlightFeed getFlightFeed() {
        return flightFeed;
    }

    public AirportGraph getGraph() {
        return graph;
    }

    private void loadDefaultNetwork() {
        graph.addAirport(new Airport("DEL", "Delhi",     0.42, 0.20));
        graph.addAirport(new Airport("BOM", "Mumbai",    0.25, 0.55));
        graph.addAirport(new Airport("BLR", "Bengaluru", 0.42, 0.80));
        graph.addAirport(new Airport("HYD", "Hyderabad", 0.48, 0.62));
        graph.addAirport(new Airport("CCU", "Kolkata",   0.78, 0.45));
        graph.addAirport(new Airport("MAA", "Chennai",   0.52, 0.82));

        graph.addRoute("DEL", "BOM", 1150);
        graph.addRoute("DEL", "HYD", 1260);
        graph.addRoute("DEL", "CCU", 1300);
        graph.addRoute("BOM", "HYD", 620);
        graph.addRoute("BOM", "BLR", 840);
        graph.addRoute("HYD", "BLR", 500);
        graph.addRoute("HYD", "MAA", 520);
        graph.addRoute("BLR", "MAA", 290);
        graph.addRoute("CCU", "HYD", 1180);
        graph.addRoute("CCU", "MAA", 1360);
    }

    // 1. Reachable Cities (BFS or DFS)
    public AlgorithmResult getReachableCitiesBFS(String startCode) {
        int idx = graph.findAirportIndex(startCode);
        if (idx == -1) return null;
        return GraphAlgorithms.runBFS(graph, idx);
    }

    public AlgorithmResult getReachableCitiesDFS(String startCode) {
        int idx = graph.findAirportIndex(startCode);
        if (idx == -1) return null;
        return GraphAlgorithms.runDFS(graph, idx);
    }

    // 2. Shortest Route (Dijkstra)
    public AlgorithmResult getShortestRoute(String fromCode, String toCode) {
        int u = graph.findAirportIndex(fromCode);
        int v = graph.findAirportIndex(toCode);
        if (u == -1 || v == -1) return null;
        return GraphAlgorithms.runDijkstra(graph, u, v);
    }

    // 3. Cheapest Connected Network (Prim's MST)
    public AlgorithmResult getCheapestNetwork(String startCode) {
        int idx = graph.findAirportIndex(startCode);
        if (idx == -1) return null;
        return GraphAlgorithms.runPrimMST(graph, idx);
    }

    // Built-in realistic corridor flights (used until Student 4 attaches live tower queue)
    private static class DefaultCorridorFlightFeed implements RadarFlightFeed {
        private final RadarFlight[] flights;

        DefaultCorridorFlightFeed() {
            flights = new RadarFlight[] {
                new RadarFlight("AI-101", "Air India",  "DEL", "BOM", "EMERGENCY", 18, 0.72, "LANDING"),
                new RadarFlight("6E-405", "IndiGo",     "HYD", "MAA", "NORMAL",    65, 0.35, "EN_ROUTE"),
                new RadarFlight("UK-812", "Vistara",    "DEL", "CCU", "VIP",       54, 0.50, "EN_ROUTE"),
                new RadarFlight("SG-219", "SpiceJet",   "BOM", "BLR", "CARGO",     48, 0.20, "EN_ROUTE"),
                new RadarFlight("AI-509", "Air India",  "CCU", "HYD", "NORMAL",    80, 0.85, "HOLDING"),
                new RadarFlight("6E-902", "IndiGo",     "BLR", "MAA", "NORMAL",    90, 0.15, "TAKEOFF")
            };
        }

        @Override
        public RadarFlight[] getActiveFlights() {
            return flights;
        }

        @Override
        public int getActiveFlightCount() {
            return flights.length;
        }

        @Override
        public void tick(double deltaSeconds) {
            for (int i = 0; i < flights.length; i++) {
                RadarFlight f = flights[i];
                double next = f.getProgress() + (deltaSeconds * 0.04);
                if (next > 1.0) {
                    next = 0.0; // Loop route for continuous radar demo
                }
                f.setProgress(next);
            }
        }
    }
}