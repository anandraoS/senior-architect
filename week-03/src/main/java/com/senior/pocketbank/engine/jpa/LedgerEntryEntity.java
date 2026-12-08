package com.senior.pocketbank.engine.jpa;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * JPA mapping of the {@code ledger_entries} table. The id is a {@code bigserial}, so the strategy is IDENTITY: Hibernate
 * inserts the row at {@code persist} time (not at flush), which is why the engine flushes the parent {@code transfers} row
 * BEFORE persisting a ledger entry. Rows are only ever inserted (a database trigger rejects UPDATE and DELETE).
 */
@Entity
@Table(name = "ledger_entries")
public class LedgerEntryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    Long id;

    @Column(name = "transfer_id", nullable = false, updatable = false)
    UUID transferId;

    @Column(name = "account_id", nullable = false, updatable = false)
    String accountId;

    @Column(name = "direction", nullable = false, updatable = false)
    String direction;

    @Column(name = "amount_minor", nullable = false, updatable = false)
    long amountMinor;

    @Column(name = "balance_after_minor", nullable = false, updatable = false)
    long balanceAfterMinor;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    /** Required by JPA. */
    protected LedgerEntryEntity() {
    }

    LedgerEntryEntity(
            UUID transferId, String accountId, String direction, long amountMinor, long balanceAfterMinor, Instant createdAt) {
        this.transferId = transferId;
        this.accountId = accountId;
        this.direction = direction;
        this.amountMinor = amountMinor;
        this.balanceAfterMinor = balanceAfterMinor;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }
}
