package com.senior.pocketbank;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.pocketbank.contract.ContractSuite;

/**
 * Runs the shared black-box contract suite against the clean variant started on a random port with the MEMORY persistence
 * and the lab endpoints on. This is the only test of the variant that starts a Spring context; every other test is plain.
 * UNVERIFIED (C-01): the Boot 4 package of {@code LocalServerPort}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"pocketbank.persistence=memory", "pocketbank.lab.enabled=true"})
class VariantContractTest extends ContractSuite {

    @LocalServerPort
    int port;

    @Override
    protected String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    @Override
    protected String expectedVariant() {
        return "clean";
    }
}
