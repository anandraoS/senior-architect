package com.senior.pocketbank.web;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.model.Ids;
import com.senior.pocketbank.service.AccountService;

import tools.jackson.databind.json.JsonMapper;

/**
 * Account reads ({@code /api/v1/accounts}); architectural role: thin controller of the WEB layer. It checks the id format
 * of the path (400 {@code invalid_account_id}) and calls the service layer.
 */
@RestController
@RequestMapping("/api/v1")
public class AccountController {

    private final AccountService accounts;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param accounts the service layer's account service
     * @param mapper   the single web-layer mapper
     */
    public AccountController(AccountService accounts, JsonMapper mapper) {
        this.accounts = accounts;
        this.mapper = mapper;
    }

    /** All accounts ordered by id. */
    @GetMapping("/accounts")
    public ResponseEntity<String> list() {
        List<Responses.AccountView> views = accounts.list().stream().map(Responses.AccountView::from).toList();
        return Responses.ok(mapper, new Responses.AccountList(views));
    }

    /** One account. */
    @GetMapping("/accounts/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        requireAccountId(id);
        return Responses.ok(mapper, Responses.AccountView.from(accounts.get(id)));
    }

    /** The ledger of one account, oldest line first. */
    @GetMapping("/accounts/{id}/ledger")
    public ResponseEntity<String> ledger(@PathVariable("id") String id) {
        requireAccountId(id);
        List<Responses.LedgerEntryView> entries = accounts.ledger(id).stream().map(Responses.LedgerEntryView::from).toList();
        return Responses.ok(mapper, new Responses.LedgerView(id, entries));
    }

    private static void requireAccountId(String id) {
        if (!Ids.isAccountId(id)) {
            throw ApiException.invalidAccountId();
        }
    }
}
