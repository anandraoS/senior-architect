package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.core.contract.ContractChecker;
import com.senior.parcelpath.core.contract.HttpContractSuite;
import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * The shared contract checks of the {@code core} module run against the live application: the complete HTTP contract suite
 * (the same one the lab tools and the reactive runtime use) and the consumer-driven v1 contracts of {@code contracts/}
 * (ADR-012, S04-11) against real tracking and history responses of PP-000050. Shared application context.
 */
@Timeout(120)
class ContractSuiteTest extends AbstractMvcTest {

    private static String contractFile(String name) throws IOException {
        String directory = System.getProperty("parcelpath.contracts.dir");
        assertNotNull(directory, "Surefire must pass -Dparcelpath.contracts.dir (parent pom, systemPropertyVariables)");
        Path file = Path.of(directory).resolve(name).normalize();
        assertTrue(Files.isRegularFile(file), "contract file not found: " + file);
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    private String liveTracking() {
        Response response = http.get(trackingPath("PP-000050"));
        assertEquals(200, response.status(), response.body());
        return response.body();
    }

    private String liveHistory() {
        Response response = http.get(historyPath("PP-000050") + "?limit=20");
        assertEquals(200, response.status(), response.body());
        return response.body();
    }

    @Test
    void theHttpContractSuitePassesAgainstTheRunningApplication() {
        // Proves: every REST behaviour of brief 3 as implemented by core's HttpContractSuite: no failure text.
        List<String> failures = HttpContractSuite.run("http://127.0.0.1:" + runtimeInfo.restPort(), COURIER_TOKEN);
        assertTrue(failures.isEmpty(), "contract failures:\n" + String.join("\n", failures));
    }

    @Test
    void theConsumerV1TrackingContractHolds() throws IOException {
        // Proves: S04-11: the fields the v1 tracking consumer depends on are present with their types.
        List<String> failures = ContractChecker.check(contractFile("consumer-v1-tracking.json"), liveTracking());
        assertTrue(failures.isEmpty(), "tracking contract failures:\n" + String.join("\n", failures));
    }

    @Test
    void theConsumerV1HistoryContractHolds() throws IOException {
        // Proves: S04-11: the fields the v1 history consumer depends on, including the nullable nextCursor.
        List<String> failures = ContractChecker.check(contractFile("consumer-v1-history.json"), liveHistory());
        assertTrue(failures.isEmpty(), "history contract failures:\n" + String.join("\n", failures));
    }

    @Test
    void theLastPageOfTheHistoryAlsoSatisfiesTheContract() throws IOException {
        // Proves: nextCursor null (the last page) is valid for the nullable-string type of the history contract.
        Response response = http.get(historyPath("PP-000001"));
        assertEquals(200, response.status(), response.body());
        assertTrue(response.bodyContains("\"nextCursor\":null"), response.body());
        List<String> failures = ContractChecker.check(contractFile("consumer-v1-history.json"), response.body());
        assertTrue(failures.isEmpty(), "history contract failures on the last page:\n" + String.join("\n", failures));
    }

    @Test
    void additiveFieldsAreTolerated() throws IOException {
        // Proves: tolerant reader (ADR-012): a new property in the response breaks no v1 consumer.
        String tracking = liveTracking();
        String extended = "{\"futureField\":{\"a\":1}," + tracking.substring(1);
        assertTrue(extended.startsWith("{\"futureField\""), extended);
        List<String> failures = ContractChecker.check(contractFile("consumer-v1-tracking.json"), extended);
        assertTrue(failures.isEmpty(), "an additive field must be tolerated:\n" + String.join("\n", failures));
    }

    @Test
    void aBreakingRenameIsDetected() throws IOException {
        // Proves: S04-11: renaming status to state (a breaking change) is reported by the checker, once per broken field.
        String renamed = liveTracking().replace("\"status\":", "\"state\":");
        assertFalse(renamed.contains("\"status\":"), renamed);
        List<String> failures = ContractChecker.check(contractFile("consumer-v1-tracking.json"), renamed);
        assertFalse(failures.isEmpty(), "the rename of status to state must be detected");
    }
}
