package com.airporttower.airporttower.web;

import com.airporttower.airporttower.web.dto.SimulationState;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** REST endpoints for the live simulation. Controllers hold no logic: they call the engine and return JSON. */
@RestController
@RequestMapping("/api/sim")
public class SimulationController {

    private final SimulationService service;

    public SimulationController(SimulationService service) {
        this.service = service;
    }

    @GetMapping("/state")
    public SimulationState state() {
        return service.state();
    }

    @PostMapping("/tick")
    public SimulationState tick() {
        return service.tick();
    }

    @PostMapping("/auto")
    public SimulationState auto(@RequestParam boolean enabled) {
        return service.setAutoRun(enabled);
    }

    @PostMapping("/emergency/{flightId}")
    public SimulationState emergency(@PathVariable String flightId,
                                     @RequestParam(defaultValue = "GENERAL") String category) {
        return service.declareEmergency(flightId, category);
    }

    @PostMapping("/undo")
    public SimulationState undo() {
        return service.undo();
    }

    @PostMapping("/reset")
    public SimulationState reset() {
        return service.reset();
    }
}
