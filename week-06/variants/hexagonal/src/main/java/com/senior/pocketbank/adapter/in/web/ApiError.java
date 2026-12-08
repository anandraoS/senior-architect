package com.senior.pocketbank.adapter.in.web;

import tools.jackson.databind.json.JsonMapper;

/**
 * The one error body of the HTTP contract: {@code {"status":422,"error":"insufficient_funds","message":"..."}}, exactly
 * these three fields in this order. Driving-adapter model: the core never sees it.
 *
 * @param status  HTTP status, repeated in the body
 * @param error   stable machine-readable code
 * @param message safe human-readable text (no class name, stack trace or request content)
 */
public record ApiError(int status, String error, String message) {

    /**
     * Renders the body with the single web mapper (property order is the component order).
     *
     * @param mapper the strict web mapper
     * @return the JSON text
     */
    public String toJson(JsonMapper mapper) {
        return mapper.writeValueAsString(this);
    }
}
