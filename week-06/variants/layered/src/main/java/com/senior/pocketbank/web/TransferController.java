package com.senior.pocketbank.web;

import java.io.IOException;
import java.util.function.Supplier;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.model.IdempotencyRaceException;
import com.senior.pocketbank.model.Ids;
import com.senior.pocketbank.model.PocketBankException;
import com.senior.pocketbank.model.TransferCommand;
import com.senior.pocketbank.model.TransferFailedException;
import com.senior.pocketbank.model.TransferResult;
import com.senior.pocketbank.service.TransferService;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.json.JsonMapper;

/**
 * Transfers ({@code /api/v1/transfers}); architectural role: thin controller of the WEB layer. It parses the HTTP shape
 * (media type, strict JSON, header) and calls the service layer, nothing else.
 *
 * <p>Check order: media type, JSON shape, header {@code Idempotency-Key} present then valid, then the service (amount
 * range, same account, and inside its transaction the idempotency lookup, accounts, funds).
 *
 * <p>Why a catch lives here: {@code TransferService.transfer} is a declarative transaction, so after the idempotency race
 * exception left that proxy the transaction is rolled back and finished. Re-reading the key needs a NEW transaction, which
 * can only be started from outside the proxy. In this variant that "outer" caller is the controller; the other variants
 * own the same step inside their use case, because their transaction is an explicit call.
 *
 * <p>Any unexpected exception from the service is wrapped into the model's TransferFailedException, so the client sees
 * 500 {@code transfer_failed} and never an exception class or a stack.
 */
@RestController
@RequestMapping("/api/v1")
public class TransferController {

    private final TransferService transfers;
    private final StrictBodyReader reader;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param transfers the service layer's transfer service
     * @param reader    strict body reader
     * @param mapper    the single web-layer mapper
     */
    public TransferController(TransferService transfers, StrictBodyReader reader, JsonMapper mapper) {
        this.transfers = transfers;
        this.reader = reader;
        this.mapper = mapper;
    }

    /** Creates a transfer (201) or answers a replay (200 with {@code Idempotent-Replay: true}). */
    @PostMapping("/transfers")
    public ResponseEntity<String> create(
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            HttpServletRequest request) throws IOException {
        TransferRequest body = reader.readTransferRequest(request);
        String idempotencyKey = checkKey(key);
        TransferCommand command = new TransferCommand(idempotencyKey, body.fromAccount(), body.toAccount(), body.amountMinor());

        TransferResult result = guarded(() -> executeWithRaceRecovery(command));
        Responses.TransferView view = Responses.TransferView.from(result.transfer());
        if (result.replayed()) {
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).header("Idempotent-Replay", "true")
                    .body(mapper.writeValueAsString(view));
        }
        return ResponseEntity.status(201).contentType(MediaType.APPLICATION_JSON)
                .header("Location", "/api/v1/transfers/" + view.transferId())
                .body(mapper.writeValueAsString(view));
    }

    /** One stored transfer. */
    @GetMapping("/transfers/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return Responses.ok(mapper, Responses.TransferView.from(transfers.find(id)));
    }

    private TransferResult executeWithRaceRecovery(TransferCommand command) {
        try {
            return transfers.transfer(command);
        } catch (IdempotencyRaceException race) {
            return transfers.replayAfterRace(command);
        }
    }

    /** Lets web and business failures through unchanged and wraps everything else as a transfer failure. */
    private static TransferResult guarded(Supplier<TransferResult> work) {
        try {
            return work.get();
        } catch (PocketBankException | ApiException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new TransferFailedException(e);
        }
    }

    private static String checkKey(String key) {
        if (key == null) {
            throw ApiException.idempotencyKeyRequired();
        }
        if (!Ids.isIdempotencyKey(key)) {
            throw ApiException.invalidIdempotencyKey();
        }
        return key;
    }
}
