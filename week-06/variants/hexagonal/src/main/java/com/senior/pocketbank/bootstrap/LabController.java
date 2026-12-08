package com.senior.pocketbank.bootstrap;

import com.senior.pocketbank.adapter.in.web.ApiException;
import com.senior.pocketbank.adapter.in.web.JsonResponses;
import com.senior.pocketbank.adapter.out.fault.LabFaultAdapter;
import com.senior.pocketbank.application.port.out.FailurePoint;
import com.senior.pocketbank.application.port.out.FixturePort;
import com.senior.pocketbank.domain.Fixture;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.json.JsonMapper;

/**
 * Driving adapter for the lab endpoints, present only with {@code pocketbank.lab.enabled=true} (loopback only, no token:
 * never enable it outside a lab). It lives in the composition root because it needs the lab-only collaborators (the fault
 * adapter, the fixture port, the transaction mechanism and the effective settings) that no input port exposes.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "pocketbank.lab.enabled", havingValue = "true")
public class LabController {

    /** The placement statement of this variant, exactly as the shared names of the week fix it. */
    static final String TRANSACTION_PLACEMENT = "decorator on the input port, applied in the composition root";

    private final LabFaultAdapter faults;
    private final FixturePort fixture;
    private final TransactionExecutor executor;
    private final PocketBankProperties props;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param faults   the failure-injection adapter
     * @param fixture  the fixture reset port
     * @param executor the transaction mechanism (the reset runs in one transaction)
     * @param props    effective settings
     * @param mapper   the single strict web mapper
     */
    public LabController(LabFaultAdapter faults, FixturePort fixture, TransactionExecutor executor,
                         PocketBankProperties props, JsonMapper mapper) {
        this.faults = faults;
        this.fixture = fixture;
        this.executor = executor;
        this.props = props;
        this.mapper = mapper;
    }

    /**
     * Body of {@code POST /lab/reset}.
     *
     * @param status   always {@code reset}
     * @param accounts number of fixture accounts
     */
    public record ResetResult(String status, int accounts) {
    }

    /**
     * Body of {@code POST /lab/failure}.
     *
     * @param failureAt the armed failure point
     */
    public record FailureResult(String failureAt) {
    }

    /**
     * Body of {@code GET /lab/info}.
     *
     * @param variant              always {@code hexagonal}
     * @param persistence          {@code jdbc} or {@code memory}
     * @param transactionPlacement where the transaction is placed
     * @param failureAt            the armed failure point
     * @param labEnabled           always true here
     */
    public record InfoResult(String variant, String persistence, String transactionPlacement, String failureAt,
                             boolean labEnabled) {
    }

    /**
     * {@code POST /lab/reset}: restores the fixture in one transaction and disarms the failure point.
     *
     * @return the reset result
     */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        executor.inTransaction(() -> {
            fixture.resetToFixture();
            return Boolean.TRUE;
        });
        faults.arm(FailurePoint.NONE);
        return JsonResponses.ok(mapper, new ResetResult("reset", Fixture.accounts().size()));
    }

    /**
     * {@code POST /lab/failure?at=NONE|AFTER_DEBIT|AFTER_CREDIT}.
     *
     * @param at the failure point name
     * @return the armed point
     */
    @PostMapping("/failure")
    public ResponseEntity<String> failure(@RequestParam(value = "at", required = false) String at) {
        FailurePoint point;
        try {
            point = FailurePoint.valueOf(at == null ? "" : at);
        } catch (IllegalArgumentException e) {
            throw ApiException.invalidRequest("at must be NONE, AFTER_DEBIT or AFTER_CREDIT");
        }
        faults.arm(point);
        return JsonResponses.ok(mapper, new FailureResult(point.name()));
    }

    /**
     * {@code GET /lab/info}.
     *
     * @return what this variant is and how it is configured
     */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        return JsonResponses.ok(mapper, new InfoResult("hexagonal", props.persistence(), TRANSACTION_PLACEMENT,
                faults.armed().name(), props.lab().enabled()));
    }
}
