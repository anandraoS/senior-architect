package com.senior.pocketbank.application;

import java.util.List;

/**
 * Application ring DTO: the ledger of one account, oldest line first.
 *
 * @param accountId the account
 * @param entries   its ledger lines in the order they were written
 */
public record LedgerView(String accountId, List<LedgerEntryView> entries) {
}
