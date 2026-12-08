package com.senior.payplay.core.view;

import java.util.List;

/**
 * Result of one reconciliation run: how many payments were examined and resolved, how many are still
 * unknown, and the ledger mismatches (gateway and vendor disagree on whether money moved; empty means
 * the ledgers agree).
 */
public record ReconcileReport(int examined, int resolved, int stillUnknown, List<ReconcileItem> items,
                              List<String> ledgerMismatches) {
}
