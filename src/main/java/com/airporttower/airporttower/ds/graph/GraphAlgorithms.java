package com.airporttower.airporttower.ds.graph;

/**
 * Graph algorithms on the adjacency-matrix {@link AirportGraph} (Module 6). Every run records
 * {@link AlgorithmStep}s so the UI can animate it. Invalid airport indexes throw
 * IllegalArgumentException before any array is touched.
 *
 * BFS and DFS: O(V^2) with a matrix. Dijkstra and Prim (array version): O(V^2). Owner: Student 5.
 */
public final class GraphAlgorithms {
    private static final int INF = 999_999_999;

    private GraphAlgorithms() {
    }

    // 1. BREADTH-FIRST SEARCH (reachable cities, level by level)
    public static AlgorithmResult runBFS(AirportGraph graph, int startIdx) {
        requireGraph(graph);
        requireValidIndex(graph, startIdx, "start");
        int n = graph.getAirportCount();

        boolean[] visited = new boolean[n];
        boolean[][] highlightedEdges = new boolean[n][n];
        int[] order = new int[n];
        int orderCount = 0;

        AlgorithmStep[] steps = new AlgorithmStep[stepCapacity(n)];
        int stepCount = 0;

        IntQueue queue = new IntQueue(n);
        visited[startIdx] = true;
        queue.enqueue(startIdx);

        steps[stepCount++] = new AlgorithmStep(
                startIdx, -1, -1, visited, highlightedEdges,
                "BFS Start at " + graph.getAirport(startIdx).getCode());

        while (!queue.isEmpty()) {
            int curr = queue.dequeue();
            order[orderCount++] = curr;

            steps[stepCount++] = new AlgorithmStep(
                    curr, -1, -1, visited, highlightedEdges,
                    "Visiting " + graph.getAirport(curr));

            for (int next = 0; next < n; next++) {
                int km = graph.getDistance(curr, next);
                if (km > 0 && !visited[next]) {
                    visited[next] = true;
                    highlightedEdges[curr][next] = true;
                    highlightedEdges[next][curr] = true;
                    queue.enqueue(next);

                    steps[stepCount++] = new AlgorithmStep(
                            next, curr, next, visited, highlightedEdges,
                            "Discovered " + graph.getAirport(next).getCode()
                                    + " via " + graph.getAirport(curr).getCode()
                                    + " (" + km + " km)");
                }
            }
        }

        return new AlgorithmResult(order, orderCount, 0, steps, stepCount);
    }

    // 2. DEPTH-FIRST SEARCH (reachable cities, deep exploration)
    public static AlgorithmResult runDFS(AirportGraph graph, int startIdx) {
        requireGraph(graph);
        requireValidIndex(graph, startIdx, "start");
        int n = graph.getAirportCount();

        boolean[] visited = new boolean[n];
        boolean[][] highlightedEdges = new boolean[n][n];
        int[] order = new int[n];
        int orderCount = 0;

        AlgorithmStep[] steps = new AlgorithmStep[stepCapacity(n)];
        int stepCount = 0;

        IntStack stack = new IntStack(n * n);
        int[] parent = new int[n];
        for (int i = 0; i < n; i++) parent[i] = -1;

        stack.push(startIdx);

        steps[stepCount++] = new AlgorithmStep(
                startIdx, -1, -1, visited, highlightedEdges,
                "DFS Start at " + graph.getAirport(startIdx).getCode());

        while (!stack.isEmpty()) {
            int curr = stack.pop();
            if (!visited[curr]) {
                visited[curr] = true;
                order[orderCount++] = curr;

                int p = parent[curr];
                if (p != -1) {
                    highlightedEdges[p][curr] = true;
                    highlightedEdges[curr][p] = true;
                }

                steps[stepCount++] = new AlgorithmStep(
                        curr, p, curr, visited, highlightedEdges,
                        "DFS Visited " + graph.getAirport(curr));

                // Push neighbours in reverse order so lower-index airports are popped first
                for (int next = n - 1; next >= 0; next--) {
                    if (graph.getDistance(curr, next) > 0 && !visited[next]) {
                        parent[next] = curr;
                        stack.push(next);
                    }
                }
            }
        }

        return new AlgorithmResult(order, orderCount, 0, steps, stepCount);
    }

