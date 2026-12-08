package com.senior.pocketbank.web;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.config.LabFaultPoint;
import com.senior.pocketbank.config.PocketBankProperties;
import com.senior.pocketbank.service.AccountService;
import com.senior.pocketbank.service.FailurePoint;

import tools.jackson.databind.json.JsonMapper;

/**
 * Lab endpoints, present only with {@code pocketbank.lab.enabled=true} (architectural role: lab controller of the WEB
 * layer): reset, failure injection and the variant description. Loopback only and without a token (ADR-014, known
 * defect 5); never enable them outside a lab. With lab mode off this class does not exist and
 * {@link LabDisabledController} answers 404 for the whole {@code /lab} family.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "pocketbank.lab.enabled", havingValue = "true")
public class LabController {

    /** The variant name reported by {@code /lab/info}. */
    static final String VARIANT = "layered";

    /** Where the transaction boundary is in this variant (the exact text of the shared names). */
    static final String TRANSACTION_PLACEMENT = "declarative @Transactional on the service layer";

    private final AccountService accounts;
    private final LabFaultPoint faultPoint;
    private final PocketBankProperties properties;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param accounts   the service layer's account service (the reset)
     * @param faultPoint the lab fault point (armed here, read by the transfer service)
     * @param properties the bound {@code pocketbank.*} settings
     * @param mapper     the single web-layer mapper
     */
    public LabController(AccountService accounts, LabFaultPoint faultPoint, PocketBankProperties properties,
                         JsonMapper mapper) {
        this.accounts = accounts;
        this.faultPoint = faultPoint;
        this.properties = properties;
        this.mapper = mapper;
    }

    /** Restores the fixture, deletes transfers, ledger and keys, restarts the sequence and disarms the failure point. */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        int count = accounts.resetFixture();
        faultPoint.setFailureAt(FailurePoint.NONE);
        return Responses.ok(mapper, new Responses.LabReset("reset", count));
    }

    /** Arms (or disarms with NONE) the failure point; any other value is 400 and leaves the point unchanged. */
    @PostMapping("/failure")
    public ResponseEntity<String> failure(@RequestParam(value = "at", required = false) String at) {
        FailurePoint point = parse(at);
        faultPoint.setFailureAt(point);
        return Responses.ok(mapper, new Responses.LabFailure(point.name()));
    }

    /** Describes this variant, its persistence, its transaction placement and the armed failure point. */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        Responses.LabInfo info = new Responses.LabInfo(VARIANT, properties.persistence(), TRANSACTION_PLACEMENT,
                faultPoint.failureAt().name(), properties.lab().enabled());
        return Responses.ok(mapper, info);
    }

    private static FailurePoint parse(String at) {
        if (at != null) {
            for (FailurePoint point : FailurePoint.values()) {
                if (point.name().equals(at)) {
                    return point;
                }
            }
        }
        throw ApiException.invalidRequest("at must be one of NONE, AFTER_DEBIT, AFTER_CREDIT");
    }
}
