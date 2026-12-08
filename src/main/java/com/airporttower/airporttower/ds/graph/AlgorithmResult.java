package com.airporttower.airporttower.ds.graph;

/**
 * Outcome of one graph algorithm run. Immutable: arrays are copied in and copied out.
 *
 * pathOrOrder holds exactly pathCount airport indices (traversal order, shortest path, or the order
 * in which Prim added airports). For the minimum spanning tree run, {@link #isSpanningTree()} tells
 * whether ONE tree reached every airport; if the network is disconnected the result is a minimum
 * spanning forest, componentCount says how many separate networks exist and componentOf gives
 * the network number of every airport.
 */
public class AlgorithmResult {
    private final int[] pathOrOrder;
    private final int totalCost;
    private final AlgorithmStep[] steps;
    private final boolean spanningTree;
    private final int componentCount;
    private final int[] componentOf;

    /** Result of BFS, DFS or Dijkstra. */
    public AlgorithmResult(int[] pathOrOrder, int pathCount, int totalCost,
                           AlgorithmStep[] steps, int stepCount) {
        this(pathOrOrder, pathCount, totalCost, steps, stepCount, false, 0, new int[0]);
    }

    /** Result of the minimum spanning tree / forest run. */
    public AlgorithmResult(int[] pathOrOrder, int pathCount, int totalCost,
                           AlgorithmStep[] steps, int stepCount,
                           boolean spanningTree, int componentCount, int[] componentOf) {
        this.pathOrOrder = java.util.Arrays.copyOf(pathOrOrder, pathCount);
        this.totalCost = totalCost;
        this.steps = java.util.Arrays.copyOf(steps, stepCount);
        this.spanningTree = spanningTree;
        this.componentCount = componentCount;
        this.componentOf = componentOf.clone();
    }

    /** A copy of the path or order, exactly getPathCount() long. */
    public int[] getPathOrOrder() { return pathOrOrder.clone(); }
    public int getPathCount() { return pathOrOrder.length; }

    /** Airport index at position i of the path or order, without copying. */
    public int getPathNode(int i) { return pathOrOrder[i]; }

    /** Total km for Dijkstra (or -1 when unreachable) and for Prim (tree or forest weight). */
    public int getTotalCost() { return totalCost; }

    /** A copy of the step array. The steps themselves are immutable. */
    public AlgorithmStep[] getSteps() { return steps.clone(); }
    public int getStepCount() { return steps.length; }

    /** One recorded step, without copying the array. */
    public AlgorithmStep getStep(int i) { return steps[i]; }

    /** MST run only: true when one tree connects every airport. */
    public boolean isSpanningTree() { return spanningTree; }

    /** MST run only: number of separate networks (1 when connected). 0 for other algorithms. */
    public int getComponentCount() { return componentCount; }

    /** MST run only: network number (0-based) for every airport. Empty for other algorithms. */
    public int[] getComponentOf() { return componentOf.clone(); }
}
