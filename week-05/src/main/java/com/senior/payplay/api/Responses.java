package com.senior.payplay.api;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import com.senior.payplay.core.view.PaymentEventView;

import tools.jackson.databind.json.JsonMapper;

/**
 * Small helpers that turn values into JSON responses with the shared mapper. Bodies are written as strings, so the shape of
 * every response (property order = record component order) is decided by one mapper and not by message converter selection.
 */
public final class Responses {

    private Responses() {
    }

    /**
     * List wrapper of the contract: {@code {"items":[...]}}.
     *
     * @param items the elements
     * @param <T>   element type
     */
    public record Items<T>(List<T> items) {
    }

    /**
     * Event list of one payment: {@code {"paymentId":"PAY-000001","items":[...]}}.
     *
     * @param paymentId the payment
     * @param items     its events, ascending seq
     */
    public record PaymentEvents(String paymentId, List<PaymentEventView> items) {
    }

    /** A JSON response with the given status. */
    static ResponseEntity<String> json(JsonMapper mapper, int status, Object value) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(mapper.writeValueAsString(value));
    }

    /** A 200 JSON response. */
    static ResponseEntity<String> ok(JsonMapper mapper, Object value) {
        return json(mapper, 200, value);
    }
}
