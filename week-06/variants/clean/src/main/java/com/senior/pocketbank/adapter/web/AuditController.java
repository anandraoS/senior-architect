package com.senior.pocketbank.adapter.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.usecase.GetAuditSummary;

import tools.jackson.databind.json.JsonMapper;

/** Interface adapter (web), controller of {@code /api/v1/audit}: one query use case, one view. */
@RestController
@RequestMapping("/api/v1")
public class AuditController {

    private final GetAuditSummary getAuditSummary;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param getAuditSummary the audit use case
     * @param mapper          the single web-layer mapper
     */
    public AuditController(GetAuditSummary getAuditSummary, JsonMapper mapper) {
        this.getAuditSummary = getAuditSummary;
        this.mapper = mapper;
    }

    /**
     * The audit summary.
     *
     * @return 200 with the summary
     */
    @GetMapping("/audit/summary")
    public ResponseEntity<String> summary() {
        return Responses.ok(mapper, Views.audit(getAuditSummary.execute()));
    }
}
