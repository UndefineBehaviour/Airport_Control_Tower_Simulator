package com.airporttower.airporttower.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Starts the real Spring context and calls the endpoints. */
@SpringBootTest
@AutoConfigureMockMvc
class SimulationControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void stateEndpointReturnsTheTower() throws Exception {
        mvc.perform(post("/api/sim/reset")).andExpect(status().isOk());
        mvc.perform(get("/api/sim/state"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.runways.length()").value(2))
                .andExpect(jsonPath("$.gates.length()").value(4))
                .andExpect(jsonPath("$.autoRun").value(false));
    }

    @Test
    void tickAdvancesTheClock() throws Exception {
        mvc.perform(post("/api/sim/reset")).andExpect(status().isOk());
        mvc.perform(post("/api/sim/tick")).andExpect(jsonPath("$.clockMinutes").value(1));
        mvc.perform(post("/api/sim/tick")).andExpect(jsonPath("$.clockMinutes").value(2));
    }

    @Test
    void unknownFlightEmergencyIs400WithAMessage() throws Exception {
        mvc.perform(post("/api/sim/emergency/NOPE-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void undoWithNothingToUndoIs409() throws Exception {
        mvc.perform(post("/api/sim/reset")).andExpect(status().isOk());
        mvc.perform(post("/api/sim/undo"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Nothing to undo"));
    }

    @Test
    void mstEndpointReportsTheConnectedNetwork() throws Exception {
        mvc.perform(get("/api/routes/mst?start=DEL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.spanningTree").value(true))
                .andExpect(jsonPath("$.componentCount").value(1))
                .andExpect(jsonPath("$.totalKm").value(3740))
                .andExpect(jsonPath("$.order.length()").value(6));
    }

    @Test
    void mstEndpointRejectsAnUnknownAirport() throws Exception {
        mvc.perform(get("/api/routes/mst?start=XXX"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void radarEndpointListsFlightsAndCityMarks() throws Exception {
        mvc.perform(post("/api/sim/reset")).andExpect(status().isOk());
        mvc.perform(get("/api/radar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.homeCity").value("Mumbai"))
                .andExpect(jsonPath("$.marks.length()").value(5));
    }

    @Test
    void flightDetailsFound404WhenUnknown() throws Exception {
        mvc.perform(get("/api/flights/NOPE-1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void closingARunwayOverHttpAndReopeningIt() throws Exception {
        mvc.perform(post("/api/sim/reset")).andExpect(status().isOk());
        mvc.perform(post("/api/runways/2/close?reason=MAINTENANCE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.runways[1].status").value("MAINTENANCE"))
                .andExpect(jsonPath("$.runways[1].available").value(false));
        mvc.perform(post("/api/runways/2/close?reason=MAINTENANCE")).andExpect(status().isConflict());
        mvc.perform(post("/api/runways/2/open"))
                .andExpect(jsonPath("$.runways[1].available").value(true));
    }

    @Test
    void lastArrivalRunwayCannotBeClosedOverHttp() throws Exception {
        mvc.perform(post("/api/sim/reset")).andExpect(status().isOk());
        mvc.perform(post("/api/runways/1/close?reason=MAINTENANCE")).andExpect(status().isOk());
        mvc.perform(post("/api/runways/2/close?reason=MAINTENANCE")).andExpect(status().isConflict());
    }

    @Test
    void badRunwayInputIs400() throws Exception {
        mvc.perform(post("/api/runways/2/close?reason=LUNCH")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/runways/2/close?reason=TEMPORARY")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/runways/9/open")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/runways/1/mode?value=SIDEWAYS")).andExpect(status().isBadRequest());
    }

    @Test
    void emergencyWithACategoryOverHttp() throws Exception {
        mvc.perform(post("/api/sim/reset")).andExpect(status().isOk());
        mvc.perform(post("/api/sim/emergency/NOPE-1?category=MEDICAL")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/emergencies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories.length()").value(5));
    }

    @Test
    void analyticsAndTimelineEndpointsRespond() throws Exception {
        mvc.perform(post("/api/sim/reset")).andExpect(status().isOk());
        mvc.perform(post("/api/sim/tick")).andExpect(status().isOk());
        mvc.perform(get("/api/analytics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.samples.length()").value(1))
                .andExpect(jsonPath("$.runways.length()").value(2));
        mvc.perform(get("/api/schedule/timeline"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows.length()").value(2));
    }

    // ---------- restored screens ----------

    private static final String NEW_FLIGHT = "{\"flightId\":\"WEB-1\",\"airline\":\"Test Air\",\"origin\":\"Delhi\","
            + "\"destination\":\"Mumbai\",\"type\":\"ARRIVAL\",\"priority\":\"VIP\",\"fuelPercent\":70,\"scheduledTime\":40}";

    @Test
    void addFlightOverHttpThenFindItThenRejectTheDuplicate() throws Exception {
        mvc.perform(post("/api/sim/reset")).andExpect(status().isOk());
        mvc.perform(post("/api/flights").contentType(MediaType.APPLICATION_JSON).content(NEW_FLIGHT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flight.id").value("WEB-1"));
        mvc.perform(get("/api/flights/web-1")).andExpect(status().isOk());
        mvc.perform(post("/api/flights").contentType(MediaType.APPLICATION_JSON).content(NEW_FLIGHT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void invalidFormInputIs400WithTheOldMessage() throws Exception {
        mvc.perform(post("/api/flights").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"flightId\":\"\",\"airline\":\"x\",\"origin\":\"Delhi\",\"destination\":\"Mumbai\","
                                + "\"type\":\"ARRIVAL\",\"priority\":\"NORMAL\",\"fuelPercent\":50,\"scheduledTime\":5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Flight ID and airline are required."));
    }

    @Test
    void randomCancelAndRemoveOverHttp() throws Exception {
        mvc.perform(post("/api/sim/reset")).andExpect(status().isOk());
        mvc.perform(post("/api/flights/random")).andExpect(status().isOk()).andExpect(jsonPath("$.flight.id").exists());
        mvc.perform(post("/api/flights").contentType(MediaType.APPLICATION_JSON).content(NEW_FLIGHT)).andExpect(status().isOk());
        mvc.perform(post("/api/flights/WEB-1/cancel")).andExpect(status().isOk());
        mvc.perform(post("/api/flights/WEB-1/cancel")).andExpect(status().isConflict());
        mvc.perform(delete("/api/flights/WEB-1")).andExpect(status().isOk());
        mvc.perform(delete("/api/flights/WEB-1")).andExpect(status().isNotFound());
        mvc.perform(post("/api/flights/NOPE-1/cancel")).andExpect(status().isNotFound());
    }

    @Test
    void searchSortAndHashTableOverHttp() throws Exception {
        mvc.perform(post("/api/sim/reset")).andExpect(status().isOk());
        mvc.perform(post("/api/flights").contentType(MediaType.APPLICATION_JSON).content(NEW_FLIGHT)).andExpect(status().isOk());
        mvc.perform(get("/api/flights/search?mode=ID&q=WEB-1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.found").value(true));
        mvc.perform(get("/api/flights/search?mode=TIME&q=soon")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/flights/sorted?field=TIME&algorithm=BUBBLE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.algorithm").value("BUBBLE"))
                .andExpect(jsonPath("$.flights.length()").value(5));
        mvc.perform(get("/api/flights/sorted?field=TIME&algorithm=QUICK")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/flights/hash-table"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(5));
    }

    @Test
    void queuesHistoryAndLogOverHttp() throws Exception {
        mvc.perform(post("/api/sim/reset")).andExpect(status().isOk());
        for (int i = 0; i < 40; i++) mvc.perform(post("/api/sim/tick")).andExpect(status().isOk());
        mvc.perform(get("/api/queues"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.landingCapacity").value(6))
                .andExpect(jsonPath("$.history.size").exists());
        mvc.perform(post("/api/queues/history/back")).andExpect(status().isOk());
        mvc.perform(post("/api/queues/history/forward")).andExpect(status().isOk());
        mvc.perform(get("/api/log?filter=new flight")).andExpect(status().isOk()).andExpect(jsonPath("$.shown").exists());
    }

    @Test
    void scheduleTreeOverHttp() throws Exception {
        mvc.perform(post("/api/sim/reset")).andExpect(status().isOk());
        mvc.perform(get("/api/schedule/bst?order=PREORDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.order").value("PREORDER"))
                .andExpect(jsonPath("$.count").value(4));
        mvc.perform(get("/api/schedule/bst?order=SIDEWAYS")).andExpect(status().isBadRequest());
    }

    @Test
    void routeMapOverHttp() throws Exception {
        mvc.perform(get("/api/routes/graph"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.homeCity").value("Mumbai"))
                .andExpect(jsonPath("$.airports.length()").value(6))
                .andExpect(jsonPath("$.edges.length()").value(10));
        mvc.perform(get("/api/routes/run?algorithm=DIJKSTRA&from=DEL&to=MAA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalKm").value(1780))
                .andExpect(jsonPath("$.path.length()").value(3));
        mvc.perform(get("/api/routes/run?algorithm=MST&from=DEL")).andExpect(jsonPath("$.totalKm").value(3740));
        mvc.perform(get("/api/routes/run?algorithm=BFS&from=XXX")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/routes/run?algorithm=DIJKSTRA&from=DEL")).andExpect(status().isBadRequest());
    }
}
