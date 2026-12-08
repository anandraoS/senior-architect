package com.senior.pocketbank.infrastructure.web;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import com.senior.pocketbank.application.AccountView;

import tools.jackson.databind.json.JsonMapper;

/**
 * Infrastructure (web adapter): builds success responses as JSON text from the single mapper, so the exact status, the
 * field order and the content type are under this adapter's control (no dependence on message converter selection).
 */
public final class Responses {

    private Responses() {
    }

    /**
     * Wrapper of the account list: {@code {"accounts":[...]}}.
     *
     * @param accounts the accounts ordered by id
     */
    public record AccountsBody(List<AccountView> accounts) {
    }

    /**
     * A JSON response with a status.
     *
     * @param mapper the single mapper
     * @param status the HTTP status
     * @param body   the object to serialise
     * @return the response entity holding the JSON text
     */
    static ResponseEntity<String> json(JsonMapper mapper, int status, Object body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .body(mapper.writeValueAsString(body));
    }

    /**
     * A 200 JSON response.
     *
     * @param mapper the single mapper
     * @param body   the object to serialise
     * @return the response entity holding the JSON text
     */
    static ResponseEntity<String> ok(JsonMapper mapper, Object body) {
        return json(mapper, 200, body);
    }
}
