package com.airporttower.airporttower.web.dto;

import com.airporttower.airporttower.engine.AnalyticsSample;

/** Numbers behind the dashboard charts. Utilisation values are percentages 0 to 100. */
public record AnalyticsView(Kpis kpis, AnalyticsSample[] samples, Utilisation[] runways, Utilisation[] gates,
                            StatusCount[] statusCounts, EmergencyView.CategoryCount[] emergenciesByCategory) {

    public record Kpis(int totalFlights, int completed, int cancelled, int waiting, int emergencies,
                       double averageDelay, double predictedAverageDelay,
                       double runwayUtilisation, double gateUtilisation, int clockMinutes) {
    }

    public record Utilisation(String name, double percent) {
    }

    public record StatusCount(String status, int count) {
    }
}
