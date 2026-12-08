package com.senior.pocketbank.infrastructure.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.application.AccountApplicationService;

import tools.jackson.databind.json.JsonMapper;

/**
 * Infrastructure (web adapter): {@code GET /api/v1/accounts}, {@code /accounts/{id}} and {@code /accounts/{id}/ledger}.
 * A thin controller: it calls the application service and renders the answer; every decision is made inward.
 */
@RestController
@RequestMapping("/api/v1")
public class AccountController {

    private final AccountApplicationService accounts;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param accounts the account read use cases
     * @param mapper   the single web-layer mapper
     */
    public AccountController(AccountApplicationService accounts, JsonMapper mapper) {
        this.accounts = accounts;
        this.mapper = mapper;
    }

    /** All accounts ordered by id. */
    @GetMapping("/accounts")
    public ResponseEntity<String> list() {
        return Responses.ok(mapper, new Responses.AccountsBody(accounts.list()));
    }

    /** One account (400 for a malformed id, 404 for an unknown one). */
    @GetMapping("/accounts/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return Responses.ok(mapper, accounts.get(id));
    }

    /** The ledger of one account, oldest line first. */
    @GetMapping("/accounts/{id}/ledger")
    public ResponseEntity<String> ledger(@PathVariable("id") String id) {
        return Responses.ok(mapper, accounts.ledger(id));
    }
}