    // 3. DIJKSTRA (shortest route between two airports)
    public static AlgorithmResult runDijkstra(AirportGraph graph, int startIdx, int endIdx) {
        requireGraph(graph);
        requireValidIndex(graph, startIdx, "start");
        requireValidIndex(graph, endIdx, "destination");
        int n = graph.getAirportCount();

        int[] dist = new int[n];
        int[] parent = new int[n];
        boolean[] visited = new boolean[n];
        boolean[][] highlightedEdges = new boolean[n][n];

        for (int i = 0; i < n; i++) {
            dist[i] = INF;
            parent[i] = -1;
        }
        dist[startIdx] = 0;

        AlgorithmStep[] steps = new AlgorithmStep[stepCapacity(n)];
        int stepCount = 0;

        steps[stepCount++] = new AlgorithmStep(
                startIdx, -1, -1, visited, highlightedEdges,
                "Dijkstra Start: " + graph.getAirport(startIdx).getCode()
                        + " -> " + graph.getAirport(endIdx).getCode());

        for (int count = 0; count < n; count++) {
            int u = -1;
            int minDist = INF;
            for (int i = 0; i < n; i++) {
                if (!visited[i] && dist[i] < minDist) {
                    minDist = dist[i];
                    u = i;
                }
            }

            if (u == -1) break; // remaining airports are unreachable
            visited[u] = true;

            steps[stepCount++] = new AlgorithmStep(
                    u, parent[u], u, visited, highlightedEdges,
                    "Locked shortest distance to " + graph.getAirport(u).getCode()
                            + " = " + dist[u] + " km");

            if (u == endIdx) break;

            for (int v = 0; v < n; v++) {
                int km = graph.getDistance(u, v);
                if (!visited[v] && km > 0 && dist[u] + km < dist[v]) {
                    dist[v] = dist[u] + km;
                    parent[v] = u;

                    steps[stepCount++] = new AlgorithmStep(
                            v, u, v, visited, highlightedEdges,
                            "Updated " + graph.getAirport(v).getCode()
                                    + " via " + graph.getAirport(u).getCode()
                                    + " -> new dist: " + dist[v] + " km");
                }
            }
        }

        // Rebuild the path from the destination back to the start
        int[] reversed = new int[n];
        int pathLen = 0;
        if (dist[endIdx] < INF) {
            int curr = endIdx;
            while (curr != -1) {
                reversed[pathLen++] = curr;
                curr = parent[curr];
            }
        }

        int[] finalPath = new int[pathLen];
        boolean[][] finalPathEdges = new boolean[n][n];
        for (int i = 0; i < pathLen; i++) {
            finalPath[i] = reversed[pathLen - 1 - i];
            if (i > 0) {
                int a = finalPath[i - 1];
                int b = finalPath[i];
                finalPathEdges[a][b] = true;
                finalPathEdges[b][a] = true;
            }
        }

        int totalKm = (dist[endIdx] < INF) ? dist[endIdx] : -1;
        steps[stepCount++] = new AlgorithmStep(
                endIdx, -1, -1, visited, finalPathEdges,
                totalKm != -1
                        ? "Shortest Route Found! Total Distance = " + totalKm + " km"
                        : "No route exists between these airports.");

        return new AlgorithmResult(finalPath, pathLen, totalKm, steps, stepCount);
    }

