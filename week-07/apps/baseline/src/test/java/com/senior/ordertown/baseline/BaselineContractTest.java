package com.senior.ordertown.baseline;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.ordertown.contract.OrderTownContract;

/**
 * Runs the shared black-box contract suite {@link OrderTownContract} against the tightly coupled baseline, started on a
 * random port with the lab enabled. The baseline must satisfy the SAME contract as the modular app; only the injected
 * failure behaviour differs and that is NOT part of the shared suite (see {@code BaselineFlawTest}). Starts a Spring context
 * (so the name does not end with PlainTest). UNVERIFIED (C-01): the Boot 4 package of {@code LocalServerPort}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"ordertown.lab.enabled=true"})
class BaselineContractTest extends OrderTownContract {

    @LocalServerPort
    int port;

    @Override
    protected String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    @Override
    protected String expectedApplication() {
        return "baseline";
    }
}
