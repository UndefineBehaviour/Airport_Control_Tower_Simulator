package com.airporttower.airporttower.web.dto;

/**
 * One run of BFS, DFS, Dijkstra or Prim with every recorded step, so the screen can animate it.
 * path is in airport codes. For Prim, spanningTree is false when the graph is disconnected.
 */
public record RouteRunView(String algorithm, String from, String to, boolean found, int totalKm, String message,
                           String[] path, boolean spanningTree, int componentCount, Step[] steps) {

    /** One moment of the run. current, from and to are airport indexes (-1 for none). edges are index pairs. */
    public record Step(String message, int current, int from, int to, boolean[] visited, int[][] edges) {
    }
}
