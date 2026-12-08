package com.senior.pocketbank.adapter.web;

import tools.jackson.databind.json.JsonMapper;

/**
 * Interface adapter (web): the one error body of the whole HTTP surface, {@code {"status":422,"error":"insufficient_funds",
 * "message":"..."}}, exactly these three fields in this order. The message never contains a stack trace, a class name or SQL.
 *
 * @param status  HTTP status, repeated in the body
 * @param error   stable machine-readable code
 * @param message human-readable, safe text
 */
public record ApiError(int status, String error, String message) {

    /**
     * Renders this error with the shared mapper (the property order is the record component order).
     *
     * @param mapper the single web-layer mapper
     * @return the JSON text
     */
    public String toJson(JsonMapper mapper) {
        return mapper.writeValueAsString(this);
    }
}
