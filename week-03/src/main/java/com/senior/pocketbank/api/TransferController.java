package com.senior.pocketbank.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.domain.TransferCommand;
import com.senior.pocketbank.domain.TransferResult;
import com.senior.pocketbank.service.TransferService;

/**
 * The production transfer endpoint. Always uses the options built from the application properties (EngineConfig refused unsafe
 * defaults at startup); the per-request lab options exist only on {@code /lab/transfers}. Idempotent per {@code Idempotency-Key}.
 */
@RestController
public class TransferController {

    /**
     * Request body. Wrapper types so a missing field is {@code null} and can be rejected with 400; {@code amountMinor} is an
     * untyped {@code Object} on purpose so {@link Ids#transferCommand} can accept only a true JSON integer (no 500.9 or "50000").
     */
    public record TransferRequest(String from, String to, Object amountMinor) {
    }

    /** Response body; field order is part of the contract. */
    public record TransferResponse(
            String transferId, String from, String to, long amountMinor, long fromBalanceMinor, long toBalanceMinor,
            boolean replayed, int attempts) {

        static TransferResponse of(TransferResult result) {
            return new TransferResponse(
                    result.transferId(), result.from(), result.to(), result.amountMinor(), result.fromBalanceMinor(),
                    result.toBalanceMinor(), result.replayed(), result.attempts());
        }
    }

    private final TransferService transfers;

    public TransferController(TransferService transfers) {
        this.transfers = transfers;
    }

    /** 201 for a new transfer, 200 when the same key replays an earlier one. */
    @PostMapping("/transfers")
    public ResponseEntity<TransferResponse> transfer(
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody(required = false) TransferRequest body) {
        if (body == null) {
            throw new ApiException(400, "invalid_request", "a JSON body {from, to, amountMinor} is required");
        }
        TransferCommand command = Ids.transferCommand(idempotencyKey, body.from(), body.to(), body.amountMinor());
        TransferResult result = transfers.transfer(command, transfers.defaultOptions());
        return ResponseEntity.status(result.replayed() ? 200 : 201).body(TransferResponse.of(result));
    }
}
