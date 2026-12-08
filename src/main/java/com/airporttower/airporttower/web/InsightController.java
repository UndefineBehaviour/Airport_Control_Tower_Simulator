package com.airporttower.airporttower.web;

import com.airporttower.airporttower.web.dto.AnalyticsView;
import com.airporttower.airporttower.web.dto.BstView;
import com.airporttower.airporttower.web.dto.EmergencyView;
import com.airporttower.airporttower.web.dto.TimelineView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Read-only views: emergencies, analytics charts and the runway timeline. */
@RestController
@RequestMapping("/api")
public class InsightController {

    private final SimulationService service;

    public InsightController(SimulationService service) {
        this.service = service;
    }

    @GetMapping("/emergencies")
    public EmergencyView emergencies() {
        return service.emergencies();
    }

    @GetMapping("/analytics")
    public AnalyticsView analytics() {
        return service.analytics();
    }

    @GetMapping("/schedule/timeline")
    public TimelineView timeline() {
        return service.timeline();
    }

    /** The schedule tree: order=INORDER, PREORDER or POSTORDER. */
    @GetMapping("/schedule/bst")
    public BstView bst(@RequestParam(defaultValue = "INORDER") String order) {
        return service.bst(order);
    }
}
