package com.airporttower.airporttower.web;

import com.airporttower.airporttower.web.dto.SimulationState;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Runway rules: close for maintenance, close for a while, reopen, set arrivals/departures mode. */
@RestController
@RequestMapping("/api/runways")
public class RunwayController {

    private final SimulationService service;

    public RunwayController(SimulationService service) {
        this.service = service;
    }

    /** reason=MAINTENANCE, or reason=TEMPORARY&minutes=15. */
    @PostMapping("/{number}/close")
    public SimulationState close(@PathVariable int number, @RequestParam String reason,
                                 @RequestParam(required = false) Integer minutes) {
        return service.closeRunway(number, reason, minutes);
    }

    @PostMapping("/{number}/open")
    public SimulationState open(@PathVariable int number) {
        return service.openRunway(number);
    }

    /** value=MIXED, ARRIVALS_ONLY or DEPARTURES_ONLY. */
    @PostMapping("/{number}/mode")
    public SimulationState mode(@PathVariable int number, @RequestParam String value) {
        return service.setRunwayMode(number, value);
    }
}
