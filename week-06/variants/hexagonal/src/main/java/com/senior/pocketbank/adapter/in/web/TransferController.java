package com.senior.pocketbank.adapter.in.web;

import com.senior.pocketbank.application.port.in.QueryTransferUseCase;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;

import jakarta.servlet.http.HttpServletRequest;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.json.JsonMapper;

/**
 * Driving adapter for the transfer endpoints. It calls ONLY the input ports {@link TransferMoneyUseCase} and
 * {@link QueryTransferUseCase}; the transaction around the first one is added by the composition root, invisible here.
 *
 * <p>Order of the HTTP-level checks: media type, then the strict JSON shape (a malformed body is judged BEFORE the header);
 * the key header and the business rules are judged by the use case.
 */
@RestController
@RequestMapping("/api/v1")
public class TransferController {

    private static final int MAX_BODY_BYTES = 4096;

    private final TransferMoneyUseCase transferMoney;
    private final QueryTransferUseCase queryTransfer;
    private final TransferRequestParser parser;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param transferMoney the input port that moves money
     * @param queryTransfer the input port that reads a transfer
     * @param mapper        the single strict web mapper
     */
    public TransferController(TransferMoneyUseCase transferMoney, QueryTransferUseCase queryTransfer, JsonMapper mapper) {
        this.transferMoney = transferMoney;
        this.queryTransfer = queryTransfer;
        this.parser = new TransferRequestParser(mapper);
        this.mapper = mapper;
    }

    /**
     * {@code POST /api/v1/transfers}: 201 for a new transfer, 200 with {@code Idempotent-Replay: true} for a replay.
     *
     * @param key     the Idempotency-Key header, null when missing
     * @param request the servlet request (the body is read here, strictly)
     * @return the transfer
     * @throws IOException when the body cannot be read
     */
    @PostMapping("/transfers")
    public ResponseEntity<String> create(
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            HttpServletRequest request) throws IOException {
        TransferRequestParser.requireJsonContentType(request.getContentType());
        TransferMoneyUseCase.Command command = parser.parse(readBody(request), key);
        TransferMoneyUseCase.Result result = transferMoney.transfer(command);
        String body = mapper.writeValueAsString(result.transfer());
        if (result.replayed()) {
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).header("Idempotent-Replay", "true").body(body);
        }
        return ResponseEntity.status(201).contentType(MediaType.APPLICATION_JSON).body(body);
    }

    /**
     * {@code GET /api/v1/transfers/{id}}.
     *
     * @param id the transfer id
     * @return the transfer
     */
    @GetMapping("/transfers/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return JsonResponses.ok(mapper, queryTransfer.getTransfer(id));
    }

    private static byte[] readBody(HttpServletRequest request) throws IOException {
        try (InputStream in = request.getInputStream()) {
            byte[] bytes = in.readNBytes(MAX_BODY_BYTES + 1);
            if (bytes.length > MAX_BODY_BYTES) {
                throw ApiException.invalidRequest("the request body is too large");
            }
            return bytes;
        }
    }
}
