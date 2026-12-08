package com.airporttower.airporttower.web;

/** Body of every error response. */
public record ApiError(int status, String error, String message) {
}
