package com.senior.pocketbank.port;

import java.util.List;
import java.util.Optional;

import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Reconciliation;

/** Read side used by the account and audit endpoints. Reads never take row locks. */
public interface AuditEngine {

    /** All accounts ordered by id. */
    List<Account> accounts();

    Optional<Account> account(String id);

    /** Newest first; {@code limit} is already validated to 1..200. */
    List<LedgerEntry> ledger(String accountId, int limit);

    /** Checks INV-TOTAL, INV-LEDGER and INV-PAIRED from the stored data (a consistent read; see the brief). */
    Reconciliation reconcile();
}
