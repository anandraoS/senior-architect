package com.senior.pocketbank.adapter.web;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.usecase.AccountResponse;
import com.senior.pocketbank.usecase.AuditResponse;
import com.senior.pocketbank.usecase.LedgerResponse;
import com.senior.pocketbank.usecase.TransferResponse;

/**
 * Interface adapter (web): the view models, the exact JSON shapes of the contract. Record component order IS the JSON field
 * order. The use-case response models carry plain values; the currency constant, the status text and the time format are
 * decided here, in the presentation.
 */
public final class Views {

    /** Currency of every account, a constant of the presentation. */
    public static final String CURRENCY = "INR";

    /** Status text of a stored transfer. */
    public static final String COMPLETED = "COMPLETED";

    private Views() {
    }

    /**
     * One account.
     *
     * @param id           account id
     * @param holder       holder
     * @param currency     always INR
     * @param balanceMinor balance
     */
    public record AccountView(String id, String holder, String currency, long balanceMinor) {
    }

    /**
     * The account list.
     *
     * @param accounts accounts ascending by id
     */
    public record AccountsView(List<AccountView> accounts) {
    }

    /**
     * One ledger line.
     *
     * @param transferId        the transfer
     * @param direction         DEBIT or CREDIT
     * @param amountMinor       amount
     * @param balanceAfterMinor balance after the line
     */
    public record LedgerEntryView(String transferId, String direction, long amountMinor, long balanceAfterMinor) {
    }

    /**
     * The ledger of an account.
     *
     * @param accountId the account
     * @param entries   lines, oldest first
     */
    public record LedgerView(String accountId, List<LedgerEntryView> entries) {
    }

    /**
     * A transfer.
     *
     * @param transferId       id
     * @param fromAccount      source
     * @param toAccount        destination
     * @param amountMinor      amount
     * @param status           always COMPLETED
     * @param fromBalanceMinor source balance after
     * @param toBalanceMinor   destination balance after
     * @param createdAt        UTC ISO-8601 with seconds and Z
     */
    public record TransferView(String transferId, String fromAccount, String toAccount, long amountMinor, String status,
                               long fromBalanceMinor, long toBalanceMinor, String createdAt) {
    }

    /**
     * The audit summary.
     *
     * @param accounts          number of accounts
     * @param totalMinor        sum of balances
     * @param openingTotalMinor sum of opening balances
     * @param balanced          conservation and ledger check
     * @param transfers         number of transfers
     * @param ledgerEntries     number of ledger lines
     */
    public record AuditView(int accounts, long totalMinor, long openingTotalMinor, boolean balanced, long transfers,
                            long ledgerEntries) {
    }

    /**
     * Maps one account response.
     *
     * @param response the use-case response
     * @return the view
     */
    public static AccountView account(AccountResponse response) {
        return new AccountView(response.id(), response.holder(), CURRENCY, response.balanceMinor());
    }

    /**
     * Maps the account list.
     *
     * @param responses the use-case responses
     * @return the view
     */
    public static AccountsView accounts(List<AccountResponse> responses) {
        return new AccountsView(responses.stream().map(Views::account).toList());
    }

    /**
     * Maps a ledger response.
     *
     * @param response the use-case response
     * @return the view
     */
    public static LedgerView ledger(LedgerResponse response) {
        List<LedgerEntryView> lines = response.entries().stream().map(Views::entry).toList();
        return new LedgerView(response.accountId(), lines);
    }

    /**
     * Maps a transfer response.
     *
     * @param response the use-case response
     * @return the view
     */
    public static TransferView transfer(TransferResponse response) {
        return new TransferView(response.transferId(), response.fromAccount(), response.toAccount(), response.amountMinor(),
                COMPLETED, response.fromBalanceMinor(), response.toBalanceMinor(), time(response.createdAt()));
    }

    /**
     * Maps an audit response.
     *
     * @param response the use-case response
     * @return the view
     */
    public static AuditView audit(AuditResponse response) {
        return new AuditView(response.accounts(), response.totalMinor(), response.openingTotalMinor(), response.balanced(),
                response.transfers(), response.ledgerEntries());
    }

    private static LedgerEntryView entry(LedgerEntry entry) {
        return new LedgerEntryView(entry.transferId(), entry.direction().name(), entry.amountMinor(),
                entry.balanceAfterMinor());
    }

    /** UTC ISO-8601 with seconds and a trailing Z, for example {@code 2026-01-01T00:00:00Z}. */
    static String time(Instant instant) {
        return DateTimeFormatter.ISO_INSTANT.format(instant.truncatedTo(ChronoUnit.SECONDS));
    }
}
