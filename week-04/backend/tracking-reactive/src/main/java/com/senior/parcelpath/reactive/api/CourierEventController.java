package com.senior.parcelpath.reactive.api;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Set;

import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;

import com.senior.parcelpath.core.api.AddEventResult;
import com.senior.parcelpath.core.api.EventCommand;
import com.senior.parcelpath.core.api.Limits;
import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.api.RequestValidation;
import com.senior.parcelpath.core.service.TrackingService;
import com.senior.parcelpath.reactive.config.ReactiveProperties;

import reactor.core.publisher.Mono;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@code POST /api/v1/parcels/{id}/events}: couriers post status events (brief 3.1).
 *
 * <p>Order of checks, as in the MVC runtime: courier token (constant-time; no token configured gives 503
 * {@code courier_updates_disabled}, a missing or wrong one 401 {@code unauthorized}), parcel id (400), media type (415, only
 * {@code application/json}), body parsing ({@code malformed_json}, {@code invalid_request}), then the field rules, transition and
 * idempotency inside {@link TrackingService#addEvent}. The 411 and 413 body-size checks run earlier, in
 * {@link RequestFilters}.
 *
 * <p>The body is read from the request stream (never more than {@link Limits#MAX_BODY_BYTES} bytes) and parsed here, not by
 * Spring's decoder: the strict reader (unknown properties rejected, trailing tokens rejected, every field must be a JSON
 * string, {@code note} may be absent or null) therefore does not depend on a framework property (check C-03).
 */
@RestController
@RequestMapping("/api/v1/parcels")
public class CourierEventController {

    private static final Set<String> KNOWN_PROPERTIES = Set.of("eventId", "status", "location", "note");

    private final TrackingService trackingService;
    private final JsonResponses responses;
    private final JsonMapper mapper;
    private final byte[] token;

    public CourierEventController(TrackingService trackingService, JsonResponses responses, JsonMapper mapper,
            ReactiveProperties props) {
        this.trackingService = trackingService;
        this.responses = responses;
        this.mapper = mapper;
        this.token = props.courierToken() == null ? new byte[0] : props.courierToken().getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping("/{id}/events")
    public Mono<ResponseEntity<String>> addEvent(
            @PathVariable("id") String id,
            @RequestHeader(name = "X-Courier-Token", required = false) String presentedToken,
            ServerWebExchange exchange) {
        return Mono.defer(() -> {
            requireToken(presentedToken);
            String parcelId = RequestValidation.parcelId(id);
            requireJson(exchange);
            return readBody(exchange).map(raw -> {
                EventCommand command = parse(raw);
                AddEventResult result = trackingService.addEvent(parcelId, command);
                return responses.status(result.replayed() ? 200 : 201, result);
            });
        });
    }

    /** Constant-time token check; an unconfigured token disables the endpoint for everyone. */
    private void requireToken(String presented) {
        if (token.length == 0) {
            throw new ParcelPathException(503, "courier_updates_disabled",
                    "courier updates are disabled: no courier token is configured");
        }
        if (presented == null || !MessageDigest.isEqual(token, presented.getBytes(StandardCharsets.UTF_8))) {
            throw new ParcelPathException(401, "unauthorized", "missing or invalid courier token");
        }
    }

    private static void requireJson(ServerWebExchange exchange) {
        MediaType contentType;
        try {
            contentType = exchange.getRequest().getHeaders().getContentType();
        } catch (RuntimeException e) {
            // InvalidMediaTypeException: a garbled Content-Type is not application/json either.
            contentType = null;
        }
        // Same rule as the MVC runtime: a charset parameter is allowed but only UTF-8.
        if (contentType == null || !MediaType.APPLICATION_JSON.equalsTypeAndSubtype(contentType)
                || (contentType.getCharset() != null && !StandardCharsets.UTF_8.equals(contentType.getCharset()))) {
            throw new ParcelPathException(415, "unsupported_media_type", "Content-Type must be application/json");
        }
    }

    /** The whole body as bytes, at most the contract limit (a larger stream fails with a DataBufferLimitException -> 413). */
    private static Mono<byte[]> readBody(ServerWebExchange exchange) {
        return DataBufferUtils.join(exchange.getRequest().getBody(), Limits.MAX_BODY_BYTES)
                .map(buffer -> {
                    try {
                        byte[] bytes = new byte[buffer.readableByteCount()];
                        buffer.read(bytes);
                        return bytes;
                    } finally {
                        DataBufferUtils.release(buffer);
                    }
                })
                .defaultIfEmpty(new byte[0]);
    }

    /** Strict reader: see the class comment. */
    private EventCommand parse(byte[] raw) {
        JsonNode root;
        try {
            root = mapper.readTree(raw);
        } catch (JacksonException e) {
            throw new ParcelPathException(400, "malformed_json", "the request body is not valid JSON");
        }
        if (root == null || root.isMissingNode()) {
            throw new ParcelPathException(400, "malformed_json", "the request body is empty");
        }
        if (!root.isObject()) {
            throw new ParcelPathException(400, "invalid_request", "the request body must be a JSON object");
        }
        for (Map.Entry<String, JsonNode> property : root.properties()) {
            if (!KNOWN_PROPERTIES.contains(property.getKey())) {
                throw new ParcelPathException(400, "invalid_request", "unknown property: " + safeName(property.getKey()));
            }
        }
        return new EventCommand(
                requiredString(root, "eventId"),
                requiredString(root, "status"),
                requiredString(root, "location"),
                optionalString(root, "note"));
    }

    private static String requiredString(JsonNode root, String name) {
        JsonNode value = root.get(name);
        if (value == null || value.isNull()) {
            throw new ParcelPathException(400, "invalid_request", "missing property: " + name);
        }
        if (!value.isString()) {
            throw new ParcelPathException(400, "invalid_request", "property " + name + " must be a string");
        }
        return value.asString();
    }

    private static String optionalString(JsonNode root, String name) {
        JsonNode value = root.get(name);
        if (value == null || value.isNull()) {
            return null;
        }
        if (!value.isString()) {
            throw new ParcelPathException(400, "invalid_request", "property " + name + " must be a string");
        }
        return value.asString();
    }

    /** Echoes at most a short, printable property name (the message must not carry arbitrary client bytes). */
    private static String safeName(String name) {
        String shortName = name.length() > 40 ? name.substring(0, 40) : name;
        StringBuilder out = new StringBuilder(shortName.length());
        for (int i = 0; i < shortName.length(); i++) {
            char c = shortName.charAt(i);
            out.append(c >= 0x20 && c < 0x7f && c != '"' && c != '\\' ? c : '?');
        }
        return out.toString();
    }
}
