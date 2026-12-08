package com.airporttower.airporttower.ds.graph;

import com.airporttower.airporttower.model.Airport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GraphAlgorithmsTest {

    private static final int DEL = 0, BOM = 1, BLR = 2, HYD = 3, CCU = 4, MAA = 5;

    // ---------- BFS / DFS ----------

    @Test
    void bfsVisitsLevelByLevel() {
        AlgorithmResult r = GraphAlgorithms.runBFS(GraphTestSupport.indiaNetwork(), DEL);
        assertArrayEquals(new int[]{DEL, BOM, HYD, CCU, BLR, MAA}, r.getPathOrOrder());
        assertTrue(r.getStepCount() > 0);
    }

    @Test
    void dfsGoesDeepFirst() {
        AlgorithmResult r = GraphAlgorithms.runDFS(GraphTestSupport.indiaNetwork(), DEL);
        // DEL -> BOM -> BLR -> HYD -> CCU -> MAA (lowest index first at every step)
        assertArrayEquals(new int[]{DEL, BOM, BLR, HYD, CCU, MAA}, r.getPathOrOrder());
    }

    @Test
    void bfsAndDfsOnlyReachTheStartsOwnNetwork() {
        AirportGraph g = GraphTestSupport.twoIslands();
        assertArrayEquals(new int[]{0, 1}, GraphAlgorithms.runBFS(g, 0).getPathOrOrder());
        assertArrayEquals(new int[]{0, 1}, GraphAlgorithms.runDFS(g, 0).getPathOrOrder());
        assertArrayEquals(new int[]{2, 3}, GraphAlgorithms.runBFS(g, 2).getPathOrOrder());
    }

    @Test
    void traversalOfAnIsolatedAirportVisitsOnlyItself() {
        AirportGraph g = GraphTestSupport.indiaNetwork();
        g.addAirport(new Airport("GOI", "Goa"));
        assertArrayEquals(new int[]{6}, GraphAlgorithms.runBFS(g, 6).getPathOrOrder());
        assertArrayEquals(new int[]{6}, GraphAlgorithms.runDFS(g, 6).getPathOrOrder());
    }

    @Test
    void singleAirportGraphWorks() {
        AirportGraph g = GraphTestSupport.single();
        assertArrayEquals(new int[]{0}, GraphAlgorithms.runBFS(g, 0).getPathOrOrder());
        assertArrayEquals(new int[]{0}, GraphAlgorithms.runDFS(g, 0).getPathOrOrder());
    }

    // ---------- Dijkstra ----------

    @Test
    void dijkstraFindsTheShortestRoute() {
        AlgorithmResult r = GraphAlgorithms.runDijkstra(GraphTestSupport.indiaNetwork(), DEL, MAA);
        assertArrayEquals(new int[]{DEL, HYD, MAA}, r.getPathOrOrder());
        assertEquals(1780, r.getTotalCost());
    }

    @Test
    void dijkstraRoutesAroundARemovedRoute() {
        AirportGraph g = GraphTestSupport.indiaNetwork();
        g.removeRoute("HYD", "MAA");
        AlgorithmResult r = GraphAlgorithms.runDijkstra(g, DEL, MAA);
        // DEL-HYD-BLR-MAA = 1260+500+290 = 2050
        assertArrayEquals(new int[]{DEL, HYD, BLR, MAA}, r.getPathOrOrder());
        assertEquals(2050, r.getTotalCost());
    }

    @Test
    void dijkstraToSameAirportCostsNothing() {
        AlgorithmResult r = GraphAlgorithms.runDijkstra(GraphTestSupport.indiaNetwork(), HYD, HYD);
        assertArrayEquals(new int[]{HYD}, r.getPathOrOrder());
        assertEquals(0, r.getTotalCost());
    }

    @Test
    void dijkstraReportsUnreachableAirports() {
        AlgorithmResult r = GraphAlgorithms.runDijkstra(GraphTestSupport.twoIslands(), 0, 3);
        assertEquals(0, r.getPathCount());
        assertEquals(-1, r.getTotalCost());
        String last = r.getStep(r.getStepCount() - 1).getMessage();
        assertTrue(last.contains("No route"), last);
    }

    @Test
    void dijkstraOnASingleAirportDoesNotOverflowItsStepBuffer() {
        AlgorithmResult r = GraphAlgorithms.runDijkstra(GraphTestSupport.single(), 0, 0);
        assertEquals(0, r.getTotalCost());
        assertArrayEquals(new int[]{0}, r.getPathOrOrder());
    }

    // ---------- Prim ----------

    @Test
    void primBuildsTheCheapestConnectedNetwork() {
        AlgorithmResult r = GraphAlgorithms.runPrimMST(GraphTestSupport.indiaNetwork(), DEL);
        // MST edges: BLR-MAA 290, HYD-BLR 500, BOM-HYD 620, DEL-BOM 1150, CCU-HYD 1180
        assertEquals(3740, r.getTotalCost());
        assertTrue(r.isSpanningTree());
        assertEquals(1, r.getComponentCount());
        assertEquals(6, r.getPathCount());
        String last = r.getStep(r.getStepCount() - 1).getMessage();
        assertTrue(last.startsWith("Cheapest Network Complete!"), last);
        assertTrue(last.contains("3740"), last);
    }

    @Test
    void primGivesTheSameTotalFromAnyStartingAirport() {
        AirportGraph g = GraphTestSupport.indiaNetwork();
        for (int start = 0; start < 6; start++) {
            assertEquals(3740, GraphAlgorithms.runPrimMST(g, start).getTotalCost(), "start " + start);
        }
    }

    @Test
    void primOnADisconnectedGraphDoesNotClaimItIsComplete() {
        AlgorithmResult r = GraphAlgorithms.runPrimMST(GraphTestSupport.twoIslands(), 0);
        assertFalse(r.isSpanningTree());
        assertEquals(2, r.getComponentCount());
        assertEquals(150, r.getTotalCost(), "forest weight = 100 + 50");
        assertEquals(4, r.getPathCount(), "every airport is still placed in the forest");

        String last = r.getStep(r.getStepCount() - 1).getMessage();
        assertTrue(last.contains("DISCONNECTED"), last);
        assertFalse(last.contains("Cheapest Network Complete"), last);
        for (int i = 0; i < r.getStepCount(); i++) {
            assertFalse(r.getStep(i).getMessage().contains("Cheapest Network Complete"));
        }
    }

    @Test
    void primReportsWhichNetworkEachAirportBelongsTo() {
        AlgorithmResult r = GraphAlgorithms.runPrimMST(GraphTestSupport.twoIslands(), 0);
        assertArrayEquals(new int[]{0, 0, 1, 1}, r.getComponentOf());
    }

    @Test
    void primWithAnIsolatedExtraAirportIsAForestOfTwo() {
        AirportGraph g = GraphTestSupport.indiaNetwork();
        g.addAirport(new Airport("GOI", "Goa"));
        AlgorithmResult r = GraphAlgorithms.runPrimMST(g, DEL);
        assertFalse(r.isSpanningTree());
        assertEquals(2, r.getComponentCount());
        assertEquals(3740, r.getTotalCost());
        assertEquals(7, r.getPathCount());
        assertEquals(1, r.getComponentOf()[6]);
    }

    @Test
    void primOnASingleAirportIsATrivialTree() {
        AlgorithmResult r = GraphAlgorithms.runPrimMST(GraphTestSupport.single(), 0);
        assertTrue(r.isSpanningTree());
        assertEquals(0, r.getTotalCost());
    }

    @Test
    void primRestartsInEveryUnreachedNetwork() {
        AirportGraph g = new AirportGraph(8);
        for (String c : new String[]{"AAA", "BBB", "CCC", "DDD", "EEE", "FFF"}) {
            g.addAirport(new Airport(c, c));
        }
        g.addRoute("AAA", "BBB", 10);
        g.addRoute("CCC", "DDD", 20);
        g.addRoute("EEE", "FFF", 30);
        AlgorithmResult r = GraphAlgorithms.runPrimMST(g, 2);
        assertEquals(3, r.getComponentCount());
        assertEquals(60, r.getTotalCost());
        assertEquals(6, r.getPathCount());
    }

    // ---------- invalid input ----------

    @Test
    void invalidStartIndexIsRejectedByEveryAlgorithm() {
        AirportGraph g = GraphTestSupport.indiaNetwork();
        for (int bad : new int[]{-1, 6, 100, Integer.MIN_VALUE}) {
            assertThrows(IllegalArgumentException.class, () -> GraphAlgorithms.runBFS(g, bad));
            assertThrows(IllegalArgumentException.class, () -> GraphAlgorithms.runDFS(g, bad));
            assertThrows(IllegalArgumentException.class, () -> GraphAlgorithms.runDijkstra(g, bad, 0));
            assertThrows(IllegalArgumentException.class, () -> GraphAlgorithms.runPrimMST(g, bad));
        }
    }

    @Test
    void invalidDestinationIndexIsRejectedByDijkstra() {
        AirportGraph g = GraphTestSupport.indiaNetwork();
        assertThrows(IllegalArgumentException.class, () -> GraphAlgorithms.runDijkstra(g, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> GraphAlgorithms.runDijkstra(g, 0, 6));
    }

    @Test
    void emptyAndNullGraphsAreRejected() {
        AirportGraph empty = new AirportGraph(3);
        assertThrows(IllegalArgumentException.class, () -> GraphAlgorithms.runBFS(empty, 0));
        assertThrows(IllegalArgumentException.class, () -> GraphAlgorithms.runPrimMST(empty, 0));
        assertThrows(IllegalArgumentException.class, () -> GraphAlgorithms.runBFS(null, 0));
        assertThrows(IllegalArgumentException.class, () -> GraphAlgorithms.runDijkstra(null, 0, 0));
    }
}
