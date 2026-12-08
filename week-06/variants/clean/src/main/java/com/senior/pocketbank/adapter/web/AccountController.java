package com.senior.pocketbank.adapter.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.pocketbank.usecase.GetAccount;
import com.senior.pocketbank.usecase.GetAccounts;
import com.senior.pocketbank.usecase.GetLedger;

import tools.jackson.databind.json.JsonMapper;

/**
 * Interface adapter (web), controller of {@code /api/v1/accounts}. Thin: each endpoint calls one query use case and maps its
 * response model to a view. Refusals arrive as domain exceptions and are translated by the {@link ApiExceptionHandler}.
 */
@RestController
@RequestMapping("/api/v1")
public class AccountController {

    private final GetAccounts getAccounts;
    private final GetAccount getAccount;
    private final GetLedger getLedger;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param getAccounts list use case
     * @param getAccount  single account use case
     * @param getLedger   ledger use case
     * @param mapper      the single web-layer mapper
     */
    public AccountController(GetAccounts getAccounts, GetAccount getAccount, GetLedger getLedger, JsonMapper mapper) {
        this.getAccounts = getAccounts;
        this.getAccount = getAccount;
        this.getLedger = getLedger;
        this.mapper = mapper;
    }

    /**
     * All accounts.
     *
     * @return 200 with the account list
     */
    @GetMapping("/accounts")
    public ResponseEntity<String> list() {
        return Responses.ok(mapper, Views.accounts(getAccounts.execute()));
    }

    /**
     * One account.
     *
     * @param id the account id
     * @return 200 with the account, 400 invalid_account_id or 404 account_not_found
     */
    @GetMapping("/accounts/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return Responses.ok(mapper, Views.account(getAccount.execute(id)));
    }

    /**
     * The ledger of one account, oldest line first.
     *
     * @param id the account id
     * @return 200 with the ledger, 400 invalid_account_id or 404 account_not_found
     */
    @GetMapping("/accounts/{id}/ledger")
    public ResponseEntity<String> ledger(@PathVariable("id") String id) {
        return Responses.ok(mapper, Views.ledger(getLedger.execute(id)));
    }
}
