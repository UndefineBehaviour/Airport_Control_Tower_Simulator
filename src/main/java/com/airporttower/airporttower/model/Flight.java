package com.airporttower.airporttower.model;

/**
 * Shared flight record used by all four parts. See ARCHITECTURE.md section 4.
 * Do not rename fields or change signatures without telling the whole group.
 * Owner: Part 1.
 */
public class Flight {
    private final String flightId;      // unique, e.g. "AI-101"
    private String airline;
    private String originCity;
    private String destinationCity;
    private FlightType type;
    private Priority priority;
    private int fuelPercent;            // 0 to 100
    private int scheduledTime;          // minutes since simulation start
    private int delayMinutes;
    private FlightStatus status;
    private EmergencyCategory emergencyCategory;   // null unless an emergency was declared
    private int completedAtMinute = -1;            // simulation minute when the runway was released, -1 if not yet

    public Flight(String flightId, String airline, String originCity, String destinationCity,
                  FlightType type, Priority priority, int fuelPercent, int scheduledTime) {
        this.flightId = flightId == null ? null : flightId.trim().toUpperCase();   // IDs are always trimmed upper case, so "ai-101" and "AI-101" are one flight
        this.airline = airline;
        this.originCity = originCity;
        this.destinationCity = destinationCity;
        this.type = type;
        this.priority = priority;
        this.fuelPercent = fuelPercent;
        this.scheduledTime = scheduledTime;
        this.delayMinutes = 0;
        this.status = FlightStatus.SCHEDULED;
    }

    public String getFlightId() { return flightId; }
    public String getAirline() { return airline; }
    public void setAirline(String airline) { this.airline = airline; }
    public String getOriginCity() { return originCity; }
    public void setOriginCity(String originCity) { this.originCity = originCity; }
    public String getDestinationCity() { return destinationCity; }
    public void setDestinationCity(String destinationCity) { this.destinationCity = destinationCity; }
    public FlightType getType() { return type; }
    public void setType(FlightType type) { this.type = type; }
    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }
    public int getFuelPercent() { return fuelPercent; }
    public void setFuelPercent(int fuelPercent) { this.fuelPercent = fuelPercent; }
    public int getScheduledTime() { return scheduledTime; }
    public void setScheduledTime(int scheduledTime) { this.scheduledTime = scheduledTime; }
    public int getDelayMinutes() { return delayMinutes; }
    public void setDelayMinutes(int delayMinutes) { this.delayMinutes = delayMinutes; }
    public FlightStatus getStatus() { return status; }
    public void setStatus(FlightStatus status) { this.status = status; }
    public EmergencyCategory getEmergencyCategory() { return emergencyCategory; }
    public void setEmergencyCategory(EmergencyCategory emergencyCategory) { this.emergencyCategory = emergencyCategory; }
    public int getCompletedAtMinute() { return completedAtMinute; }
    public void setCompletedAtMinute(int completedAtMinute) { this.completedAtMinute = completedAtMinute; }

    @Override
    public String toString() {
        return flightId + " " + type + " " + priority + " fuel=" + fuelPercent + "% t=" + scheduledTime;
    }
}
