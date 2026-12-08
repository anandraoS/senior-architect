package com.senior.fulfilment.api;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/**
 * API layer: builds {@code ResponseEntity<String>} answers from prepared JSON text, so the status and the field order do not
 * depend on message converter selection.
 */
public final class Responses {

    private Responses() {
    }

    /**
     * A JSON answer.
     *
     * @param status HTTP status
     * @param body   JSON text
     * @return the response
     */
    public static ResponseEntity<String> json(int status, String body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }

    /**
     * The contract error answer.
     *
     * @param error the error
     * @return the response
     */
    public static ResponseEntity<String> error(ApiError error) {
        return json(error.status(), error.toJson());
    }
}
