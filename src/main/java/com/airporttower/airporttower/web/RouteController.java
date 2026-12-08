package com.airporttower.airporttower.web;

import com.airporttower.airporttower.ds.graph.AlgorithmResult;
import com.airporttower.airporttower.engine.RouteService;
import com.airporttower.airporttower.web.dto.GraphView;
import com.airporttower.airporttower.web.dto.MstView;
import com.airporttower.airporttower.web.dto.RouteRunView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Graph endpoints: the network, one run of BFS, DFS, Dijkstra or Prim with every step, and the cheapest network. */
@RestController
@RequestMapping("/api/routes")
public class RouteController {

    private final RouteService routes;
    private final SimulationService service;

    public RouteController(RouteService routes, SimulationService service) {
        this.routes = routes;
        this.service = service;
    }

    @GetMapping("/mst")
    public MstView cheapestNetwork(@RequestParam(defaultValue = "DEL") String start) {
        AlgorithmResult result = routes.getCheapestNetwork(start);
        if (result == null) {
            throw new IllegalArgumentException("Unknown airport code: " + start);
        }
        return MstView.of(result, routes.getGraph());
    }

    @GetMapping("/graph")
    public GraphView graph() {
        return service.graph();
    }

    /** algorithm=BFS|DFS|DIJKSTRA|MST; from is required, to only for DIJKSTRA. */
    @GetMapping("/run")
    public RouteRunView run(@RequestParam String algorithm, @RequestParam String from,
                            @RequestParam(required = false) String to) {
        return service.route(algorithm, from, to);
    }
}
