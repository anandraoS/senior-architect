package com.senior.pocketbank.usecase;

import java.util.List;

import com.senior.pocketbank.entity.LedgerEntry;

/**
 * Use-case ring, response model of {@link GetLedger}.
 *
 * @param accountId the account
 * @param entries   its ledger lines, oldest first (the entity is reused as the line model: it is plain, immutable data)
 */
public record LedgerResponse(String accountId, List<LedgerEntry> entries) {
}
