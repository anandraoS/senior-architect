package com.senior.pocketbank.service;

import java.util.List;

import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;

import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Reconciliation;
import com.senior.pocketbank.domain.UnknownAccountException;
import com.senior.pocketbank.port.AuditEngine;

/**
 * Read side for accounts, ledger and the auditor's reconciliation; turns "not found" into the domain exception.
 * {@code @DependsOn("engineConfig")} makes a bad {@code pocketbank.persistence} fail with EngineConfig's clear message first.
 */
@Service
@DependsOn("engineConfig")
public class AuditService {

    private final AuditEngine audit;

    public AuditService(AuditEngine audit) {
        this.audit = audit;
    }

    public List<Account> accounts() {
        return audit.accounts();
    }

    public Account account(String id) {
        return audit.account(id).orElseThrow(() -> new UnknownAccountException("unknown account: " + id));
    }

    /** Newest first; {@code limit} must already be validated to 1..200. Unknown account: {@link UnknownAccountException}. */
    public List<LedgerEntry> ledger(String accountId, int limit) {
        account(accountId);
        return audit.ledger(accountId, limit);
    }

    public Reconciliation reconcile() {
        return audit.reconcile();
    }
}
