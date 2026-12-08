package com.airporttower.airporttower.model;

/**
 * Kind of emergency. severityRank 0 is the most urgent; it breaks ties between two emergency flights
 * in the scheduler's heap. GENERAL is the original "declare emergency" button with no specific reason.
 */
public enum EmergencyCategory {
    MEDICAL("Medical", 0, false),
    FUEL_CRITICAL("Fuel critical", 1, true),
    TECHNICAL("Technical failure", 2, false),
    SECURITY("Security threat", 3, false),
    GENERAL("General", 4, false);

    private final String label;
    private final int severityRank;
    private final boolean arrivalOnly;

    EmergencyCategory(String label, int severityRank, boolean arrivalOnly) {
        this.label = label;
        this.severityRank = severityRank;
        this.arrivalOnly = arrivalOnly;
    }

    public String getLabel() { return label; }

    /** 0 = most urgent. */
    public int getSeverityRank() { return severityRank; }

    /** Fuel emergencies only make sense for aircraft that are airborne, that is arrivals. */
    public boolean isArrivalOnly() { return arrivalOnly; }
}
