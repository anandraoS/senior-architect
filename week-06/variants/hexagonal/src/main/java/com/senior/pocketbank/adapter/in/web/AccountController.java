package com.senior.pocketbank.adapter.in.web;

import com.senior.pocketbank.application.port.in.QueryAccountsUseCase;
import com.senior.pocketbank.application.port.in.QueryAccountsUseCase.AccountView;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.json.JsonMapper;

/**
 * Driving adapter for the account read endpoints. It calls ONLY the {@link QueryAccountsUseCase} input port: it does not
 * know the application service, the output ports or any persistence adapter (an ArchUnit rule proves it).
 */
@RestController
@RequestMapping("/api/v1")
public class AccountController {

    private final QueryAccountsUseCase accounts;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param accounts the input port
     * @param mapper   the single strict web mapper
     */
    public AccountController(QueryAccountsUseCase accounts, JsonMapper mapper) {
        this.accounts = accounts;
        this.mapper = mapper;
    }

    /**
     * Body of {@code GET /accounts}.
     *
     * @param accounts the accounts ordered by id
     */
    public record AccountList(List<AccountView> accounts) {
    }

    /**
     * {@code GET /api/v1/accounts}.
     *
     * @return all accounts
     */
    @GetMapping("/accounts")
    public ResponseEntity<String> list() {
        return JsonResponses.ok(mapper, new AccountList(accounts.listAccounts()));
    }

    /**
     * {@code GET /api/v1/accounts/{id}}.
     *
     * @param id the account id
     * @return the account
     */
    @GetMapping("/accounts/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return JsonResponses.ok(mapper, accounts.getAccount(id));
    }

    /**
     * {@code GET /api/v1/accounts/{id}/ledger}.
     *
     * @param id the account id
     * @return the ledger, oldest line first
     */
    @GetMapping("/accounts/{id}/ledger")
    public ResponseEntity<String> ledger(@PathVariable("id") String id) {
        return JsonResponses.ok(mapper, accounts.getLedger(id));
    }
}
