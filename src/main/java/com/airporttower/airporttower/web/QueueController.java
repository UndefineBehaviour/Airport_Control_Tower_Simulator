package com.airporttower.airporttower.web;

import com.airporttower.airporttower.web.dto.LogView;
import com.airporttower.airporttower.web.dto.QueuesView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Queues and lists panel, flight history navigation and the filterable event log. */
@RestController
@RequestMapping("/api")
public class QueueController {

    private final SimulationService service;

    public QueueController(SimulationService service) {
        this.service = service;
    }

    @GetMapping("/queues")
    public QueuesView queues() {
        return service.queues();
    }

    @PostMapping("/queues/history/back")
    public QueuesView historyBack() {
        return service.moveHistory(true);
    }

    @PostMapping("/queues/history/forward")
    public QueuesView historyForward() {
        return service.moveHistory(false);
    }

    @GetMapping("/log")
    public LogView log(@RequestParam(defaultValue = "") String filter) {
        return service.log(filter);
    }
}
