package com.airporttower.airporttower.ds.graph;

import com.airporttower.airporttower.model.Airport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AirportGraphTest {

    @Test
    void routesAreUndirectedAndStoredSymmetrically() {
        AirportGraph g = GraphTestSupport.indiaNetwork();
        int del = g.findAirportIndex("DEL");
        int bom = g.findAirportIndex("BOM");
        assertEquals(1150, g.getDistance(del, bom));
        assertEquals(1150, g.getDistance(bom, del));
        assertEquals(0, g.getDistance(g.findAirportIndex("BLR"), del));
    }

    @Test
    void getAdjMatrixReturnsACopyNotTheInternalMatrix() {
        AirportGraph g = GraphTestSupport.indiaNetwork();
        int[][] copy = g.getAdjMatrix();
        copy[0][1] = 7;
        copy[1][0] = 7;
        copy[2][3] = 12345;
        assertEquals(1150, g.getDistance(0, 1), "writing to the copy must not change the graph");
        assertEquals(500, g.getDistance(2, 3));
        assertNotSame(g.getAdjMatrix(), g.getAdjMatrix());
    }

    @Test
    void matrixCopyHasOneRowAndColumnPerAirport() {
        AirportGraph g = GraphTestSupport.indiaNetwork();
        int[][] m = g.getAdjMatrix();
        assertEquals(6, m.length);
        assertEquals(6, m[0].length);
    }

    @Test
    void getDistanceRejectsInvalidIndexes() {
        AirportGraph g = GraphTestSupport.indiaNetwork();
        assertThrows(IllegalArgumentException.class, () -> g.getDistance(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> g.getDistance(0, 6));
        assertThrows(IllegalArgumentException.class, () -> g.getDistance(9, 9));
    }

    @Test
    void getAirportReturnsNullOutsideTheRange() {
        AirportGraph g = GraphTestSupport.indiaNetwork();
        assertNull(g.getAirport(-1));
        assertNull(g.getAirport(6));
        assertEquals("DEL", g.getAirport(0).getCode());
    }

    @Test
    void addAirportRefusesDuplicatesAndOverflow() {
        AirportGraph g = new AirportGraph(2);
        assertTrue(g.addAirport(new Airport("AAA", "A")));
        assertFalse(g.addAirport(new Airport("aaa", "A again")), "codes are case-insensitive");
        assertTrue(g.addAirport(new Airport("BBB", "B")));
        assertFalse(g.addAirport(new Airport("CCC", "C")), "graph is full");
        assertEquals(2, g.getAirportCount());
        assertThrows(IllegalArgumentException.class, () -> g.addAirport(null));
    }

    @Test
    void constructorRejectsNonPositiveSize() {
        assertThrows(IllegalArgumentException.class, () -> new AirportGraph(0));
        assertThrows(IllegalArgumentException.class, () -> new AirportGraph(-3));
    }

    @Test
    void addRouteRejectsBadInput() {
        AirportGraph g = GraphTestSupport.indiaNetwork();
        assertFalse(g.addRoute("DEL", "XXX", 100));
        assertFalse(g.addRoute("DEL", "DEL", 100), "no loops");
        assertFalse(g.addRoute("DEL", "BLR", 0));
        assertFalse(g.addRoute("DEL", "BLR", -5));
        assertFalse(g.addRoute(null, "BLR", 10));
        assertEquals(0, g.getDistance(0, 2));
    }

    @Test
    void removeRouteClearsBothDirections() {
        AirportGraph g = GraphTestSupport.indiaNetwork();
        assertTrue(g.removeRoute("del", "bom"));
        assertEquals(0, g.getDistance(0, 1));
        assertEquals(0, g.getDistance(1, 0));
        assertFalse(g.removeRoute("DEL", "XXX"));
    }

    @Test
    void findAirportIndexIgnoresCaseAndSpacesAndHandlesNull() {
        AirportGraph g = GraphTestSupport.indiaNetwork();
        assertEquals(3, g.findAirportIndex(" hyd "));
        assertEquals(-1, g.findAirportIndex("ZZZ"));
        assertEquals(-1, g.findAirportIndex(null));
    }

    @Test
    void algorithmResultDoesNotExposeItsArrays() {
        AirportGraph g = GraphTestSupport.indiaNetwork();
        AlgorithmResult r = GraphAlgorithms.runBFS(g, 0);
        int[] order = r.getPathOrOrder();
        int first = order[0];
        order[0] = 99;
        assertEquals(first, r.getPathOrOrder()[0], "changing the returned array must not change the result");
        assertNotSame(r.getPathOrOrder(), r.getPathOrOrder());

        AlgorithmStep[] steps = r.getSteps();
        steps[0] = null;
        assertNotNull(r.getSteps()[0]);
        assertNotNull(r.getStep(0));
    }

    @Test
    void algorithmResultCopiesItsInputArrays() {
        int[] path = {0, 1, 2};
        AlgorithmStep[] steps = new AlgorithmStep[1];
        steps[0] = new AlgorithmStep(0, -1, -1, new boolean[1], new boolean[1][1], "x");
        AlgorithmResult r = new AlgorithmResult(path, 2, 5, steps, 1);
        path[0] = 42;
        steps[0] = null;
        assertEquals(0, r.getPathNode(0));
        assertEquals(2, r.getPathCount(), "only pathCount items are kept");
        assertEquals(2, r.getPathOrOrder().length);
        assertNotNull(r.getStep(0));
    }

    @Test
    void algorithmStepSnapshotsAreIndependentCopies() {
        boolean[] visited = {true, false};
        boolean[][] edges = {{false, true}, {true, false}};
        AlgorithmStep s = new AlgorithmStep(0, -1, -1, visited, edges, "m");
        visited[1] = true;
        edges[0][1] = false;
        assertFalse(s.getVisitedSnapshot()[1]);
        assertTrue(s.getHighlightedEdgesSnapshot()[0][1]);

        s.getVisitedSnapshot()[1] = true;
        s.getHighlightedEdgesSnapshot()[0][1] = false;
        assertFalse(s.getVisitedSnapshot()[1]);
        assertTrue(s.getHighlightedEdgesSnapshot()[0][1]);
    }

    @Test
    void intQueueAndStackFailLoudly() {
        IntQueue q = new IntQueue(1);
        assertThrows(IllegalStateException.class, q::dequeue);
        q.enqueue(1);
        assertThrows(IllegalStateException.class, () -> q.enqueue(2));
        assertEquals(1, q.dequeue());

        IntStack s = new IntStack(1);
        assertThrows(IllegalStateException.class, s::pop);
        s.push(5);
        assertThrows(IllegalStateException.class, () -> s.push(6));
        assertEquals(5, s.pop());
        assertThrows(IllegalArgumentException.class, () -> new IntQueue(0));
        assertThrows(IllegalArgumentException.class, () -> new IntStack(0));
    }
}
