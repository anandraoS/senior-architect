package com.senior.pocketbank.domain;

import java.time.Instant;

/** One immutable ledger line; {@code direction} is DEBIT or CREDIT. */
public record LedgerEntry(
        long id, String transferId, String accountId, String direction, long amountMinor, long balanceAfterMinor,
        Instant createdAt) {
}
