package com.airporttower.airporttower.engine;

public class RadarFlight {
    private final String flightId;
    private final String airline;
    private final String originCode;
    private final String destinationCode;
    private final String priority;     // "EMERGENCY", "VIP", "CARGO", "NORMAL"
    private int fuelPercent;           // 0 to 100
    private double progress;           // 0.0 (origin) to 1.0 (destination)
    private String status;             // "EN_ROUTE", "HOLDING", "LANDING", "TAKEOFF"

    public RadarFlight(String flightId, String airline, String originCode,
                       String destinationCode, String priority, int fuelPercent,
                       double progress, String status) {
        this.flightId = flightId;
        this.airline = airline;
        this.originCode = originCode.toUpperCase();
        this.destinationCode = destinationCode.toUpperCase();
        this.priority = priority.toUpperCase();
        this.fuelPercent = fuelPercent;
        this.progress = progress;
        this.status = status;
    }

    public String getFlightId() { return flightId; }
    public String getAirline() { return airline; }
    public String getOriginCode() { return originCode; }
    public String getDestinationCode() { return destinationCode; }
    public String getPriority() { return priority; }
    public int getFuelPercent() { return fuelPercent; }
    public double getProgress() { return progress; }
    public String getStatus() { return status; }

    public void setProgress(double progress) {
        this.progress = Math.max(0.0, Math.min(1.0, progress));
    }

    public void setFuelPercent(int fuelPercent) {
        this.fuelPercent = Math.max(0, Math.min(100, fuelPercent));
    }

    public void setStatus(String status) {
        this.status = status;
    }
}