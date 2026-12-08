package com.senior.parcelpath.mvc.api;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.parcelpath.core.api.AddEventResult;
import com.senior.parcelpath.core.api.EventCommand;
import com.senior.parcelpath.core.api.Limits;
import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.api.RequestValidation;
import com.senior.parcelpath.core.service.TrackingService;
import com.senior.parcelpath.mvc.config.ParcelPathProperties;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@code POST /api/v1/parcels/{id}/events}: couriers post status events.
 *
 * <p>The order of checks is part of the contract: courier token (503 when courier updates are not configured, 401 when the
 * token is missing or wrong), then the parcel id, then the media type, then the body syntax, then the field types, then the
 * rules and the transition inside {@link TrackingService#addEvent}. The 411 and 413 body-size checks happen earlier, in
 * {@link BodyLimitFilter}, before this method runs.
 *
 * <p>The body is read and parsed here (not by Spring's message converter) so that the strictness does not depend on a framework
 * default: duplicate keys, trailing tokens and unknown properties are rejected, and fields are read by JSON type so that a
 * number can never be coerced into a string (and the other way round).
 */
@RestController
@RequestMapping("/api/v1")
public class CourierEventController {

    private static final Set<String> KNOWN_FIELDS = Set.of("eventId", "status", "location", "note");

    private final TrackingService trackingService;
    private final ParcelPathProperties props;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param trackingService the in-memory tracking service
     * @param props           properties (the courier token)
     * @param mapper          shared strict mapper
     */
    public CourierEventController(TrackingService trackingService, ParcelPathProperties props, JsonMapper mapper) {
        this.trackingService = trackingService;
        this.props = props;
        this.mapper = mapper;
    }

    /** Appends an event; answers 201 for a new event and 200 for an idempotent replay. */
    @PostMapping("/parcels/{id}/events")
    public ResponseEntity<AddEventResult> addEvent(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-Courier-Token", required = false) String token,
            HttpServletRequest request) throws IOException {
        authorize(token);
        RequestValidation.parcelId(id);
        requireJson(request.getContentType());
        EventCommand command = parse(readBody(request));
        AddEventResult result = trackingService.addEvent(id, command);
        return ResponseEntity.status(result.replayed() ? 200 : 201)
                .contentType(MediaType.APPLICATION_JSON)
                .body(result);
    }

    /** 503 when no token is configured, 401 when missing or different; the comparison takes the same time for any content. */
    private void authorize(String presented) {
        String expected = props.courierToken();
        if (expected == null || expected.isEmpty()) {
            throw new ParcelPathException(503, "courier_updates_disabled", "courier updates are not enabled on this server");
        }
        boolean ok = presented != null
                && MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), presented.getBytes(StandardCharsets.UTF_8));
        if (!ok) {
            throw new ParcelPathException(401, "unauthorized", "a valid X-Courier-Token header is required");
        }
    }

    /** Content-Type must be application/json; a charset parameter is allowed but only UTF-8. */
    private static void requireJson(String contentType) {
        if (contentType == null) {
            throw unsupportedMedia();
        }
        MediaType type;
        try {
            type = MediaType.parseMediaType(contentType);
        } catch (InvalidMediaTypeException e) {
            throw unsupportedMedia();
        }
        if (!MediaType.APPLICATION_JSON.equalsTypeAndSubtype(type)) {
            throw unsupportedMedia();
        }
        if (type.getCharset() != null && !StandardCharsets.UTF_8.equals(type.getCharset())) {
            throw unsupportedMedia();
        }
    }

    private static ParcelPathException unsupportedMedia() {
        return new ParcelPathException(415, "unsupported_media_type", "Content-Type must be application/json");
    }

    /** Reads at most the contract limit (+1 byte to detect a lying Content-Length) and decodes strict UTF-8. */
    private static String readBody(HttpServletRequest request) throws IOException {
        byte[] bytes;
        try (InputStream in = request.getInputStream()) {
            bytes = in.readNBytes(Limits.MAX_BODY_BYTES + 1);
        }
        if (bytes.length > Limits.MAX_BODY_BYTES) {
            throw new ParcelPathException(413, "payload_too_large", "the request body must not exceed " + Limits.MAX_BODY_BYTES + " bytes");
        }
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            throw malformed();
        }
    }

    /** Syntax errors are malformed_json; a wrong shape or type is invalid_request. */
    private EventCommand parse(String text) {
        JsonNode root;
        try {
            root = mapper.readTree(text);
        } catch (JacksonException e) {
            throw malformed(); // the parser message may quote the body, so it is never returned or logged
        }
        if (root == null || root.isMissingNode()) {
            throw malformed();
        }
        if (!root.isObject()) {
            throw invalid("the request body must be a JSON object");
        }
        for (String name : root.propertyNames()) {
            if (!KNOWN_FIELDS.contains(name)) {
                throw invalid("the request body contains an unknown property");
            }
        }
        String eventId = requiredString(root, "eventId");
        String status = requiredString(root, "status");
        String location = requiredString(root, "location");
        String note = null;
        JsonNode noteNode = root.get("note");
        if (noteNode != null && !noteNode.isNull()) {
            if (!noteNode.isString()) {
                throw invalid("note must be a string or null");
            }
            note = noteNode.stringValue();
        }
        return new EventCommand(eventId, status, location, note);
    }

    private static String requiredString(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isString()) {
            throw invalid(field + " is required and must be a string");
        }
        return node.stringValue();
    }

    private static ParcelPathException malformed() {
        return new ParcelPathException(400, "malformed_json", "the request body is not valid JSON");
    }

    private static ParcelPathException invalid(String message) {
        return new ParcelPathException(400, "invalid_request", message);
    }
}