    /**
     * 4. PRIM'S MINIMUM SPANNING TREE (cheapest connected network).
     * Starts at startIdx. If that run cannot reach every airport the graph is disconnected, so no
     * single spanning tree exists: Prim is restarted in each unreached network and the result is a
     * minimum spanning FOREST. The result then reports isSpanningTree() == false, the number of
     * networks and which network each airport belongs to.
     */
    public static AlgorithmResult runPrimMST(AirportGraph graph, int startIdx) {
        requireGraph(graph);
        requireValidIndex(graph, startIdx, "start");
        int n = graph.getAirportCount();

        int[] key = new int[n];
        int[] parent = new int[n];
        boolean[] inMST = new boolean[n];
        boolean[][] mstEdges = new boolean[n][n];
        int[] componentOf = new int[n];

        for (int i = 0; i < n; i++) {
            key[i] = INF;
            parent[i] = -1;
            componentOf[i] = -1;
        }
        key[startIdx] = 0;

        AlgorithmStep[] steps = new AlgorithmStep[stepCapacity(n)];
        int stepCount = 0;
        int totalCost = 0;
        int[] order = new int[n];
        int orderCount = 0;
        int components = 1;

        steps[stepCount++] = new AlgorithmStep(
                startIdx, -1, -1, inMST, mstEdges,
                "Prim's MST Start at " + graph.getAirport(startIdx).getCode());

        while (orderCount < n) {
            int u = -1;
            int minKey = INF;
            for (int i = 0; i < n; i++) {
                if (!inMST[i] && key[i] < minKey) {
                    minKey = key[i];
                    u = i;
                }
            }

            if (u == -1) {
                // The current network is finished but airports remain: the graph is disconnected.
                int next = -1;
                for (int i = 0; i < n && next == -1; i++) {
                    if (!inMST[i]) next = i;
                }
                key[next] = 0;
                components++;
                steps[stepCount++] = new AlgorithmStep(
                        next, -1, -1, inMST, mstEdges,
                        "Network " + (components - 1) + " is complete but airports remain unreached. "
                                + "Restarting Prim at " + graph.getAirport(next).getCode());
                continue;
            }

            inMST[u] = true;
            order[orderCount++] = u;
            componentOf[u] = components - 1;

            if (parent[u] != -1) {
                int km = graph.getDistance(parent[u], u);
                mstEdges[parent[u]][u] = true;
                mstEdges[u][parent[u]] = true;
                totalCost += km;

                steps[stepCount++] = new AlgorithmStep(
                        u, parent[u], u, inMST, mstEdges,
                        "Added Corridor " + graph.getAirport(parent[u]).getCode()
                                + " <-> " + graph.getAirport(u).getCode()
                                + " (" + km + " km) | Total: " + totalCost + " km");
            }

            for (int v = 0; v < n; v++) {
                int km = graph.getDistance(u, v);
                if (!inMST[v] && km > 0 && km < key[v]) {
                    key[v] = km;
                    parent[v] = u;
                }
            }
        }

        boolean spanningTree = components == 1;
        String finalMessage = spanningTree
                ? "Cheapest Network Complete! Total Network Distance = " + totalCost + " km"
                : "Graph is DISCONNECTED: " + components + " separate networks, so no single spanning tree "
                  + "exists. Showing the minimum spanning forest, total = " + totalCost + " km";
        steps[stepCount++] = new AlgorithmStep(-1, -1, -1, inMST, mstEdges, finalMessage);

        return new AlgorithmResult(order, orderCount, totalCost, steps, stepCount,
                spanningTree, components, componentOf);
    }

    // ---- helpers ----

    /** Largest number of steps any algorithm here can record, plus a safety margin. */
    private static int stepCapacity(int n) {
        return n * n + n + 3;
    }

    private static void requireGraph(AirportGraph graph) {
        if (graph == null) {
            throw new IllegalArgumentException("Graph must not be null");
        }
    }

    private static void requireValidIndex(AirportGraph graph, int index, String role) {
        if (!graph.isValidIndex(index)) {
            throw new IllegalArgumentException("Invalid " + role + " airport index " + index
                    + " (graph has " + graph.getAirportCount() + " airports)");
        }
    }
}
