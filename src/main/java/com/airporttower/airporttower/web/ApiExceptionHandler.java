package com.airporttower.airporttower.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns engine exceptions into meaningful HTTP errors instead of 500 pages. */
@RestControllerAdvice
public class ApiExceptionHandler {

    /** Unknown flight ID in a lookup. */
    @ExceptionHandler(FlightNotFoundException.class)
    public ResponseEntity<ApiError> notFound(FlightNotFoundException e) {
        return respond(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /** Bad input: unknown flight, blank ID, invalid airport code or index. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> badRequest(IllegalArgumentException e) {
        return respond(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    /** Valid input but not allowed right now: flight already finished, nothing to undo. */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiError> conflict(IllegalStateException e) {
        return respond(HttpStatus.CONFLICT, e.getMessage());
    }

    private static ResponseEntity<ApiError> respond(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ApiError(status.value(), status.getReasonPhrase(), message));
    }
}
