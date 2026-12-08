package com.senior.fulfilment.api;

import java.util.LinkedHashMap;
import java.util.Map;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * API layer: the single strict Jackson 3 mapper of the service (immutable and thread safe) and the error body writer.
 * <ul>
 *   <li>Property order is insertion order: Jackson 3 sorts alphabetically by default, so that is switched off; the
 *       contract fixes the field order. Responses are written from {@link LinkedHashMap}s.</li>
 *   <li>Duplicate property names and trailing tokens are errors when a request body is read.</li>
 *   <li>Every timestamp-like value would be a String, so no time module is needed (the service has none).</li>
 * </ul>
 * This is the service's OWN copy of the helper; it shares no code with the monolith.
 */
public final class ApiJson {

    /** The one mapper. */
    public static final JsonMapper MAPPER = newMapper();

    private ApiJson() {
    }

    /**
     * Builds a strict mapper.
     *
     * @return a new mapper
     */
    public static JsonMapper newMapper() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build();
    }

    /**
     * Writes a value (a map, a list, a record) as compact JSON text.
     *
     * @param value the value
     * @return JSON text
     */
    public static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    /**
     * The contract error body: exactly {@code status}, {@code error}, {@code message}, in this order.
     *
     * @param status  HTTP status
     * @param code    error code
     * @param message text
     * @return JSON text
     */
    public static String error(int status, String code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status);
        body.put("error", code);
        body.put("message", message);
        return write(body);
    }
}
