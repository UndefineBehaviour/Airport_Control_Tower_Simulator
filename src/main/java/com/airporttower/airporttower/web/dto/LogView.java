package com.airporttower.airporttower.web.dto;

/** Event log entries (newest first) that contain the filter text. total is the size of the whole log. */
public record LogView(String filter, int total, int shown, String[] entries) {
}
