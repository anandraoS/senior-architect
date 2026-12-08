package com.senior.pocketbank;

import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.pocketbank.contract.ContractSuite;

/**
 * Runs the shared black-box contract suite against the LAYERED variant (role: variant contract run). The server is the
 * real application on a random port with {@code pocketbank.persistence=jdbc} and lab mode on.
 *
 * <p>Unlike the other variants this class cannot run offline: the layered variant has no memory adapter, so the suite
 * needs the real PostgreSQL of {@code scripts/db-up.sh} on 127.0.0.1:20605. It is skipped unless the environment variable
 * {@code PB_DB_PASSWORD} is set (the password is read by the application from the environment only; no secret is in this
 * file). The Spring context uses the same properties as the other database tests of this variant, so it is cached.
 * GENERATED / NOT EXECUTED.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"pocketbank.persistence=jdbc", "pocketbank.lab.enabled=true"})
@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")
class VariantContractTest extends ContractSuite {

    @LocalServerPort
    int port;

    @Override
    protected String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    @Override
    protected String expectedVariant() {
        return "layered";
    }
}
