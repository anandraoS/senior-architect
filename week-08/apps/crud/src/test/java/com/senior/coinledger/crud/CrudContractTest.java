package com.senior.coinledger.crud;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.coinledger.contract.LedgerContract;

/**
 * Runs the shared black-box contract suite {@link LedgerContract} against the CRUD baseline, started on a random port with the
 * lab enabled. The baseline must satisfy the SAME contract as the event-sourced app for everything the contract covers;
 * what only the event-sourced app does (replay, version conflict, time travel, projection) is NOT in the shared suite, and
 * what the baseline gets wrong is pinned by {@code CrudFlawTest}. Starts a Spring context (so the name does not end with
 * PlainTest). UNVERIFIED (C-01): the Boot 4 package of {@code LocalServerPort}. GENERATED / NOT EXECUTED.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"coinledger.lab.enabled=true"})
class CrudContractTest extends LedgerContract {

    @LocalServerPort
    int port;

    @Override
    protected String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    @Override
    protected String expectedApplication() {
        return "crud";
    }
}
