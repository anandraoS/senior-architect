package com.senior.parcelpath.core.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of the consumer-driven contract checker against the real contract files of the contracts folder (the folder is
 * passed by surefire as system property {@code parcelpath.contracts.dir}).
 */
class ContractCheckerTest {

    /** A current (v1.1) tracking response: the v1 fields plus courierId, estimatedDelivery and weightGrams. */
    private static final String TRACKING = """
            {"parcelId":"PP-000050","status":"IN_TRANSIT","origin":"Southgate","destination":"Lakeside",
             "weightGrams":2050,"eventCount":45,
             "lastEvent":{"seq":45,"status":"IN_TRANSIT","location":"Aster Hub","note":"Scanned at hub",
                          "occurredAt":"2026-01-03T23:00:00Z"},
             "courierId":"CR-01","estimatedDelivery":"2026-01-06T01:00:00Z"}
            """;

    private static final String HISTORY = """
            {"parcelId":"PP-000050",
             "items":[{"seq":1,"status":"CREATED","location":"Southgate","note":"Label created","occurredAt":"2026-01-03T01:00:00Z"},
                      {"seq":2,"status":"IN_TRANSIT","location":"Aster Hub","note":"Scanned at hub","occurredAt":"2026-01-03T01:30:00Z"}],
             "nextCursor":"aDE6Mg","limit":20,"someNewV2Field":{"a":1}}
            """;

    private static String contract(String file) throws IOException {
        String dir = System.getProperty("parcelpath.contracts.dir");
        assertNotNull(dir, "system property parcelpath.contracts.dir must be set by surefire");
        return Files.readString(Path.of(dir, file));
    }

    private static boolean anyMentions(List<String> failures, String text) {
        return failures.stream().anyMatch(f -> f.contains(text));
    }

    @Test
    void theCurrentTrackingResponseWithV11AdditionsPassesTheV1Contract() throws IOException {
        String contract = contract("consumer-v1-tracking.json");
        assertTrue(contract.contains("partner-v1-tracking"));
        assertEquals(List.of(), ContractChecker.check(contract, TRACKING));
    }

    @Test
    void theV1ContractsDoNotRequireTheV11Additions() throws IOException {
        for (String file : new String[] {"consumer-v1-tracking.json", "consumer-v1-history.json"}) {
            String text = contract(file);
            assertFalse(text.contains("courierId"), file);
            assertFalse(text.contains("estimatedDelivery"), file);
            assertFalse(text.contains("weightGrams"), file);
        }
    }

    @Test
    void theHistoryResponseWithExtraFieldsPassesTheV1Contract() throws IOException {
        String contract = contract("consumer-v1-history.json");
        assertTrue(contract.contains("partner-v1-history"));
        assertEquals(List.of(), ContractChecker.check(contract, HISTORY));
    }

    @Test
    void anEmptyItemsArrayAndANullNextCursorPass() throws IOException {
        String contract = contract("consumer-v1-history.json");
        String lastPage = "{\"parcelId\":\"PP-000050\",\"items\":[],\"nextCursor\":null,\"limit\":20}";
        assertEquals(List.of(), ContractChecker.check(contract, lastPage));
    }

    @Test
    void aRemovedRequiredFieldIsDetected() throws IOException {
        String contract = contract("consumer-v1-tracking.json");
        String withoutOrigin = TRACKING.replace("\"origin\":\"Southgate\",", "");
        List<String> failures = ContractChecker.check(contract, withoutOrigin);
        assertEquals(1, failures.size(), failures.toString());
        assertTrue(anyMentions(failures, "origin"));
        assertTrue(anyMentions(failures, "missing"));
    }

    @Test
    void aRemovedNestedFieldIsDetected() throws IOException {
        String contract = contract("consumer-v1-tracking.json");
        List<String> failures = ContractChecker.check(contract, TRACKING.replace("\"seq\":45,", ""));
        assertEquals(1, failures.size(), failures.toString());
        assertTrue(anyMentions(failures, "lastEvent.seq"));
    }

    @Test
    void aRemovedObjectIsReportedOnce() throws IOException {
        String contract = contract("consumer-v1-tracking.json");
        String noLastEvent = "{\"parcelId\":\"PP-000050\",\"status\":\"IN_TRANSIT\",\"origin\":\"A\","
                + "\"destination\":\"B\",\"eventCount\":45}";
        List<String> failures = ContractChecker.check(contract, noLastEvent);
        assertEquals(1, failures.size(), failures.toString());
        assertTrue(anyMentions(failures, "lastEvent"));
    }

    @Test
    void renamingStatusToStateIsDetected() throws IOException {
        String contract = contract("consumer-v1-tracking.json");
        String renamed = TRACKING.replace("\"status\":\"IN_TRANSIT\",\"origin\"", "\"state\":\"IN_TRANSIT\",\"origin\"");
        assertFalse(renamed.equals(TRACKING), "the mutation must change the document");
        List<String> failures = ContractChecker.check(contract, renamed);
        assertFalse(failures.isEmpty());
        assertTrue(anyMentions(failures, "status"), failures.toString());
    }

