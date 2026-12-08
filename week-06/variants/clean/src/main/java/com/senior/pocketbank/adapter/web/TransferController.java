package com.senior.pocketbank.adapter.web;

import java.io.IOException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.usecase.GetTransfer;
import com.senior.pocketbank.usecase.TransferMoney;
import com.senior.pocketbank.usecase.TransferRequest;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.json.JsonMapper;

/**
 * Interface adapter (web), controller of {@code /api/v1/transfers}. Thin: it checks the HTTP shape (media type, JSON,
 * header presence), builds a {@link TransferRequest}, hands it to the {@link TransferMoney} input boundary together with a
 * fresh {@link TransferPresenter}, and returns what the presenter collected. It knows no rule of the transfer.
 *
 * <p>Check order (the contract): media type, JSON shape, header presence; the key FORMAT, the amount range and everything
 * after are the use case's. A malformed body is therefore judged before the key.
 */
@RestController
@RequestMapping("/api/v1")
public class TransferController {

    private final TransferMoney transferMoney;
    private final GetTransfer getTransfer;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param transferMoney the input boundary of the transfer use case
     * @param getTransfer   the read use case
     * @param mapper        the single web-layer mapper
     */
    public TransferController(TransferMoney transferMoney, GetTransfer getTransfer, JsonMapper mapper) {
        this.transferMoney = transferMoney;
        this.getTransfer = getTransfer;
        this.mapper = mapper;
    }

    /**
     * Executes a transfer: 201 with the new transfer, or 200 with {@code Idempotent-Replay: true} for a replay.
     *
     * @param request the servlet request (the body is read here, strictly)
     * @return the reply built by the presenter
     * @throws IOException when the body cannot be read
     */
    @PostMapping("/transfers")
    public ResponseEntity<String> create(HttpServletRequest request) throws IOException {
        RequestBodies.requireJsonContentType(request.getContentType());
        RequestBodies.TransferBody body = RequestBodies.parseTransfer(mapper, RequestBodies.readLimited(request.getInputStream()));
        String key = request.getHeader("Idempotency-Key");
        if (key == null) {
            throw ApiErrors.idempotencyKeyRequired();
        }
        TransferPresenter presenter = new TransferPresenter(mapper);
        transferMoney.execute(new TransferRequest(key, body.fromAccount(), body.toAccount(), body.amountMinor()), presenter);
        return Responses.of(presenter.reply());
    }

    /**
     * One stored transfer.
     *
     * @param id the transfer id
     * @return 200 with the transfer, or 404 transfer_not_found
     */
    @GetMapping("/transfers/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return Responses.ok(mapper, Views.transfer(getTransfer.execute(id)));
    }
}
