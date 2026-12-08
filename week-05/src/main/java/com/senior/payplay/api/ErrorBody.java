package com.senior.payplay.api;

import tools.jackson.databind.json.JsonMapper;

/**
 * The one error body of the whole HTTP surface: {@code {"status":409,"error":"order_already_paid","message":"..."}}.
 * The message never contains a stack trace, a class name, SQL or an instrument.
 *
 * <p>Principle: Protected Variations. Clients depend on this shape and on the stable {@code error} codes, not on whatever
 * exception the framework or the core happened to throw.
 *
 * @param status  HTTP status, repeated in the body so a logged body is self-describing
 * @param error   stable machine-readable code (brief 3.7)
 * @param message human-readable, safe text
 */
public record ErrorBody(int status, String error, String message) {

    /**
     * Renders this body with the shared strict mapper (property order is the component order).
     *
     * @param mapper the single web-layer mapper
     * @return the JSON text
     */
    public String toJson(JsonMapper mapper) {
        return mapper.writeValueAsString(this);
    }
}
