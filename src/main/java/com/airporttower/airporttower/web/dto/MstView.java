package com.airporttower.airporttower.web.dto;

import com.airporttower.airporttower.ds.graph.AirportGraph;
import com.airporttower.airporttower.ds.graph.AlgorithmResult;

/**
 * Result of the cheapest-network (Prim) run. spanningTree is false when the graph is disconnected; the
 * numbers are then those of a minimum spanning forest and componentOf says which network each airport is in.
 */
public record MstView(
        boolean spanningTree,
        int componentCount,
        int totalKm,
        String message,
        String[] order,
        int[] componentOf) {

    public static MstView of(AlgorithmResult result, AirportGraph graph) {
        String[] order = new String[result.getPathCount()];
        for (int i = 0; i < order.length; i++) {
            order[i] = graph.getAirport(result.getPathNode(i)).getCode();
        }
        String message = result.getStepCount() == 0 ? "" : result.getStep(result.getStepCount() - 1).getMessage();
        return new MstView(result.isSpanningTree(), result.getComponentCount(), result.getTotalCost(),
                message, order, result.getComponentOf());
    }
}
