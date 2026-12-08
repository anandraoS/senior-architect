package com.senior.ordertown.baseline.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/**
 * Web plumbing (area {@code other}): builds {@code ResponseEntity<String>} answers from the JSON text of
 * {@link JsonSupport}, so field order and status do not depend on message converter selection.
 */
public final class ApiResponses {

    private ApiResponses() {
    }

    /** A JSON answer with a prepared body. */
    public static ResponseEntity<String> json(int status, String body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }

    /** A 200 answer from a map, list or record. */
    public static ResponseEntity<String> ok(Object value) {
        return json(200, JsonSupport.write(value));
    }

    /** A 201 answer from a map or record. */
    public static ResponseEntity<String> created(Object value) {
        return json(201, JsonSupport.write(value));
    }

    /** The contract error answer of an {@link ApiException}. */
    public static ResponseEntity<String> error(ApiException e) {
        return json(e.status(), JsonSupport.error(e.status(), e.code(), e.getMessage()));
    }

    /** A one-property wrapper object such as {@code {"orders":[...]}}. */
    public static Map<String, Object> field(String key, Object value) {
        Map<String, Object> wrapper = new LinkedHashMap<>();
        wrapper.put(key, value);
        return wrapper;
    }
}
