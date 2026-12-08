package com.airporttower.airporttower.ds.graph;

/**
 * One recorded moment of a graph algorithm, used to animate it. Immutable: the constructor copies
 * the arrays it is given and the getters return copies.
 */
public class AlgorithmStep {
    private final int currentNode;
    private final int fromNode;
    private final int toNode;
    private final boolean[] visitedSnapshot;
    private final boolean[][] highlightedEdgesSnapshot;
    private final String message;

    public AlgorithmStep(int currentNode, int fromNode, int toNode,
                         boolean[] visited, boolean[][] highlightedEdges, String message) {
        this.currentNode = currentNode;
        this.fromNode = fromNode;
        this.toNode = toNode;
        this.message = message;

        this.visitedSnapshot = visited.clone();

        int n = highlightedEdges.length;
        this.highlightedEdgesSnapshot = new boolean[n][];
        for (int i = 0; i < n; i++) {
            this.highlightedEdgesSnapshot[i] = highlightedEdges[i].clone();
        }
    }

    public int getCurrentNode() { return currentNode; }
    public int getFromNode() { return fromNode; }
    public int getToNode() { return toNode; }
    public String getMessage() { return message; }

    /** A copy of the visited flags. */
    public boolean[] getVisitedSnapshot() { return visitedSnapshot.clone(); }

    /** A copy of the highlighted-edge matrix. */
    public boolean[][] getHighlightedEdgesSnapshot() {
        boolean[][] copy = new boolean[highlightedEdgesSnapshot.length][];
        for (int i = 0; i < copy.length; i++) {
            copy[i] = highlightedEdgesSnapshot[i].clone();
        }
        return copy;
    }
}
