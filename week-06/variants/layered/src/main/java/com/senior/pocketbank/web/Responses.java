package com.senior.pocketbank.web;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import com.senior.pocketbank.model.Account;
import com.senior.pocketbank.model.AuditSummary;
import com.senior.pocketbank.model.LedgerEntry;
import com.senior.pocketbank.model.TransferRecord;

import tools.jackson.databind.json.JsonMapper;

/**
 * The response records of the contract and the helper that writes them (architectural role: response records of the web
 * layer). Property order is the record component order, which is the order the contract fixes; every body is written to
 * a String by the single mapper, so the shape does not depend on message converter selection. Timestamps are Strings.
 */
public final class Responses {

    /** The only currency. */
    public static final String CURRENCY = "INR";

    private Responses() {
    }

    /**
     * One account.
     *
     * @param id           account id
     * @param holder       holder name
     * @param currency     always INR
     * @param balanceMinor balance in minor units
     */
    public record AccountView(String id, String holder, String currency, long balanceMinor) {

        /** Maps the model object to the response record. */
        public static AccountView from(Account account) {
            return new AccountView(account.id(), account.holder(), CURRENCY, account.balanceMinor());
        }
    }

    /**
     * The account list.
     *
     * @param accounts the accounts ordered by id
     */
    public record AccountList(List<AccountView> accounts) {
    }

    /**
     * One ledger line.
     *
     * @param transferId        the owning transfer
     * @param direction         DEBIT or CREDIT
     * @param amountMinor       amount in minor units
     * @param balanceAfterMinor balance right after the line
     */
    public record LedgerEntryView(String transferId, String direction, long amountMinor, long balanceAfterMinor) {

        /** Maps the model object to the response record. */
        public static LedgerEntryView from(LedgerEntry entry) {
            return new LedgerEntryView(entry.transferId(), entry.direction().name(), entry.amountMinor(),
                    entry.balanceAfterMinor());
        }
    }

    /**
     * The ledger of one account.
     *
     * @param accountId the account
     * @param entries   its lines, oldest first
     */
    public record LedgerView(String accountId, List<LedgerEntryView> entries) {
    }

    /**
     * A transfer, as returned by POST (201 or replay 200) and by GET.
     *
     * @param transferId       transfer id
     * @param fromAccount      debited account
     * @param toAccount        credited account
     * @param amountMinor      amount in minor units
     * @param status           always COMPLETED
     * @param fromBalanceMinor balance of the debited account after the transfer
     * @param toBalanceMinor   balance of the credited account after the transfer
     * @param createdAt        UTC ISO-8601 with seconds and Z
     */
    public record TransferView(String transferId, String fromAccount, String toAccount, long amountMinor, String status,
                               long fromBalanceMinor, long toBalanceMinor, String createdAt) {

        /** The status of every stored transfer: a transfer is only stored when it completed. */
        public static final String COMPLETED = "COMPLETED";

        /** Maps the model object to the response record ({@code Instant.toString()} is ISO-8601 UTC with a Z). */
        public static TransferView from(TransferRecord transfer) {
            return new TransferView(transfer.id(), transfer.fromAccount(), transfer.toAccount(), transfer.amountMinor(),
                    COMPLETED, transfer.fromBalanceMinor(), transfer.toBalanceMinor(), transfer.createdAt().toString());
        }
    }

    /**
     * The audit summary.
     *
     * @param accounts          number of accounts
     * @param totalMinor        sum of the balances
     * @param openingTotalMinor sum of the opening balances
     * @param balanced          the audit verdict
     * @param transfers         number of transfers
     * @param ledgerEntries     number of ledger lines
     */
    public record AuditView(int accounts, long totalMinor, long openingTotalMinor, boolean balanced, long transfers,
                            long ledgerEntries) {

        /** Maps the model object to the response record. */
        public static AuditView from(AuditSummary summary) {
            return new AuditView(summary.accounts(), summary.totalMinor(), summary.openingTotalMinor(),
                    summary.balanced(), summary.transfers(), summary.ledgerEntries());
        }
    }

    /**
     * Answer of {@code POST /lab/reset}.
     *
     * @param status   always "reset"
     * @param accounts number of accounts after the reset
     */
    public record LabReset(String status, int accounts) {
    }

    /**
     * Answer of {@code POST /lab/failure}.
     *
     * @param failureAt the armed failure point
     */
    public record LabFailure(String failureAt) {
    }

    /**
     * Answer of {@code GET /lab/info}.
     *
     * @param variant              layered
     * @param persistence          jdbc
     * @param transactionPlacement where the transaction boundary is
     * @param failureAt            the armed failure point
     * @param labEnabled           always true while the endpoint exists
     */
    public record LabInfo(String variant, String persistence, String transactionPlacement, String failureAt,
                          boolean labEnabled) {
    }

    /** A JSON response with the given status, written by the single mapper. */
    static ResponseEntity<String> json(JsonMapper mapper, int status, Object value) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(mapper.writeValueAsString(value));
    }

    /** A 200 JSON response. */
    static ResponseEntity<String> ok(JsonMapper mapper, Object value) {
        return json(mapper, 200, value);
    }
}
