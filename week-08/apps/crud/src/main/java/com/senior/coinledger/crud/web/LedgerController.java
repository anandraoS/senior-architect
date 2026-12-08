package com.senior.coinledger.crud.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.coinledger.crud.LedgerException;
import com.senior.coinledger.crud.LedgerService;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Role: controller of {@code /api/v1} in the CRUD baseline: the two commands and the queries of the shared contract. Thin: it
 * checks the HTTP shape (media type, strict JSON, id patterns), calls {@link LedgerService} and writes the answer as text so
 * field order and status are under its control. Failures are thrown and answered by {@link ApiExceptionHandler}.
 *
 * <p>Order of checks: media type 415; body shape, ids, reason, expectedVersion 400; then the service (points 422, redeem
 * for an unknown member 404, insufficient points 422).
 *
 * <p>BASELINE FLAWS visible here: {@code commandId} and {@code expectedVersion} are validated and then IGNORED (no
 * idempotency, no version check; the header {@code Idempotent-Replay} is never sent); {@code asOfVersion} answers 501
 * {@code not_supported} (no time travel); {@code /balance} and {@code /history} read the same mutable row as {@code /wallet}
 * and are never stale because there is no projection.
 */
@RestController
@RequestMapping("/api/v1")
public class LedgerController {

    private static final Pattern AS_OF_VERSION = Pattern.compile("[0-9]{1,18}");

    private final LedgerService service;

    /**
     * Creates the controller.
     *
     * @param service the ledger service
     */
    public LedgerController(LedgerService service) {
        this.service = service;
    }

    /**
     * Earns points.
     *
     * @param memberId the member id from the path
     * @param request  the servlet request (the body is read here, strictly)
     * @return 201 with the receipt
     * @throws IOException when the body cannot be read
     */
    @PostMapping("/members/{memberId}/earn")
    public ResponseEntity<String> earn(@PathVariable("memberId") String memberId, HttpServletRequest request)
            throws IOException {
        return command(memberId, request, true);
    }

    /**
     * Redeems points.
     *
     * @param memberId the member id from the path
     * @param request  the servlet request (the body is read here, strictly)
     * @return 201 with the receipt
     * @throws IOException when the body cannot be read
     */
    @PostMapping("/members/{memberId}/redeem")
    public ResponseEntity<String> redeem(@PathVariable("memberId") String memberId, HttpServletRequest request)
            throws IOException {
        return command(memberId, request, false);
    }

    /**
     * Lists the members that have at least one transaction.
     *
     * @return 200 {@code {"members":[...]}}
     */
    @GetMapping("/members")
    public ResponseEntity<String> members() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("members", service.members());
        return json(200, body);
    }

    /**
     * The balance row (never stale in the baseline).
     *
     * @param memberId   the member id from the path
     * @param asOfVersion optional past version; the baseline cannot answer it
     * @return 200 {@code {"memberId","balance","version"}}
     */
    @GetMapping("/members/{memberId}/wallet")
    public ResponseEntity<String> wallet(@PathVariable("memberId") String memberId,
                                         @RequestParam(name = "asOfVersion", required = false) String asOfVersion) {
        if (asOfVersion != null) {
            if (!AS_OF_VERSION.matcher(asOfVersion).matches()) {
                throw LedgerException.invalidRequest("asOfVersion must be a non-negative integer");
            }
            service.wallet(memberId); // an unknown member is 404 before 501, as in the event-sourced app
            // BASELINE FLAW (no time travel): only the present is stored, no past balance can be answered.
            throw LedgerException.notSupported();
        }
        LedgerService.WalletView wallet = service.wallet(memberId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", wallet.memberId());
        body.put("balance", wallet.balance());
        body.put("version", wallet.version());
        return json(200, body);
    }

    /**
     * The balance in the shape of the read-model query. The baseline has no read model: the same row is read and
     * {@code asOfVersion} equals {@code headVersion}, {@code stale} is always false.
     *
     * @param memberId the member id from the path
     * @return 200 {@code {"memberId","balance","asOfVersion","headVersion","stale"}}
     */
    @GetMapping("/members/{memberId}/balance")
    public ResponseEntity<String> balance(@PathVariable("memberId") String memberId) {
        LedgerService.WalletView wallet = service.wallet(memberId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", wallet.memberId());
        body.put("balance", wallet.balance());
        body.put("asOfVersion", wallet.version());
        body.put("headVersion", wallet.version());
        body.put("stale", false);
        return json(200, body);
    }

    /**
     * The transaction rows as they are stored now (they can have been rewritten, see the lab edit).
     *
     * @param memberId the member id from the path
     * @return 200 with the entries ordered by version
     */
    @GetMapping("/members/{memberId}/history")
    public ResponseEntity<String> history(@PathVariable("memberId") String memberId) {
        List<LedgerService.HistoryRow> rows = service.history(memberId);
        List<Map<String, Object>> entries = new ArrayList<>();
        for (LedgerService.HistoryRow row : rows) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("version", row.version());
            entry.put("eventId", row.transactionId());
            entry.put("type", row.type());
            entry.put("points", row.points());
            entry.put("reason", row.reason());
            entry.put("recordedAt", row.recordedAt());
            entry.put("balanceAfter", row.balanceAfter());
            entries.add(entry);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", memberId);
        body.put("asOfVersion", rows.size());
        body.put("headVersion", rows.size());
        body.put("stale", false);
        body.put("entries", entries);
        return json(200, body);
    }

    private ResponseEntity<String> command(String memberId, HttpServletRequest request, boolean earn)
            throws IOException {
        ApiJson.requireJsonUtf8(request.getContentType());
        ApiJson.CommandBody command = ApiJson.parseCommand(ApiJson.readLimited(request.getInputStream()));
        if (!LedgerService.validMemberId(memberId)) {
            throw LedgerException.invalidRequest("the member id does not match its pattern");
        }
        // BASELINE FLAW (no idempotency, no version check): commandId and expectedVersion were validated above and are
        // passed on only to be ignored by the service; the same command twice is applied twice.
        LedgerService.Receipt receipt = earn
                ? service.earn(memberId, command.commandId(), command.points(), command.reason(), command.expectedVersion())
                : service.redeem(memberId, command.commandId(), command.points(), command.reason(),
                        command.expectedVersion());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("memberId", receipt.memberId());
        body.put("eventId", receipt.transactionId());
        body.put("version", receipt.version());
        body.put("type", receipt.type());
        body.put("points", receipt.points());
        body.put("balance", receipt.balance());
        return json(201, body);
    }

    private static ResponseEntity<String> json(int status, Object body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(ApiJson.write(body));
    }
}
