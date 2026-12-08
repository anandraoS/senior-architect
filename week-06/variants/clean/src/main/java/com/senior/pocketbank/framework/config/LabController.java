package com.senior.pocketbank.framework.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.adapter.web.ApiErrors;
import com.senior.pocketbank.adapter.web.Responses;
import com.senior.pocketbank.entity.Fixture;
import com.senior.pocketbank.usecase.FailurePoint;
import com.senior.pocketbank.usecase.FixtureGateway;
import com.senior.pocketbank.usecase.TransactionBoundary;

import tools.jackson.databind.json.JsonMapper;

/**
 * Framework ring: the lab endpoints {@code /lab/**} (reset, failure injection, info). The class exists only when
 * {@code pocketbank.lab.enabled=true}; otherwise nothing is mapped under {@code /lab} and every request answers 404
 * {@code not_found}. It lives in the outermost ring because it is tooling for the lab, not a use case: it drives the
 * {@link FixtureGateway} and the {@link LabFaultPoint} directly. Loopback binding is enforced by {@link StartupChecks}.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "pocketbank.lab.enabled", havingValue = "true")
public class LabController {

    /** The variant name reported by {@code /lab/info}. */
    static final String VARIANT = "clean";

    /** Where this variant puts the transaction scope; exact text shared with the contract suite. */
    static final String TRANSACTION_PLACEMENT = "use case calls the TransactionBoundary port (owned by the use-case ring)";

    private final PocketBankProperties props;
    private final FixtureGateway fixtures;
    private final TransactionBoundary transactions;
    private final LabFaultPoint faults;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param props        the bound properties
     * @param fixtures     the lab reset gateway of the active persistence
     * @param transactions the transaction scope of the active persistence
     * @param faults       the failure-injection bean
     * @param mapper       the single web-layer mapper
     */
    public LabController(PocketBankProperties props, FixtureGateway fixtures, TransactionBoundary transactions,
                         LabFaultPoint faults, JsonMapper mapper) {
        this.props = props;
        this.fixtures = fixtures;
        this.transactions = transactions;
        this.faults = faults;
        this.mapper = mapper;
    }

    /**
     * Body of {@code POST /lab/reset}.
     *
     * @param status   always {@code reset}
     * @param accounts number of fixture accounts restored
     */
    public record ResetBody(String status, int accounts) {
    }

    /**
     * Body of {@code POST /lab/failure}.
     *
     * @param failureAt the armed point after the call
     */
    public record FailureBody(String failureAt) {
    }

    /**
     * Body of {@code GET /lab/info}.
     *
     * @param variant              always {@code clean}
     * @param persistence          {@code memory} or {@code jdbc}
     * @param transactionPlacement where this variant puts the transaction scope
     * @param failureAt            the armed point
     * @param labEnabled           always true here (the controller exists only in lab mode)
     */
    public record InfoBody(String variant, String persistence, String transactionPlacement, String failureAt,
                           boolean labEnabled) {
    }

    /**
     * Restores the fixture and disarms the failure point.
     *
     * @return 200 {@code {"status":"reset","accounts":2}}
     */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        transactions.execute(() -> {
            fixtures.reset();
            return Boolean.TRUE;
        });
        faults.arm(FailurePoint.NONE);
        return Responses.ok(mapper, new ResetBody("reset", Fixture.accounts().size()));
    }

    /**
     * Arms or disarms the failure point.
     *
     * @param at NONE, AFTER_DEBIT or AFTER_CREDIT (exact spelling)
     * @return 200 {@code {"failureAt":"..."}}; 400 invalid_request for any other value, the point is then unchanged
     */
    @PostMapping("/failure")
    public ResponseEntity<String> failure(@RequestParam(value = "at", required = false) String at) {
        FailurePoint requested = null;
        for (FailurePoint candidate : FailurePoint.values()) {
            if (candidate.name().equals(at)) {
                requested = candidate;
            }
        }
        if (requested == null) {
            throw ApiErrors.invalidRequestParameter();
        }
        faults.arm(requested);
        return Responses.ok(mapper, new FailureBody(requested.name()));
    }

    /**
     * Describes the running variant.
     *
     * @return 200 with variant, persistence, transaction placement, armed failure point and lab flag
     */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        return Responses.ok(mapper, new InfoBody(VARIANT, props.persistence(), TRANSACTION_PLACEMENT,
                faults.current().name(), props.labEnabled()));
    }
}
