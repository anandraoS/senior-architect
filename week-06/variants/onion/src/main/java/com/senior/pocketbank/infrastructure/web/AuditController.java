package com.senior.pocketbank.infrastructure.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.application.AuditApplicationService;

import tools.jackson.databind.json.JsonMapper;

/** Infrastructure (web adapter): {@code GET /api/v1/audit/summary}, the books check. A thin controller. */
@RestController
@RequestMapping("/api/v1")
public class AuditController {

    private final AuditApplicationService audit;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param audit  the audit use case
     * @param mapper the single web-layer mapper
     */
    public AuditController(AuditApplicationService audit, JsonMapper mapper) {
        this.audit = audit;
        this.mapper = mapper;
    }

    /** The audit summary. */
    @GetMapping("/audit/summary")
    public ResponseEntity<String> summary() {
        return Responses.ok(mapper, audit.summary());
    }
}
