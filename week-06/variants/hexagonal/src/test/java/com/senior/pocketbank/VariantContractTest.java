package com.senior.pocketbank;

import com.senior.pocketbank.contract.ContractSuite;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Runs the shared black-box contract suite against the HEXAGONAL variant started on a random port with the memory
 * adapters and lab mode on (the same {@code SpringBootTest} configuration as every Spring test of this variant, so the
 * context is cached). The suite itself never starts Spring; it only talks HTTP to {@link #baseUrl()}. Needs no secret and
 * no database. GENERATED / NOT EXECUTED; the {@code LocalServerPort} import is UNVERIFIED for Boot 4 (check C-01).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "pocketbank.persistence=memory", "pocketbank.lab.enabled=true"})
class VariantContractTest extends ContractSuite {

    @LocalServerPort
    int port;

    @Override
    protected String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    @Override
    protected String expectedVariant() {
        return "hexagonal";
    }
}
