package com.senior.pocketbank;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.pocketbank.contract.ContractSuite;

/**
 * The shared black-box contract suite run against the ONION variant over the memory adapter (no database, no secret). One
 * Spring context on a random loopback port; the suite itself talks plain HTTP and has no Spring import. The class name does
 * not end with PlainTest because it starts a Spring context.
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
        return "onion";
    }
}
