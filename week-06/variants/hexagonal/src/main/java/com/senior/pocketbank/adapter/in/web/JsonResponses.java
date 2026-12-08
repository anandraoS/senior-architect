package com.senior.pocketbank.adapter.in.web;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import tools.jackson.databind.json.JsonMapper;

/**
 * Builds JSON responses from the single mapper. Bodies are written as strings, so field order and the exact status are
 * decided here and not by message converter selection.
 */
public final class JsonResponses {

    private JsonResponses() {
    }

    /**
     * A JSON response.
     *
     * @param mapper the strict web mapper
     * @param status the HTTP status
     * @param value  the object to serialise
     * @return the response
     */
    public static ResponseEntity<String> json(JsonMapper mapper, int status, Object value) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(mapper.writeValueAsString(value));
    }

    /**
     * A 200 JSON response.
     *
     * @param mapper the strict web mapper
     * @param value  the object to serialise
     * @return the response
     */
    public static ResponseEntity<String> ok(JsonMapper mapper, Object value) {
        return json(mapper, 200, value);
    }
}
