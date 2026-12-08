package com.senior.pocketbank.engine.jpa;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * JPA mapping of the {@code accounts} table, used only by {@link JpaTransferEngine}. The id is assigned by the application
 * (for example {@code ACC-A}). {@code version} is the optimistic-locking column: Hibernate adds {@code AND version = ?} to its
 * UPDATE and raises an optimistic-lock failure when no row matches. The class is a plain holder (package-private fields,
 * field access); it exists but is unused when {@code pocketbank.persistence} is {@code jdbc} or {@code mongo}.
 */
@Entity
@Table(name = "accounts")
public class AccountEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    String id;

    @Column(name = "holder", nullable = false)
    String holder;

    @Column(name = "currency", nullable = false)
    String currency;

    @Column(name = "balance_minor", nullable = false)
    long balanceMinor;

    @Column(name = "opening_minor", nullable = false)
    long openingMinor;

    @Version
    @Column(name = "version", nullable = false)
    long version;

    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;

    /** Required by JPA. */
    protected AccountEntity() {
    }

    public String getId() {
        return id;
    }

    public long getBalanceMinor() {
        return balanceMinor;
    }

    public long getVersion() {
        return version;
    }
}
