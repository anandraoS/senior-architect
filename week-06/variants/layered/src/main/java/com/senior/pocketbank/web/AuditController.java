package com.senior.pocketbank.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.service.AuditService;

import tools.jackson.databind.json.JsonMapper;

/** Audit summary ({@code GET /api/v1/audit/summary}); architectural role: thin controller of the WEB layer. */
@RestController
@RequestMapping("/api/v1")
public class AuditController {

    private final AuditService audit;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param audit  the service layer's audit service
     * @param mapper the single web-layer mapper
     */
    public AuditController(AuditService audit, JsonMapper mapper) {
        this.audit = audit;
        this.mapper = mapper;
    }

    /** The audit summary. */
    @GetMapping("/audit/summary")
    public ResponseEntity<String> summary() {
        return Responses.ok(mapper, Responses.AuditView.from(audit.summary()));
    }
}
