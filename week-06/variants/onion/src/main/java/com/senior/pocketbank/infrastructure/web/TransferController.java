package com.senior.pocketbank.infrastructure.web;

import java.io.IOException;
import java.util.Set;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.application.TransferApplicationService;
import com.senior.pocketbank.application.TransferCommand;
import com.senior.pocketbank.application.TransferResult;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Infrastructure (web adapter): {@code POST /api/v1/transfers} and {@code GET /api/v1/transfers/{id}}. A thin controller:
 * it checks the HTTP shape (media type, strict JSON), builds one command for the application service and maps the result to
 * a status and headers (201 created, 200 with {@code Idempotent-Replay: true} for a replay).
 *
 * <p>Order of checks in the controller: media type, then the JSON shape, then the Idempotency-Key header (judged inside the
 * application service), so a malformed body is reported before a bad key.
 */
@RestController
@RequestMapping("/api/v1")
public class TransferController {

    private static final Set<String> FIELDS = Set.of("fromAccount", "toAccount", "amountMinor");

    private final TransferApplicationService transfers;
    private final BodyReader reader;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param transfers the transfer use case
     * @param mapper    the single web-layer mapper
     */
    public TransferController(TransferApplicationService transfers, JsonMapper mapper) {
        this.transfers = transfers;
        this.reader = new BodyReader(mapper);
        this.mapper = mapper;
    }

    /**
     * Creates a transfer, or replays an earlier identical request.
     *
     * @param key     the Idempotency-Key header, null when absent
     * @param request the request (the body is read here, strictly)
     * @return 201 with the transfer, or 200 with the stored transfer and {@code Idempotent-Replay: true}
     * @throws IOException when the body stream fails
     */
    @PostMapping("/transfers")
    public ResponseEntity<String> create(
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            HttpServletRequest request) throws IOException {
        reader.requireJson(request);
        JsonNode root = reader.readObject(reader.readBytes(request), FIELDS);
        String from = BodyReader.requiredString(root, "fromAccount");
        String to = BodyReader.requiredString(root, "toAccount");
        long amount = BodyReader.requiredInteger(root, "amountMinor");

        TransferResult result = transfers.transfer(new TransferCommand(key, from, to, amount));
        if (result.replayed()) {
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).header("Idempotent-Replay", "true")
                    .body(mapper.writeValueAsString(result.transfer()));
        }
        return Responses.json(mapper, 201, result.transfer());
    }

    /**
     * One stored transfer.
     *
     * @param id the transfer id (404 when ill-formed or unknown)
     * @return 200 with the transfer
     */
    @GetMapping("/transfers/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return Responses.ok(mapper, transfers.get(id));
    }
}
