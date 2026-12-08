package com.airporttower.airporttower.web;

import com.airporttower.airporttower.engine.FlightTelemetry;
import com.airporttower.airporttower.web.dto.ActionResult;
import com.airporttower.airporttower.web.dto.FlightDetailView;
import com.airporttower.airporttower.web.dto.HashTableView;
import com.airporttower.airporttower.web.dto.NewFlightRequest;
import com.airporttower.airporttower.web.dto.SearchResultView;
import com.airporttower.airporttower.web.dto.SortedFlightsView;
import com.airporttower.airporttower.web.dto.RadarView;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Flights: the radar, the flight table, one flight's details, add, random, cancel, remove, search, sort, hash table. */
@RestController
@RequestMapping("/api")
public class FlightController {

    private final SimulationService service;

    public FlightController(SimulationService service) {
        this.service = service;
    }

    @GetMapping("/radar")
    public RadarView radar() {
        return service.radar();
    }

    @GetMapping("/flights")
    public FlightTelemetry[] flights() {
        return service.flights();
    }

    /** Looks the flight up in the hash table. 404 if the ID does not exist. */
    @GetMapping("/flights/{flightId}")
    public FlightDetailView flight(@PathVariable String flightId) {
        return service.flight(flightId);
    }

    /** The add-flight form. 400 with a message for invalid input or a duplicate ID. */
    @PostMapping("/flights")
    public ActionResult add(@RequestBody NewFlightRequest request) {
        return service.addFlight(request);
    }

    @PostMapping("/flights/random")
    public ActionResult addRandom() {
        return service.addRandomFlight();
    }

    @PostMapping("/flights/{flightId}/cancel")
    public ActionResult cancel(@PathVariable String flightId) {
        return service.cancelFlight(flightId);
    }

    @DeleteMapping("/flights/{flightId}")
    public ActionResult remove(@PathVariable String flightId) {
        return service.removeFlight(flightId);
    }

    /** mode=ID (hash table), TIME (binary search) or AIRLINE (linear search). */
    @GetMapping("/flights/search")
    public SearchResultView search(@RequestParam String mode, @RequestParam String q) {
        return service.searchFlights(mode, q);
    }

    /** field=TIME|DELAY|PRIORITY, algorithm=BUBBLE|INSERTION|SELECTION|SHELL (our own implementations). */
    @GetMapping("/flights/sorted")
    public SortedFlightsView sorted(@RequestParam(defaultValue = "TIME") String field,
                                    @RequestParam(defaultValue = "SHELL") String algorithm) {
        return service.sortedFlights(field, algorithm);
    }

    @GetMapping("/flights/hash-table")
    public HashTableView hashTable() {
        return service.hashTable();
    }
}
