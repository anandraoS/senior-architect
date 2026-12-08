package com.senior.parcelpath.reactive.api;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

/**
 * Builds every response body of the REST API. Bodies are serialized here with the one application {@link JsonMapper} and
 * returned as a ready {@code String} with an explicit {@code application/json} content type. That makes the wire format
 * (record component order, nulls kept as {@code null}) independent of Spring's codec negotiation and of the client's
 * {@code Accept} header, exactly the same bytes as the MVC runtime writes.
 */
@Component
public class JsonResponses {

    private final JsonMapper mapper;

    public JsonResponses(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /** 200 with the object as JSON. */
    public ResponseEntity<String> ok(Object body) {
        return status(200, body);
    }

    /** The given status with the object as JSON. */
    public ResponseEntity<String> status(int status, Object body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(mapper.writeValueAsString(body));
    }

    /** 200 with {@code Cache-Control: no-store} (tracking and history, brief 3.1). */
    public ResponseEntity<String> noStore(Object body) {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store").contentType(MediaType.APPLICATION_JSON)
                .body(mapper.writeValueAsString(body));
    }

    /** 200 {@code text/plain} (the flat lab statistics). */
    public ResponseEntity<String> plain(String text) {
        return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body(text);
    }

    /** The contract error body for a mapped failure, with the headers (for example {@code Allow}) it carries. */
    public ResponseEntity<String> error(ApiExceptionHandler.Mapped mapped) {
        return ResponseEntity.status(mapped.status()).headers(mapped.headers()).contentType(MediaType.APPLICATION_JSON)
                .body(mapper.writeValueAsString(mapped.body()));
    }

    /** The serialized bytes of an object (used by the filters and the global handler that write the response directly). */
    public byte[] bytes(Object body) {
        return mapper.writeValueAsBytes(body);
    }
}
