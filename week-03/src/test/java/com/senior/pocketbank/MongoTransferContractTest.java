package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.senior.pocketbank.domain.Strategy;
import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.HttpSupport.Response;
import com.senior.pocketbank.support.JsonText;

/**
 * The transfer contract against the MongoDB replica-set variant ({@code pocketbank.persistence=mongo}). The whole Mongo
 * stack is UNVERIFIED.
 *
 * <p>This class is OPT-IN: it is SKIPPED (reported as skipped by JUnit, never counted as passed) when the environment
 * variable {@code POCKETBANK_TEST_MONGO_PASSWORD} is absent or empty. When it is present, its value is handed to the
 * application as {@code PB_MONGO_ROOT_PASSWORD}; optional {@code POCKETBANK_TEST_MONGO_URI} and
 * {@code POCKETBANK_TEST_MONGO_DATABASE} replace the default client URI and database. The Mongo adapter supports {@code CONDITIONAL_UPDATE} and {@code OPTIMISTIC} only, reports isolation as
 * {@code SNAPSHOT}, and may legitimately answer 503 under extreme contention (transient transaction labels exhausted).
 * The PostgreSQL schema is still needed because the application starts its shared datasource.
 */
@EnabledIfEnvironmentVariable(named = "POCKETBANK_TEST_MONGO_PASSWORD", matches = ".+")
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractPocketBankTest.ADMIN_TOKEN_PROPERTY,
            AbstractPocketBankTest.LAB_ENABLED,
            "pocketbank.persistence=mongo"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class MongoTransferContractTest extends TransferContractTest {

    @DynamicPropertySource
    static void mongo(DynamicPropertyRegistry registry) {
        // MongoConfig reads the password through the placeholder ${PB_MONGO_ROOT_PASSWORD:}, which Spring resolves from
        // the environment or from a registered property of that exact name (never from the URI).
        registry.add("PB_MONGO_ROOT_PASSWORD", () -> System.getenv("POCKETBANK_TEST_MONGO_PASSWORD"));
        String database = System.getenv("POCKETBANK_TEST_MONGO_DATABASE");
        if (database != null && !database.isBlank()) {
            registry.add("pocketbank.mongo.database", () -> database);
        }
        String uri = System.getenv("POCKETBANK_TEST_MONGO_URI");
        if (uri != null && !uri.isBlank()) {
            registry.add("pocketbank.mongo.uri", () -> uri);
        }
    }

    @Override
    protected String persistenceName() {
        return "mongo";
    }

    @Override
    protected Set<Strategy> supportedStrategies() {
        return EnumSet.of(Strategy.CONDITIONAL_UPDATE, Strategy.OPTIMISTIC);
    }

    @Override
    protected boolean tolerateTransientRefusals() {
        return true;
    }

    @Override
    protected String isolationEcho(String requested) {
        return "SNAPSHOT";
    }

    @Test
    void nonTransactionalFailureAfterDebitLeavesTheDebitAndReconciliationReportsIt() {
        // Proves: the documented difference: without a session the debit stays and only reconciliation notices (INV-TOTAL).
        Response response = labTransfer(newKey(), A, B, STANDARD, "\"transactional\":false,\"failAt\":\"AFTER_DEBIT\"");
        assertEquals(500, response.status(), response.body());
        assertEquals(OPENING - STANDARD, balance(A), "the debit of the non-transactional run stays");
        assertEquals(OPENING, balance(B), "the credit never ran");
        String top = JsonText.withoutArray(reconciliation().body(), "accounts");
        assertFalse(JsonText.boolField(top, "totalOk"), "INV-TOTAL must be reported as broken: " + top);
    }
}
