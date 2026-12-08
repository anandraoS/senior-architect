package com.senior.ordertown;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.ordertown.contract.OrderTownContract;

/**
 * Role: black-box contract test of the MODULAR app. It starts the whole application on a random port with the lab on
 * and inherits every test of the shared {@link OrderTownContract}, the same suite that runs against the baseline. The
 * properties are identical to those of {@code ModularBehaviourTest}, so both classes share one cached Spring context.
 * UNVERIFIED (C-01): the package of {@code LocalServerPort} in Spring Boot 4.0.0.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"ordertown.lab.enabled=true"})
class ModularContractTest extends OrderTownContract {

    @LocalServerPort
    int port;

    @Override
    protected String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    @Override
    protected String expectedApplication() {
        return "modular";
    }
}
