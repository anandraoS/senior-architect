package com.senior.parcelpath.lab;

import com.senior.parcelpath.core.contract.ContractChecker;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of the breaking-change mutation used by {@code contract --mutate}. The consumer contract file comes from the
 * system property {@code parcelpath.contracts.dir} set by Surefire (fallback {@code ../../contracts} when the test is
 * started from an IDE in the module directory). GENERATED / NOT EXECUTED.
 */
class ContractMutationTest {

    /** A hand-built tracking body: the v1 fields, nested lastEvent, and the additive v1.1 fields. */
    private static final String TRACKING = "{\"parcelId\":\"PP-000050\",\"status\":\"IN_TRANSIT\","
            + "\"origin\":\"Southgate\",\"destination\":\"Lakeside\",\"weightGrams\":1450,\"eventCount\":45,"
            + "\"lastEvent\":{\"seq\":45,\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\","
            + "\"note\":\"Scanned at hub\",\"occurredAt\":\"2026-01-03T01:30:00Z\"},"
            + "\"courierId\":\"CR-01\",\"estimatedDelivery\":\"2026-01-05T01:00:00Z\"}";

    private static String trackingContract() throws IOException {
        String dir = System.getProperty("parcelpath.contracts.dir", "../../contracts");
        return Files.readString(Path.of(dir).resolve("consumer-v1-tracking.json"), StandardCharsets.UTF_8);
    }

    @Test
    void mutationRenamesOnlyTheTopLevelStatus() {
        String mutated = ContractCommand.mutateRenameStatus(TRACKING);
        Map<String, Object> before = Json.parseObject(TRACKING);
        Map<String, Object> after = Json.parseObject(mutated);

        assertFalse(after.containsKey("status"), "top-level status must be gone: " + mutated);
        assertEquals("IN_TRANSIT", after.get("state"));
        assertEquals(before.size(), after.size());
        for (Map.Entry<String, Object> entry : before.entrySet()) {
            if (!entry.getKey().equals("status")) {
                assertEquals(entry.getValue(), after.get(entry.getKey()), "property " + entry.getKey() + " changed");
            }
        }
        // the nested lastEvent.status is a different property and stays
        assertTrue(mutated.contains("\"lastEvent\":{\"seq\":45,\"status\":\"IN_TRANSIT\""), mutated);
        // property order is kept: state sits where status was
        assertEquals(List.copyOf(before.keySet()).indexOf("status"), List.copyOf(after.keySet()).indexOf("state"));
    }

    @Test
    void contractCheckerAcceptsTheOriginalAndDetectsTheMutation() throws IOException {
        String contract = trackingContract();
        List<String> original = ContractChecker.check(contract, TRACKING);
        assertTrue(original.isEmpty(), "the unmodified body must satisfy the v1 contract: " + original);

        List<String> mutatedFailures = ContractChecker.check(contract, ContractCommand.mutateRenameStatus(TRACKING));
        assertFalse(mutatedFailures.isEmpty(), "renaming status to state must be a detected breaking change");
    }

    @Test
    void mutationOfAnObjectWithoutStatusIsRejected() {
        assertThrows(IllegalStateException.class, () -> ContractCommand.mutateRenameStatus("{\"parcelId\":\"PP-000001\"}"));
        assertThrows(RuntimeException.class, () -> ContractCommand.mutateRenameStatus("[1,2,3]"));
    }
}
