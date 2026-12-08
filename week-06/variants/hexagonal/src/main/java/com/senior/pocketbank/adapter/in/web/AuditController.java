package com.senior.pocketbank.adapter.in.web;

import com.senior.pocketbank.application.port.in.AuditUseCase;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.json.JsonMapper;

/** Driving adapter for {@code GET /api/v1/audit/summary}; calls only the {@link AuditUseCase} input port. */
@RestController
@RequestMapping("/api/v1")
public class AuditController {

    private final AuditUseCase audit;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param audit  the input port (decorated with a read-only transaction by the composition root)
     * @param mapper the single strict web mapper
     */
    public AuditController(AuditUseCase audit, JsonMapper mapper) {
        this.audit = audit;
        this.mapper = mapper;
    }

    /**
     * The audit summary.
     *
     * @return the summary
     */
    @GetMapping("/audit/summary")
    public ResponseEntity<String> summary() {
        return JsonResponses.ok(mapper, audit.summary());
    }
}
