package com.senior.pocketbank.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.service.AuditService;

/** Read endpoints for accounts and their ledger statement. Reads never lock rows. */
@RestController
public class AccountController {

    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 200;

    /** JSON shape of an account (the opening balance stays internal to the reconciliation). */
    public record AccountView(String id, String holder, String currency, long balanceMinor, long version) {

        static AccountView of(Account account) {
            return new AccountView(
                    account.id(), account.holder(), account.currency(), account.balanceMinor(), account.version());
        }
    }

    /** JSON shape of one ledger line; the timestamp is an ISO-8601 instant string. */
    public record LedgerView(
            long id, String transferId, String accountId, String direction, long amountMinor, long balanceAfterMinor,
            String createdAt) {

        static LedgerView of(LedgerEntry entry) {
            return new LedgerView(
                    entry.id(), entry.transferId(), entry.accountId(), entry.direction(), entry.amountMinor(),
                    entry.balanceAfterMinor(), entry.createdAt().toString());
        }
    }

    private final AuditService audit;

    public AccountController(AuditService audit) {
        this.audit = audit;
    }

    @GetMapping("/accounts")
    public List<AccountView> list() {
        return audit.accounts().stream().map(AccountView::of).toList();
    }

    @GetMapping("/accounts/{id}")
    public AccountView get(@PathVariable("id") String id) {
        return AccountView.of(audit.account(Ids.account(id, "id")));
    }

    /** Newest first; {@code limit} 1..200 (default 20). */
    @GetMapping("/accounts/{id}/ledger")
    public List<LedgerView> ledger(
            @PathVariable("id") String id, @RequestParam(name = "limit", required = false) String limitText) {
        String accountId = Ids.account(id, "id");
        // Parsed here (not by Spring) so that "limit=" is a 400 instead of silently meaning the default.
        int limit = Ids.optionalInt(limitText, DEFAULT_LIMIT, 1, MAX_LIMIT, "limit");
        return audit.ledger(accountId, limit).stream().map(LedgerView::of).toList();
    }
}
