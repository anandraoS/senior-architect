package com.senior.pocketbank.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.domain.Reconciliation;
import com.senior.pocketbank.service.AuditService;

/** The auditor's endpoint: checks INV-TOTAL, INV-LEDGER and INV-PAIRED against one consistent snapshot. */
@RestController
public class AuditController {

    private final AuditService audit;

    public AuditController(AuditService audit) {
        this.audit = audit;
    }

    /** The domain record is serialised as is: its component order is the JSON field order of the contract. */
    @GetMapping("/audit/reconciliation")
    public Reconciliation reconciliation() {
        return audit.reconcile();
    }
}