    @Test
    void aWrongTypeIsDetected() throws IOException {
        String contract = contract("consumer-v1-tracking.json");
        List<String> asString = ContractChecker.check(contract, TRACKING.replace("\"eventCount\":45", "\"eventCount\":\"45\""));
        assertEquals(1, asString.size(), asString.toString());
        assertTrue(anyMentions(asString, "eventCount"));
        assertTrue(anyMentions(asString, "integer"));

        List<String> asDecimal = ContractChecker.check(contract, TRACKING.replace("\"seq\":45", "\"seq\":45.0"));
        assertTrue(anyMentions(asDecimal, "lastEvent.seq"), asDecimal.toString());

        List<String> idAsNumber = ContractChecker.check(contract, TRACKING.replace("\"PP-000050\"", "50"));
        assertTrue(anyMentions(idAsNumber, "parcelId"), idAsNumber.toString());

        List<String> objectAsArray = ContractChecker.check(contract,
                TRACKING.replace("\"lastEvent\":{", "\"lastEvent\":[{").replace("\"2026-01-03T23:00:00Z\"}", "\"2026-01-03T23:00:00Z\"}]"));
        assertTrue(anyMentions(objectAsArray, "lastEvent"), objectAsArray.toString());
    }

    @Test
    void everyElementOfAnArrayIsChecked() throws IOException {
        String contract = contract("consumer-v1-history.json");
        String secondWithoutSeq = HISTORY.replace("{\"seq\":2,", "{");
        List<String> failures = ContractChecker.check(contract, secondWithoutSeq);
        assertEquals(1, failures.size(), failures.toString());
        assertTrue(anyMentions(failures, "items[1].seq"), failures.toString());

        String itemWrongType = HISTORY.replace("\"status\":\"CREATED\"", "\"status\":3");
        List<String> typeFailures = ContractChecker.check(contract, itemWrongType);
        assertTrue(anyMentions(typeFailures, "items[0].status"), typeFailures.toString());
    }

    @Test
    void nextCursorMayBeNullButMustBePresentAndStringOrNull() throws IOException {
        String contract = contract("consumer-v1-history.json");
        assertEquals(List.of(), ContractChecker.check(contract, HISTORY.replace("\"nextCursor\":\"aDE6Mg\"", "\"nextCursor\":null")));

        List<String> missing = ContractChecker.check(contract, HISTORY.replace("\"nextCursor\":\"aDE6Mg\",", ""));
        assertEquals(1, missing.size(), missing.toString());
        assertTrue(anyMentions(missing, "nextCursor"));

        List<String> number = ContractChecker.check(contract, HISTORY.replace("\"nextCursor\":\"aDE6Mg\"", "\"nextCursor\":7"));
        assertTrue(anyMentions(number, "nextCursor"), number.toString());
    }

    @Test
    void invalidJsonGivesASingleFailureAndNeverThrows() throws IOException {
        String contract = contract("consumer-v1-tracking.json");
        assertEquals(1, ContractChecker.check(contract, "{not json").size());
        assertEquals(1, ContractChecker.check(contract, "").size());
        assertEquals(1, ContractChecker.check(contract, null).size());
        assertEquals(1, ContractChecker.check(contract, "{\"a\":1} trailing").size());
        assertEquals(1, ContractChecker.check("{broken", TRACKING).size());
        assertEquals(1, ContractChecker.check(null, TRACKING).size());
        assertEquals(1, ContractChecker.check("{\"name\":\"x\"}", TRACKING).size());
    }

    @Test
    void anActualDocumentThatIsNotAnObjectFails() throws IOException {
        String contract = contract("consumer-v1-tracking.json");
        assertFalse(ContractChecker.check(contract, "[]").isEmpty());
        assertFalse(ContractChecker.check(contract, "null").isEmpty());
        assertFalse(ContractChecker.check(contract, "\"text\"").isEmpty());
    }

    @Test
    void inlineContractsSupportAllTypesAndRejectUnknownOnes() {
        String contract = "{\"name\":\"inline\",\"required\":{\"s\":\"string\",\"i\":\"integer\",\"o\":\"object\","
                + "\"a\":\"array\",\"n\":\"nullable-string\",\"o.k\":\"string\",\"a[]\":\"integer\"}}";
        String good = "{\"s\":\"x\",\"i\":-3,\"o\":{\"k\":\"v\"},\"a\":[1,2,3],\"n\":null,\"extra\":true}";
        assertEquals(List.of(), ContractChecker.check(contract, good));

        List<String> bad = ContractChecker.check(contract, "{\"s\":1,\"i\":\"1\",\"o\":{},\"a\":[1,\"two\"],\"n\":false}");
        assertTrue(anyMentions(bad, "s: expected string"), bad.toString());
        assertTrue(anyMentions(bad, "i: expected integer"), bad.toString());
        assertTrue(anyMentions(bad, "o.k: missing"), bad.toString());
        assertTrue(anyMentions(bad, "a[1]: expected integer"), bad.toString());
        assertTrue(anyMentions(bad, "n: expected nullable-string"), bad.toString());
        assertEquals(5, bad.size(), bad.toString());

        List<String> unknown = ContractChecker.check("{\"name\":\"u\",\"required\":{\"x\":\"decimal\"}}", "{\"x\":1}");
        assertEquals(1, unknown.size());
        assertTrue(anyMentions(unknown, "unknown contract type"));
    }
}
