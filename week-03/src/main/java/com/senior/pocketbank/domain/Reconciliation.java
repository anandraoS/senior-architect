package com.senior.pocketbank.domain;

import java.util.List;

/** Result of the auditor's check of INV-TOTAL, INV-LEDGER and INV-PAIRED. */
public record Reconciliation(
        boolean ok, long totalBalanceMinor, long totalOpeningMinor, boolean totalOk, long ledgerEntries,
        long unpairedTransfers, List<AccountRecon> accounts) {
}
