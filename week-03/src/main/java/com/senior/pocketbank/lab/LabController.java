package com.senior.pocketbank.lab;

import java.util.Arrays;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.api.ApiException;
import com.senior.pocketbank.api.Ids;
import com.senior.pocketbank.config.PocketBankProperties;
import com.senior.pocketbank.domain.FailAt;
import com.senior.pocketbank.domain.Isolation;
import com.senior.pocketbank.domain.LockOrder;
import com.senior.pocketbank.domain.Strategy;
import com.senior.pocketbank.domain.TransferCommand;
import com.senior.pocketbank.domain.TransferOptions;
import com.senior.pocketbank.domain.TransferResult;
import com.senior.pocketbank.port.TransferEngine;
import com.senior.pocketbank.service.TransferService;

/**
 * LAB-ONLY endpoints: transfers with per-request strategy, isolation, lock order, gap and injected failure; the isolation probe;
 * the statement-plan query; the adapter capabilities. The whole controller exists only when {@code pocketbank.lab.enabled=true}
 * (otherwise these paths answer 404), the server is bound to 127.0.0.1, and there is no token (same posture as Week 02).
 */
@RestController
@ConditionalOnProperty(prefix = "pocketbank.lab", name = "enabled", havingValue = "true")
public class LabController {

    private static final int MAX_GAP_MS = 2000;
    private static final int MAX_STATEMENT_LIMIT = 1000;

    /**
     * Request body of {@code /lab/transfers}: the {@code /transfers} body plus optional lab fields (enum-like ones as strings).
     * {@code amountMinor} is an untyped {@code Object} so {@link Ids#transferCommand} accepts only a true JSON integer.
     */
    public record LabTransferRequest(
            String from, String to, Object amountMinor, String strategy, String isolation, String lockOrder, Integer gapMs,
            String failAt, Boolean transactional) {
    }

    /** Response of {@code /lab/transfers}: the {@code /transfers} response plus the options that were used. */
    public record LabTransferResponse(
            String transferId, String from, String to, long amountMinor, long fromBalanceMinor, long toBalanceMinor,
            boolean replayed, int attempts, String strategy, String isolation, String lockOrder) {
    }

    /** Response of {@code /lab/statement}. */
    public record StatementResponse(String variant, String account, int rows, long serverNanos) {
    }

    /** Response of {@code /lab/persistence}. */
    public record PersistenceResponse(String persistence, List<String> supportedStrategies, boolean supportsNonTransactional) {
    }

    private final TransferService transfers;
    private final IsolationProbe probe;
    private final JdbcClient jdbc;
    private final PocketBankProperties props;

    public LabController(TransferService transfers, IsolationProbe probe, JdbcClient jdbc, PocketBankProperties props) {
        this.transfers = transfers;
        this.probe = probe;
        this.jdbc = jdbc;
        this.props = props;
    }

    /** Same validation, retry and status mapping as {@code /transfers} (201 first commit, 200 replay) plus the lab options. */
    @PostMapping("/lab/transfers")
    public ResponseEntity<LabTransferResponse> transfer(
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody(required = false) LabTransferRequest body) {
        if (body == null) {
            throw new ApiException(400, "invalid_request", "a JSON body {from, to, amountMinor, ...} is required");
        }
        TransferCommand command = Ids.transferCommand(idempotencyKey, body.from(), body.to(), body.amountMinor());
        Strategy strategy = parse(Strategy.class, body.strategy(), Strategy.CONDITIONAL_UPDATE, "strategy");
        Isolation isolation = parse(Isolation.class, body.isolation(), Isolation.READ_COMMITTED, "isolation");
        LockOrder lockOrder = parse(LockOrder.class, body.lockOrder(), LockOrder.ID, "lockOrder");
        FailAt failAt = parse(FailAt.class, body.failAt(), FailAt.NONE, "failAt");
        int gapMs = body.gapMs() == null ? 0 : body.gapMs();
        if (gapMs < 0 || gapMs > MAX_GAP_MS) {
            throw new ApiException(400, "invalid_request", "gapMs must be 0.." + MAX_GAP_MS);
        }
        boolean transactional = body.transactional() == null || body.transactional();

        TransferEngine engine = transfers.engine();
        if (!engine.supportedStrategies().contains(strategy)) {
            throw new ApiException(400, "unsupported_option",
                    "strategy " + strategy + " is not supported by the " + engine.name() + " adapter");
        }
        if (!transactional && !engine.supportsNonTransactional()) {
            throw new ApiException(400, "unsupported_option",
                    "transactional=false is not supported by the " + engine.name() + " adapter");
        }

        TransferOptions options = new TransferOptions(strategy, isolation, lockOrder, gapMs, failAt, transactional);
        TransferResult result = transfers.transfer(command, options);
        // MongoDB ignores lockOrder (and reports isolation SNAPSHOT in result.isolation()); say so instead of echoing the request.
        String lockOrderReported = "mongo".equals(engine.name()) ? "IGNORED" : lockOrder.name();
        LabTransferResponse response = new LabTransferResponse(
                result.transferId(), result.from(), result.to(), result.amountMinor(), result.fromBalanceMinor(),
                result.toBalanceMinor(), result.replayed(), result.attempts(), strategy.name(), result.isolation(),
                lockOrderReported);
        return ResponseEntity.status(result.replayed() ? 200 : 201).body(response);
    }

