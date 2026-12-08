package com.senior.pocketbank.adapter.web;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import tools.jackson.databind.json.JsonMapper;

/**
 * Interface adapter (web): turns values and presenter replies into {@code ResponseEntity<String>} bodies. Bodies are
 * written as text from the shared mapper, so the field order and the exact status do not depend on message converter
 * selection.
 */
public final class Responses {

    private Responses() {
    }

    /**
     * A JSON response from a prepared body.
     *
     * @param status HTTP status
     * @param body   JSON text
     * @return the response
     */
    public static ResponseEntity<String> json(int status, String body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }

    /**
     * A 200 JSON response from a value.
     *
     * @param mapper the single web-layer mapper
     * @param value  a record or map
     * @return the response
     */
    public static ResponseEntity<String> ok(JsonMapper mapper, Object value) {
        return json(200, mapper.writeValueAsString(value));
    }

    /**
     * The HTTP form of a transfer presenter reply; a replay carries {@code Idempotent-Replay: true}.
     *
     * @param reply what the presenter collected
     * @return the response
     */
    public static ResponseEntity<String> of(WebReply reply) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(reply.status()).contentType(MediaType.APPLICATION_JSON);
        if (reply.replay()) {
            builder.header("Idempotent-Replay", "true");
        }
        return builder.body(reply.body());
    }
}
