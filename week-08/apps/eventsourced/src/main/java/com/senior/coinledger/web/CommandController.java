package com.senior.coinledger.web;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.coinledger.application.CommandResult;
import com.senior.coinledger.application.EventSerde;
import com.senior.coinledger.application.WalletCommandHandler;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.PointsEarned;
import com.senior.coinledger.domain.PointsRedeemed;
import com.senior.coinledger.domain.WalletRules;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.JsonNode;

/**
 * Web layer, COMMAND side of CQRS: {@code POST /api/v1/members/{memberId}/earn} and {@code .../redeem}.
 *
 * <p>It is a thin adapter: media type (415), then the strict shape of the body and the id patterns (400
 * {@code invalid_request}), then one call to {@link WalletCommandHandler}, which owns the rest of the order of checks (points
 * range, unknown member, replay, expected version, domain rule). The body is read by hand and parsed with {@link ApiJson},
 * never by Spring's converter, so duplicate properties, trailing tokens and a string where a number belongs cannot slip
 * through. Business failures are thrown by the handler and mapped by {@link ApiExceptionHandler}.
 *
 * <p>Success is 201 with the event that was appended; a REPLAY of a command already applied is 200 with the same body (rebuilt
 * from the stored event) and the header {@code Idempotent-Replay: true}.
 */
@RestController
@RequestMapping("/api/v1/members")
public class CommandController {

    private static final Set<String> FIELDS = Set.of("commandId", "points", "reason", "expectedVersion");

    private final WalletCommandHandler handler;
    private final EventSerde serde;

    /**
     * Creates the controller.
     *
     * @param handler the command handler (application layer)
     * @param serde   used to read the points of the stored event for the response (the upcast event, never the raw payload)
     */
    public CommandController(WalletCommandHandler handler, EventSerde serde) {
        this.handler = handler;
        this.serde = serde;
    }

    /**
     * Earns points.
     *
     * @param memberId the member id from the path
     * @param request  the servlet request (media type and body are read here, strictly)
     * @return 201 with the new event, or 200 with {@code Idempotent-Replay: true} for a replay
     * @throws IOException                        when the body stream cannot be read
     * @throws HttpMediaTypeNotSupportedException for a media type other than JSON in UTF-8 (answered as 415)
     */
    @PostMapping("/{memberId}/earn")
    public ResponseEntity<String> earn(@PathVariable("memberId") String memberId, HttpServletRequest request)
            throws IOException, HttpMediaTypeNotSupportedException {
        Command command = parse(memberId, request);
        return respond(handler.earn(memberId, command.commandId(), command.points(), command.reason(),
                command.expectedVersion()));
    }

    /**
     * Redeems points.
     *
     * @param memberId the member id from the path
     * @param request  the servlet request (media type and body are read here, strictly)
     * @return 201 with the new event, or 200 with {@code Idempotent-Replay: true} for a replay
     * @throws IOException                        when the body stream cannot be read
     * @throws HttpMediaTypeNotSupportedException for a media type other than JSON in UTF-8 (answered as 415)
     */
    @PostMapping("/{memberId}/redeem")
    public ResponseEntity<String> redeem(@PathVariable("memberId") String memberId, HttpServletRequest request)
            throws IOException, HttpMediaTypeNotSupportedException {
        Command command = parse(memberId, request);
        return respond(handler.redeem(memberId, command.commandId(), command.points(), command.reason(),
                command.expectedVersion()));
    }

    /** The shape-checked request: everything the handler needs, nothing it must validate again for the HTTP shape. */
    private record Command(String commandId, long points, String reason, Integer expectedVersion) {
    }

    private static Command parse(String memberId, HttpServletRequest request)
            throws IOException, HttpMediaTypeNotSupportedException {
        ApiJson.requireJsonUtf8(request.getContentType());
        JsonNode root = ApiJson.parseObject(ApiJson.readBody(request.getInputStream()));
        ApiJson.requireOnlyFields(root, FIELDS);
        String commandId = ApiJson.requiredText(root, "commandId");
        if (!WalletRules.validCommandId(commandId)) {
            throw ApiJson.invalid("commandId must match [A-Za-z0-9_-]{1,64}");
        }
        long points = ApiJson.requiredLong(root, "points");
        String reason = ApiJson.optionalText(root, "reason");
        if (reason == null) {
            reason = WalletRules.DEFAULT_REASON;
        } else if (!WalletRules.validReason(reason)) {
            throw ApiJson.invalid("reason must match [A-Za-z0-9 _.-]{1,40}");
        }
        Integer expectedVersion = ApiJson.optionalNonNegativeInt(root, "expectedVersion");
        if (!WalletRules.validMemberId(memberId)) {
            throw ApiJson.invalid("the member id must match M[0-9]{1,6}");
        }
        return new Command(commandId, points, reason, expectedVersion);
    }

    private ResponseEntity<String> respond(CommandResult result) {
        StoredEvent event = result.event();
        long points = switch (serde.toDomain(event)) {
            case PointsEarned earned -> earned.points();
            case PointsRedeemed redeemed -> redeemed.points();
        };
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", event.memberId());
        body.put("eventId", event.eventId());
        body.put("version", event.version());
        body.put("type", event.type());
        body.put("points", points);
        body.put("balance", result.balanceAfter());
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(result.replay() ? HttpStatus.OK : HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_JSON);
        if (result.replay()) {
            builder.header("Idempotent-Replay", "true");
        }
        return builder.body(ApiJson.write(body));
    }
}