    /** Two threads, two connections, barriers; JDBC and JPA modes only (both use PostgreSQL). */
    @GetMapping("/lab/isolation-probe")
    public IsolationProbe.Result isolationProbe(
            @RequestParam(name = "scenario") String scenario,
            @RequestParam(name = "isolation", required = false) String isolation) {
        if ("mongo".equals(transfers.engine().name())) {
            throw new ApiException(400, "unsupported_option", "the isolation probe needs the PostgreSQL adapters (jdbc or jpa)");
        }
        if (!"non-repeatable-read".equals(scenario) && !"write-skew".equals(scenario)) {
            throw new ApiException(400, "invalid_request", "scenario must be non-repeatable-read or write-skew");
        }
        Isolation level = parse(Isolation.class, isolation, Isolation.READ_COMMITTED, "isolation");
        return probe.run(scenario, level);
    }

    /**
     * Runs the statement-plan query against the indexed or the unindexed copy created by {@code scripts/seed-plan-lab.sh}.
     * {@code serverNanos} is measured by the application around the statement (JDBC round trip on loopback included); the
     * PostgreSQL execution time itself is what {@code EXPLAIN (ANALYZE, BUFFERS)} reports (scripts/db.sh plan).
     */
    @GetMapping("/lab/statement")
    public StatementResponse statement(
            @RequestParam(name = "account") String account,
            @RequestParam(name = "variant", required = false) String variantText,
            @RequestParam(name = "limit", required = false) String limitText) {
        // Parsed here (not by Spring defaultValue) so that an empty value is a 400 instead of silently meaning the default.
        String variant = variantText == null ? "indexed" : variantText;
        // The table name comes from this fixed whitelist, never from the client string.
        String table = switch (variant) {
            case "indexed" -> "plan_entries_idx";
            case "unindexed" -> "plan_entries_noidx";
            default -> throw new ApiException(400, "invalid_request", "variant must be indexed or unindexed");
        };
        String accountId = Ids.account(account, "account");
        int limit = Ids.optionalInt(limitText, 20, 1, MAX_STATEMENT_LIMIT, "limit");
        Boolean seeded = jdbc.sql("SELECT to_regclass(:name) IS NOT NULL").param("name", table).query(Boolean.class).single();
        if (seeded == null || !seeded) {
            throw new ApiException(404, "plan_lab_not_seeded", "the plan lab tables do not exist: run scripts/seed-plan-lab.sh");
        }
        long started = System.nanoTime();
        List<Long> ids = jdbc.sql("SELECT id FROM " + table + " WHERE account_id = :a ORDER BY id DESC LIMIT :limit")
                .param("a", accountId)
                .param("limit", Integer.valueOf(limit))
                .query(Long.class)
                .list();
        long elapsed = System.nanoTime() - started;
        return new StatementResponse(variant, accountId, ids.size(), elapsed);
    }

    @GetMapping("/lab/persistence")
    public PersistenceResponse persistence() {
        TransferEngine engine = transfers.engine();
        List<String> strategies = Arrays.stream(Strategy.values())
                .filter(engine.supportedStrategies()::contains)
                .map(Strategy::name)
                .toList();
        return new PersistenceResponse(props.persistence(), strategies, engine.supportsNonTransactional());
    }

    /** Strict, case-sensitive enum parsing; an unknown value is a 400 that does not echo the client's text. */
    private static <E extends Enum<E>> E parse(Class<E> type, String value, E fallback, String field) {
        if (value == null) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            throw new ApiException(400, "invalid_request",
                    field + " must be one of " + Arrays.toString(type.getEnumConstants()));
        }
    }
}
