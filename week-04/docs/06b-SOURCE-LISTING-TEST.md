# Source listing B - tests

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-04` (run from the repository root).

Every test source file.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `backend/core/src/test/java/com/senior/parcelpath/core/api/RequestValidationTest.java` | 109 | `1aeb2ff9e1a3d91cbebc8c83dafd5bd82150fbfed78337c31ba1b2a9cefffbe7` |
| 2 | `backend/core/src/test/java/com/senior/parcelpath/core/contract/ContractCheckerTest.java` | 200 | `88a40179e8d0d6209cd003c20c3973266f75662c5c380d9316a916daef2b904a` |
| 3 | `backend/core/src/test/java/com/senior/parcelpath/core/deadline/DeadlineBudgetTest.java` | 87 | `87b5b9cca3ff5af1e78fd3bd1fe7783b1b12428cf731ccdc42bd8065e6b6a9d2` |
| 4 | `backend/core/src/test/java/com/senior/parcelpath/core/domain/CursorTest.java` | 104 | `450c5fd8ed11a0e6f9e63ec4d4cc17ee9f5927cefd7796fafc15b70ce961edfb` |
| 5 | `backend/core/src/test/java/com/senior/parcelpath/core/domain/ParcelIdTest.java` | 59 | `db368a655084cfc382ebbf0d95804198aad85af1e7cb1b81b78271922f589aaa` |
| 6 | `backend/core/src/test/java/com/senior/parcelpath/core/service/FixtureTest.java` | 170 | `5853e3e025f4abfdab074ffea5565d85944f231e28cd76936e6d2657fce8aa3e` |
| 7 | `backend/core/src/test/java/com/senior/parcelpath/core/service/TrackingServiceTest.java` | 627 | `4c722458e4661ce669e81eebc7fd1a80ccf5038538a04249cd0c0413a9f2e88a` |
| 8 | `backend/courier-sim/src/test/java/com/senior/parcelpath/courier/CourierSimTest.java` | 321 | `1905a7da79ecc675d3687c15571f4d8b1170ffb6b8c66e99ac56e5c0a3210b6c` |
| 9 | `backend/grpc-contract/src/test/java/com/senior/parcelpath/grpc/v1/ProtoCompatibilityTest.java` | 201 | `3f05bc8d8d2ea641f03d060f9778d537482a4b0560e0e2166921c2f60eef064d` |
| 10 | `backend/lab-tools/src/test/java/com/senior/parcelpath/lab/ArgsTest.java` | 90 | `0739f517563630a58ae164a9f34c753e6fcf4905e7aaa47d1c5bf5838bad70d4` |
| 11 | `backend/lab-tools/src/test/java/com/senior/parcelpath/lab/CliDispatchTest.java` | 103 | `5a83f043a67751cdf8a6f0d962f420e88fb15ac89eaf4323de9f54777ea524eb` |
| 12 | `backend/lab-tools/src/test/java/com/senior/parcelpath/lab/ConnBenchHttpTest.java` | 107 | `2104c3c141f35553c150b929495509f8cb0351f2d9133515621016c8b858106f` |
| 13 | `backend/lab-tools/src/test/java/com/senior/parcelpath/lab/ContractMutationTest.java` | 72 | `0ffb919298b2f1bd1074aae16d2098bdac0ecd27f38521620105dc0b31131b92` |
| 14 | `backend/lab-tools/src/test/java/com/senior/parcelpath/lab/LabTestSupport.java` | 44 | `fbf379d16b9b7d3e59cab65a3fcae2b005084cb55a08aab253a9c9adcd70935e` |
| 15 | `backend/lab-tools/src/test/java/com/senior/parcelpath/lab/PercentilesTest.java` | 71 | `e7b8b7dc15e479974f770fbafd41cf7c3ece1095c053122ce8fc369c2aaa5dcf` |
| 16 | `backend/lab-tools/src/test/java/com/senior/parcelpath/lab/SerBenchTest.java` | 67 | `abd3766ecab6ee3c27bfe9713371dbf7c76932b624ba20321b7330ca0af1a733` |
| 17 | `backend/lab-tools/src/test/java/com/senior/parcelpath/lab/SlowLoadTest.java` | 130 | `de72f272bfb56bfe4e6577ff792805bb04f5ceeb6d42c14f902491ab2dae8866` |
| 18 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/ConnectionReuseTest.java` | 52 | `935e9cc88be1ccd0108eeb3055af81b6d001750da6352460feacdeb7a0bf3c49` |
| 19 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/ContractSuiteTest.java` | 97 | `e3eb3891361f9eadb48dee93d9db7c6a0c1519a07a20129217dedbeadacd8fb1` |
| 20 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/CourierEventApiTest.java` | 332 | `bed27a24ba1bf4401bf651bb750670e7e8c5ea572b3f2a08604bf70cf9d3b3b0` |
| 21 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/EtaTimeoutTest.java` | 192 | `60defa17d65ba6ac70ceca7d0c78495490bf1f934000edf65a7b98c78733cc92` |
| 22 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/GrpcApiTest.java` | 206 | `a19f296ecd148d626e16154835ffbd13df434d606e0f635ded48ff0b54e388b8` |
| 23 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/GrpcDeadlineAndCancelTest.java` | 126 | `1913e00c57458b8694f66f9fa01712e93874f4e6c2b51cef54a34836a21e18e6` |
| 24 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/Http2CleartextTest.java` | 45 | `61afc797012caa8ba0c680cf108d041d14eb1715bb7f06a0af10983749abce46` |
| 25 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/PaginationApiTest.java` | 149 | `8208f2b29525b8cf27afae3ee16ebfe098248b3bf6c44dd6fd82e57e73103ec4` |
| 26 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/ProtocolParityTest.java` | 148 | `41ddd732a522f2af61c8e17794a60dab04ed7800d1a8ec64dbc905112bf0b005` |
| 27 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/RequestStatsTest.java` | 212 | `77ac47cf04cb57081009dfe41f5ff03f075d6531577184c0bc1a6c90127f00d9` |
| 28 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/RestApiTest.java` | 264 | `553ca1d929edf099b2072c15465d1c04a4fe8bf6d3d4a96cea3ed71464daf500` |
| 29 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/RestDisconnectIsNotCancelledTest.java` | 62 | `8ecbb9c9eeb8e8b9325eb9e8fbd4b682c28b0335cc0f36f4325f0c360b29f93b` |
| 30 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/SecureDefaultsTest.java` | 152 | `6c24db319ed3913016f8a2ef1ad77f1d1e74aed1ddd1d5fd85968865bd8e3f7d` |
| 31 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/TlsTest.java` | 271 | `fb0e4fb6747a32b819356071dbd5878727aab1d81804c06a9ad76a39ee17fd08` |
| 32 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/UnboundedBaselineTest.java` | 97 | `122d99159f32759fa0653deae3cb778b4150e8ad242b2a6c974b4d7afdc6a79c` |
| 33 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/ValidationTest.java` | 147 | `19da002d62a03c71c1d502dd38337a5dae4bfe9592e620b6401a5a0e2f372f12` |
| 34 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/VirtualThreadModeTest.java` | 76 | `e98c9d5d2f9e6eeaa8fa583731d44a8e5a2c8a0d6b946d5af54c8283ec698367` |
| 35 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/support/AbstractMvcTest.java` | 228 | `1bea673bc7e42ecc54ee0b06cbdca806af6fbbfead5052c9ac400bae6cc57ccd` |
| 36 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/support/Asserts.java` | 45 | `7dc39833e80c3256456849b767fb6bc14b24a9874a03da7a08215d9b898a1347` |
| 37 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/support/FakeCourier.java` | 242 | `82faea5c5ff4162588c9fd5236846dd21947e983673553609ff9fe6c831ac70b` |
| 38 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/support/HttpSupport.java` | 104 | `51bb11f657b0598cf6e56a48545555d6c334f64bebe56f3f60705376b8c2e665` |
| 39 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/support/Json.java` | 40 | `0cf05350e36adb8af7e9338cffe83dc9dc40c03dcde3008a46aabff237dacf70` |
| 40 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/support/RawHttp.java` | 78 | `155cf64385e794c4fd64996c4f16ccbfec68e1fb9e0a89301636b2632a041c74` |
| 41 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/support/StandaloneApp.java` | 73 | `fe207e29ab909f34d3400b38954f18d8dcfab5530518359fafaccf86a64faf87` |
| 42 | `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/support/Waits.java` | 38 | `184dfe139498713a06bd0ab030988c5d0537831909e87cc1cc2b2dd8d362df21` |
| 43 | `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/ReactiveCancellationTest.java` | 88 | `b350f324506b7007e453d60afcccae9ac6438562893824cf368be69301b67748` |
| 44 | `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/ReactiveEtaTest.java` | 134 | `12707deec3fb82b38fcc4c8b53e994767c1bf31885435b85964d97f8cfe5eff3` |
| 45 | `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/ReactiveNonBlockingTest.java` | 83 | `d6f85073614e5e49995a34691fa6710d34dcaeabc9faaa3dfcffea31dc62f8f6` |
| 46 | `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/ReactiveRestApiTest.java` | 225 | `1956a5ebf97a0e16b018bcf29b4099e3b251c064870786171e8fbb89428e5219` |
| 47 | `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/ReactiveSecureDefaultsTest.java` | 213 | `f6973d00f6c8b813f48b06a347ef978245d80a23230daaba367ccfd27d5450e2` |
| 48 | `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/ReactiveStatsTest.java` | 171 | `98e708bb6105592e228aee5fbdfe1f72d49ebcc5adebe4236d59c22e6cc3a908` |
| 49 | `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/ReactiveValidationTest.java` | 262 | `170f969263feee31ba40e5b2184aeb8a535fef7cdf20c2e7a6757a096885faa8` |
| 50 | `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/support/AbstractReactiveTest.java` | 91 | `22fd8aafbb698d67aa7aab49c04ed5febd962e506dea28d3fd14a44d4c3359c0` |
| 51 | `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/support/FakeCourier.java` | 198 | `d86db716417e6792e12eb79a9882bb450a2a7dd65fc222a2913415ed7210fd2c` |
| 52 | `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/support/HttpSupport.java` | 104 | `5810f3187b7daae1b7335966b0ed5b81b48f34a0112242f9a9176969b2ea89fd` |
| 53 | `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/support/RawHttp.java` | 95 | `17f45a549d0b93a2daebbbfe9661e0a1943b5bfa10297d3375042569c72e1a91` |

## `backend/core/src/test/java/com/senior/parcelpath/core/api/RequestValidationTest.java`

`````java
package com.senior.parcelpath.core.api;

import com.senior.parcelpath.core.domain.ParcelStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the shared request parameter validation. */
class RequestValidationTest {

    private static void assertBadRequest(String code, Executable call) {
        ParcelPathException e = assertThrows(ParcelPathException.class, call);
        assertEquals(400, e.httpStatus());
        assertEquals(code, e.code());
    }

    @Test
    void limitDefaultsToTwentyWhenAbsentOrBlank() {
        assertEquals(20, RequestValidation.limit(null));
        assertEquals(20, RequestValidation.limit(""));
        assertEquals(20, RequestValidation.limit("   "));
        assertEquals(Limits.DEFAULT_LIMIT, RequestValidation.limit(null));
    }

    @Test
    void limitAcceptsOneToOneHundred() {
        assertEquals(1, RequestValidation.limit("1"));
        assertEquals(20, RequestValidation.limit("20"));
        assertEquals(100, RequestValidation.limit("100"));
        assertEquals(7, RequestValidation.limit("007"));
    }

    @Test
    void limitRejectsEverythingElse() {
        String[] bad = {"0", "101", "-1", "abc", "1.5", "1e1", "+5", " 5", "5 ", "0x10", "99999999999999999999", "٣"};
        for (String raw : bad) {
            assertBadRequest("invalid_limit", () -> RequestValidation.limit(raw));
        }
    }

    @Test
    void statusFilterIsEmptyWhenAbsentOrBlank() {
        assertTrue(RequestValidation.statusFilter(null).isEmpty());
        assertTrue(RequestValidation.statusFilter("").isEmpty());
        assertTrue(RequestValidation.statusFilter("  ").isEmpty());
    }

    @Test
    void statusFilterParsesTheThreeNames() {
        assertEquals(Optional.of(ParcelStatus.CREATED), RequestValidation.statusFilter("CREATED"));
        assertEquals(Optional.of(ParcelStatus.IN_TRANSIT), RequestValidation.statusFilter("IN_TRANSIT"));
        assertEquals(Optional.of(ParcelStatus.DELIVERED), RequestValidation.statusFilter("DELIVERED"));
    }

    @Test
    void statusFilterRejectsUnknownNames() {
        for (String raw : new String[] {"lost", "in_transit", "In_Transit", "IN-TRANSIT", " DELIVERED", "ALL"}) {
            assertBadRequest("invalid_status", () -> RequestValidation.statusFilter(raw));
        }
    }

    @Test
    void deadlineUsesTheDefaultWhenTheHeaderIsAbsent() {
        assertEquals(1000L, RequestValidation.deadlineMs(null, 1000, 5000));
        assertEquals(750L, RequestValidation.deadlineMs(null, 750, 5000));
    }

    @Test
    void deadlineAcceptsOneToTheMaximum() {
        assertEquals(1L, RequestValidation.deadlineMs("1", 1000, 5000));
        assertEquals(500L, RequestValidation.deadlineMs("500", 1000, 5000));
        assertEquals(5000L, RequestValidation.deadlineMs("5000", 1000, 5000));
        assertEquals(60L, RequestValidation.deadlineMs("60", 1000, 60));
    }

    @Test
    void deadlineRejectsEverythingElse() {
        String[] bad = {"0", "5001", "-1", "abc", "1.5", "", " ", "+5", " 5", "1e3", "99999999999999999999"};
        for (String raw : bad) {
            assertBadRequest("invalid_deadline", () -> RequestValidation.deadlineMs(raw, 1000, 5000));
        }
        assertBadRequest("invalid_deadline", () -> RequestValidation.deadlineMs("61", 1000, 60));
    }

    @Test
    void parcelIdReturnsTheSameStringWhenValid() {
        String id = "PP-000050";
        assertSame(id, RequestValidation.parcelId(id));
        for (String raw : new String[] {null, "", "PP-12", "pp-000001", "PP-000001x"}) {
            assertBadRequest("invalid_parcel_id", () -> RequestValidation.parcelId(raw));
        }
    }

    @Test
    void limitsConstantsMatchTheContract() {
        assertEquals(20, Limits.DEFAULT_LIMIT);
        assertEquals(100, Limits.MAX_LIMIT);
        assertEquals(16384, Limits.MAX_BODY_BYTES);
        assertEquals(1000L, Limits.DEFAULT_DEADLINE_MS);
        assertEquals(5000L, Limits.MAX_DEADLINE_MS);
        assertEquals(50L, Limits.RESERVE_MS);
    }
}
`````

## `backend/core/src/test/java/com/senior/parcelpath/core/contract/ContractCheckerTest.java`

`````java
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
`````

## `backend/core/src/test/java/com/senior/parcelpath/core/deadline/DeadlineBudgetTest.java`

`````java
package com.senior.parcelpath.core.deadline;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the monotonic deadline budget. No sleeps: expiry is awaited by polling with a hard upper bound. */
class DeadlineBudgetTest {

    /** Spins until the budget is expired; fails the test if that takes more than 10 seconds of wall time. */
    private static void awaitExpiry(DeadlineBudget budget) {
        long giveUp = System.nanoTime() + 10_000_000_000L;
        while (!budget.expired()) {
            assertTrue(System.nanoTime() < giveUp, "budget did not expire within 10 s");
            Thread.onSpinWait();
        }
    }

    @Test
    void aLargeBudgetIsFreshAndNotExpired() {
        DeadlineBudget budget = DeadlineBudget.ofMillis(60_000);
        assertEquals(60_000L, budget.totalMs());
        assertFalse(budget.expired());
        long remaining = budget.remainingMs();
        assertTrue(remaining > 0 && remaining <= 60_000L, "remaining " + remaining);
        long timeout = budget.courierTimeoutMs(50);
        assertTrue(timeout >= 1 && timeout <= 60_000L - 50 + 1, "timeout " + timeout);
    }

    @Test
    void remainingNeverIncreases() {
        DeadlineBudget budget = DeadlineBudget.ofMillis(5_000);
        long previous = budget.remainingMs();
        for (int i = 0; i < 1_000; i++) {
            long now = budget.remainingMs();
            assertTrue(now <= previous, "remaining grew from " + previous + " to " + now);
            assertTrue(now >= 0);
            previous = now;
        }
    }

    @Test
    void aTinyBudgetExpiresAndRemainingStaysAtZero() {
        DeadlineBudget budget = DeadlineBudget.ofMillis(2);
        awaitExpiry(budget);
        assertTrue(budget.expired());
        assertEquals(0L, budget.remainingMs());
        for (int i = 0; i < 100; i++) {
            assertEquals(0L, budget.remainingMs());
        }
        assertEquals(2L, budget.totalMs());
    }

    @Test
    void aZeroBudgetIsExpiredImmediately() {
        DeadlineBudget budget = DeadlineBudget.ofMillis(0);
        assertTrue(budget.expired());
        assertEquals(0L, budget.remainingMs());
    }

    @Test
    void courierTimeoutIsAtLeastOneMillisecondEvenWhenSpent() {
        DeadlineBudget tiny = DeadlineBudget.ofMillis(1);
        awaitExpiry(tiny);
        assertEquals(1L, tiny.courierTimeoutMs(50));
        assertEquals(1L, tiny.courierTimeoutMs(0));
        assertEquals(1L, tiny.courierTimeoutMs(10_000));
        // a reserve larger than the whole budget also leaves one millisecond
        assertEquals(1L, DeadlineBudget.ofMillis(30).courierTimeoutMs(50));
    }

    @Test
    void courierTimeoutSubtractsTheReserve() {
        DeadlineBudget budget = DeadlineBudget.ofMillis(60_000);
        long timeout = budget.courierTimeoutMs(1_000);
        assertTrue(timeout >= 58_000 && timeout <= 59_000, "timeout " + timeout);
        assertTrue(budget.courierTimeoutMs(0) >= timeout);
    }

    @Test
    void aNegativeBudgetIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> DeadlineBudget.ofMillis(-1));
    }
}
`````

## `backend/core/src/test/java/com/senior/parcelpath/core/domain/CursorTest.java`

`````java
package com.senior.parcelpath.core.domain;

import com.senior.parcelpath.core.api.ParcelPathException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests of the opaque keyset cursors. */
class CursorTest {

    private static String b64(String plain) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(plain.getBytes(StandardCharsets.UTF_8));
    }

    private static void assertInvalid(Executable call) {
        ParcelPathException e = assertThrows(ParcelPathException.class, call);
        assertEquals(400, e.httpStatus());
        assertEquals("invalid_cursor", e.code());
    }

    @Test
    void seqRoundTrip() {
        for (int seq : new int[] {1, 2, 20, 44, 100, 999_999_999}) {
            assertEquals(seq, Cursor.decodeSeq(Cursor.encodeSeq(seq)));
        }
    }

    @Test
    void idRoundTrip() {
        for (String id : new String[] {"PP-000001", "PP-000050", "PP-999999"}) {
            assertEquals(id, Cursor.decodeId(Cursor.encodeId(id)));
        }
    }

    @Test
    void encodingIsBase64UrlWithoutPaddingOfTheDocumentedText() {
        assertEquals("aDE6NQ", Cursor.encodeSeq(5));
        assertEquals(b64("l1:PP-000042"), Cursor.encodeId("PP-000042"));
        for (int seq = 1; seq < 300; seq++) {
            String cursor = Cursor.encodeSeq(seq);
            assertFalse(cursor.contains("="), cursor);
            assertFalse(cursor.contains("+") || cursor.contains("/"), cursor);
        }
    }

    @Test
    void tamperedSeqCursorsAreRejected() {
        String good = Cursor.encodeSeq(20);
        assertInvalid(() -> Cursor.decodeSeq(good + "A"));
        assertInvalid(() -> Cursor.decodeSeq(good.substring(0, good.length() - 1)));
        assertInvalid(() -> Cursor.decodeSeq(good + "=="));
        assertInvalid(() -> Cursor.decodeSeq(good.replace('D', '*')));
        assertInvalid(() -> Cursor.decodeSeq("not-a-cursor"));
        assertInvalid(() -> Cursor.decodeSeq("garbage"));
    }

    @Test
    void tamperedIdCursorsAreRejected() {
        String good = Cursor.encodeId("PP-000010");
        assertInvalid(() -> Cursor.decodeId(good + "A"));
        assertInvalid(() -> Cursor.decodeId(good.substring(0, good.length() - 2)));
        assertInvalid(() -> Cursor.decodeId(b64("l1:PP-12")));
        assertInvalid(() -> Cursor.decodeId(b64("l1:pp-000010")));
        assertInvalid(() -> Cursor.decodeId("not-a-cursor"));
    }

    @Test
    void wrongPrefixIsRejected() {
        assertInvalid(() -> Cursor.decodeSeq(Cursor.encodeId("PP-000001")));
        assertInvalid(() -> Cursor.decodeId(Cursor.encodeSeq(5)));
        assertInvalid(() -> Cursor.decodeSeq(b64("h2:5")));
        assertInvalid(() -> Cursor.decodeSeq(b64("5")));
        assertInvalid(() -> Cursor.decodeId(b64("PP-000001")));
    }

    @Test
    void nonPositiveOrNonCanonicalSeqIsRejected() {
        assertInvalid(() -> Cursor.decodeSeq(b64("h1:0")));
        assertInvalid(() -> Cursor.decodeSeq(b64("h1:-3")));
        assertInvalid(() -> Cursor.decodeSeq(b64("h1:+3")));
        assertInvalid(() -> Cursor.decodeSeq(b64("h1:05")));
        assertInvalid(() -> Cursor.decodeSeq(b64("h1:")));
        assertInvalid(() -> Cursor.decodeSeq(b64("h1:abc")));
        assertInvalid(() -> Cursor.decodeSeq(b64("h1:5 ")));
        assertInvalid(() -> Cursor.decodeSeq(b64("h1:99999999999")));
        assertThrows(IllegalArgumentException.class, () -> Cursor.encodeSeq(0));
        assertThrows(IllegalArgumentException.class, () -> Cursor.encodeSeq(-1));
    }

    @Test
    void nullEmptyAndOversizeCursorsAreRejected() {
        assertInvalid(() -> Cursor.decodeSeq(null));
        assertInvalid(() -> Cursor.decodeSeq(""));
        assertInvalid(() -> Cursor.decodeId(null));
        assertInvalid(() -> Cursor.decodeId(""));
        assertInvalid(() -> Cursor.decodeSeq("A".repeat(500)));
    }
}
`````

## `backend/core/src/test/java/com/senior/parcelpath/core/domain/ParcelIdTest.java`

`````java
package com.senior.parcelpath.core.domain;

import com.senior.parcelpath.core.api.ParcelPathException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the tracking number format. */
class ParcelIdTest {

    @Test
    void acceptsWellFormedIds() {
        assertTrue(ParcelId.isValid("PP-000001"));
        assertTrue(ParcelId.isValid("PP-000050"));
        assertTrue(ParcelId.isValid("PP-999999"));
    }

    @Test
    void rejectsMalformedIds() {
        String[] bad = {null, "", " ", "PP-12", "pp-000001", "PP-0000011", "PP-00000A", "PP000001", "XX-000001",
                "PP-000001 ", " PP-000001", "PP-000001\n", "PP--00001", "PP-+00001", "PP-00001١"};
        for (String id : bad) {
            assertFalse(ParcelId.isValid(id), "must be invalid: " + id);
        }
    }

    @Test
    void formatsIndexesWithSixDigits() {
        assertEquals("PP-000001", ParcelId.format(1));
        assertEquals("PP-000050", ParcelId.format(50));
        assertEquals("PP-000100", ParcelId.format(100));
        assertEquals("PP-999999", ParcelId.format(999_999));
    }

    @Test
    void formatRejectsOutOfRangeIndexes() {
        assertThrows(IllegalArgumentException.class, () -> ParcelId.format(0));
        assertThrows(IllegalArgumentException.class, () -> ParcelId.format(-1));
        assertThrows(IllegalArgumentException.class, () -> ParcelId.format(1_000_000));
    }

    @Test
    void indexIsTheInverseOfFormat() {
        for (int i : new int[] {1, 7, 50, 100, 4321, 999_999}) {
            assertEquals(i, ParcelId.index(ParcelId.format(i)));
        }
    }

    @Test
    void indexOfAMalformedIdIsInvalidParcelId() {
        ParcelPathException e = assertThrows(ParcelPathException.class, () -> ParcelId.index("PP-12"));
        assertEquals(400, e.httpStatus());
        assertEquals("invalid_parcel_id", e.code());
        assertThrows(ParcelPathException.class, () -> ParcelId.index(null));
    }
}
`````

## `backend/core/src/test/java/com/senior/parcelpath/core/service/FixtureTest.java`

`````java
package com.senior.parcelpath.core.service;

import com.senior.parcelpath.core.api.HistoryPage;
import com.senior.parcelpath.core.api.TrackingView;
import com.senior.parcelpath.core.domain.Parcel;
import com.senior.parcelpath.core.domain.ParcelId;
import com.senior.parcelpath.core.domain.ParcelStatus;
import com.senior.parcelpath.core.domain.TrackingEvent;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.EnumMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the deterministic fixture of brief section 4. */
class FixtureTest {

    private final List<Fixture.Entry> entries = Fixture.build();

    @Test
    void hasThirtyFortyThirtyParcels() {
        Map<ParcelStatus, Integer> counts = new EnumMap<>(ParcelStatus.class);
        for (Fixture.Entry e : entries) {
            counts.merge(e.parcel().status(), 1, Integer::sum);
        }
        assertEquals(100, entries.size());
        assertEquals(30, counts.get(ParcelStatus.CREATED));
        assertEquals(40, counts.get(ParcelStatus.IN_TRANSIT));
        assertEquals(30, counts.get(ParcelStatus.DELIVERED));
    }

    @Test
    void hasThreeHundredEightyThreeEventsSplitThirtyTwoHundredThreeOneHundredFifty() {
        int total = 0;
        Map<ParcelStatus, Integer> eventsByStatus = new EnumMap<>(ParcelStatus.class);
        for (Fixture.Entry e : entries) {
            total += e.events().size();
            eventsByStatus.merge(e.parcel().status(), e.events().size(), Integer::sum);
        }
        assertEquals(383, total);
        assertEquals(30, eventsByStatus.get(ParcelStatus.CREATED));
        assertEquals(203, eventsByStatus.get(ParcelStatus.IN_TRANSIT));
        assertEquals(150, eventsByStatus.get(ParcelStatus.DELIVERED));
    }

    @Test
    void specialParcelHasFortyFiveEvents() {
        Fixture.Entry special = entries.get(49);
        assertEquals("PP-000050", special.parcel().id());
        assertEquals(ParcelStatus.IN_TRANSIT, special.parcel().status());
        assertEquals(45, special.events().size());
        // every other IN_TRANSIT parcel has 2..6 events
        for (int i = 31; i <= 70; i++) {
            if (i != 50) {
                int size = entries.get(i - 1).events().size();
                assertTrue(size >= 2 && size <= 6, "PP-" + i + " has " + size);
            }
        }
    }

    @Test
    void idsAreContiguousFromOneToOneHundred() {
        for (int i = 1; i <= 100; i++) {
            assertEquals(ParcelId.format(i), entries.get(i - 1).parcel().id());
        }
    }

    @Test
    void firstAndLastEventStatusesMatchTheParcelStatus() {
        for (Fixture.Entry e : entries) {
            List<TrackingEvent> events = e.events();
            assertEquals(ParcelStatus.CREATED, events.get(0).status());
            assertEquals(e.parcel().status(), events.get(events.size() - 1).status(), e.parcel().id());
            // CREATED only first, DELIVERED only last
            for (int k = 1; k < events.size(); k++) {
                assertNotEquals(ParcelStatus.CREATED, events.get(k).status());
                if (k < events.size() - 1) {
                    assertEquals(ParcelStatus.IN_TRANSIT, events.get(k).status());
                }
            }
        }
    }

    @Test
    void sequencesAreContiguousTimesAreThirtyMinutesApartAndFixtureEventsHaveNoEventId() {
        for (Fixture.Entry e : entries) {
            Parcel p = e.parcel();
            for (int k = 0; k < e.events().size(); k++) {
                TrackingEvent ev = e.events().get(k);
                assertEquals(k + 1, ev.seq());
                assertEquals(p.createdAt().plusSeconds(1800L * k), ev.occurredAt());
                assertNull(ev.eventId());
                assertNotNull(ev.location());
                assertNotNull(ev.note());
            }
        }
    }

    @Test
    void estimatedDeliveryIsNullOnlyForDeliveredParcels() {
        for (Fixture.Entry e : entries) {
            Parcel p = e.parcel();
            if (p.status() == ParcelStatus.DELIVERED) {
                assertNull(p.estimatedDelivery(), p.id());
            } else {
                assertEquals(p.createdAt().plusSeconds(72L * 3600), p.estimatedDelivery(), p.id());
            }
        }
    }

    @Test
    void originDiffersFromDestinationAndOtherAttributesFollowTheFormulas() {
        for (int i = 1; i <= 100; i++) {
            Parcel p = entries.get(i - 1).parcel();
            assertNotEquals(p.origin(), p.destination(), p.id());
            assertEquals(200 + (i * 37) % 4800, p.weightGrams());
            assertEquals(String.format("CR-%02d", (i % 5) + 1), p.courierId());
            assertEquals(Instant.parse("2026-01-01T00:00:00Z").plusSeconds(3600L * (i - 1)), p.createdAt());
        }
        Parcel first = entries.get(0).parcel();
        assertEquals("Eastmere", first.origin());
        assertEquals("Highfield", first.destination());
        assertEquals(237, first.weightGrams());
        assertEquals("CR-02", first.courierId());
    }

    @Test
    void deliveredParcelsEndAtTheDestinationCity() {
        for (Fixture.Entry e : entries) {
            if (e.parcel().status() == ParcelStatus.DELIVERED) {
                TrackingEvent last = e.events().get(e.events().size() - 1);
                assertEquals(e.parcel().destination(), last.location());
                assertEquals("Delivered to recipient", last.note());
            }
            assertEquals(e.parcel().origin(), e.events().get(0).location());
            assertEquals("Label created", e.events().get(0).note());
        }
    }

    @Test
    void buildIsDeterministic() {
        assertEquals(entries, Fixture.build());
    }

    @Test
    void serviceExposesTheSameFixture() {
        TrackingService service = new TrackingService(Clock.fixed(Instant.parse("2026-02-01T00:00:00Z"), ZoneOffset.UTC));
        assertEquals(100, service.parcelCount());
        assertEquals(383, service.eventCount());
        TrackingView special = service.tracking("PP-000050");
        assertEquals(45, special.eventCount());
        assertEquals("IN_TRANSIT", special.status());
        assertEquals("Southgate", special.origin());
        assertEquals("Lakeside", special.destination());
        assertEquals(2050, special.weightGrams());
        assertEquals("CR-01", special.courierId());
        assertEquals("2026-01-06T01:00:00Z", special.estimatedDelivery());
        HistoryPage all = service.history("PP-000050", 100, null);
        assertEquals(45, all.items().size());
    }
}
`````

## `backend/core/src/test/java/com/senior/parcelpath/core/service/TrackingServiceTest.java`

`````java
package com.senior.parcelpath.core.service;

import com.senior.parcelpath.core.api.AddEventResult;
import com.senior.parcelpath.core.api.EventCommand;
import com.senior.parcelpath.core.api.EventView;
import com.senior.parcelpath.core.api.HistoryPage;
import com.senior.parcelpath.core.api.ParcelPage;
import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.api.ParcelSummary;
import com.senior.parcelpath.core.api.TrackingView;
import com.senior.parcelpath.core.domain.Cursor;
import com.senior.parcelpath.core.domain.ParcelStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the business rules of {@link TrackingService}: reads, pagination, validation, idempotency, concurrency. */
class TrackingServiceTest {

    private static final Instant NOW = Instant.parse("2026-02-01T10:15:30.789Z");
    private static final String CREATED_PARCEL = "PP-000001";
    private static final String TRANSIT_PARCEL = "PP-000040";
    private static final String DELIVERED_PARCEL = "PP-000100";
    private static final String SPECIAL_PARCEL = "PP-000050";

    private TrackingService service;

    @BeforeEach
    void setUp() {
        service = new TrackingService(Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static EventCommand cmd(String eventId, String status, String location, String note) {
        return new EventCommand(eventId, status, location, note);
    }

    private static void assertError(int httpStatus, String code, Executable call) {
        ParcelPathException e = assertThrows(ParcelPathException.class, call);
        assertEquals(httpStatus, e.httpStatus());
        assertEquals(code, e.code());
        assertNotNull(e.getMessage());
    }

    private List<Integer> allSeqs(String parcelId) {
        List<Integer> seqs = new ArrayList<>();
        String cursor = null;
        for (int guard = 0; guard < 100; guard++) {
            HistoryPage page = service.history(parcelId, 100, cursor);
            for (EventView e : page.items()) {
                seqs.add(e.seq());
            }
            cursor = page.nextCursor();
            if (cursor == null) {
                return seqs;
            }
        }
        throw new AssertionError("history did not end");
    }

    // ------------------------------------------------------------------------------------------ tracking

    @Test
    void trackingOfTheSpecialParcel() {
        TrackingView v = service.tracking(SPECIAL_PARCEL);
        assertEquals(SPECIAL_PARCEL, v.parcelId());
        assertEquals("IN_TRANSIT", v.status());
        assertEquals(45, v.eventCount());
        assertEquals(45, v.lastEvent().seq());
        assertEquals("IN_TRANSIT", v.lastEvent().status());
        assertEquals("Scanned at hub", v.lastEvent().note());
        assertEquals("2026-01-06T01:00:00Z", v.estimatedDelivery());
        assertTrue(v.lastEvent().occurredAt().endsWith("Z"));
    }

    @Test
    void trackingOfADeliveredParcelHasNoEstimatedDelivery() {
        TrackingView v = service.tracking(DELIVERED_PARCEL);
        assertEquals("DELIVERED", v.status());
        assertNull(v.estimatedDelivery());
        assertEquals("DELIVERED", v.lastEvent().status());
        assertEquals("Delivered to recipient", v.lastEvent().note());
    }

    @Test
    void trackingOfACreatedParcelHasOneEvent() {
        TrackingView v = service.tracking(CREATED_PARCEL);
        assertEquals("CREATED", v.status());
        assertEquals(1, v.eventCount());
        assertEquals(1, v.lastEvent().seq());
        assertEquals("2026-01-01T00:00:00Z", v.lastEvent().occurredAt());
        assertEquals("Label created", v.lastEvent().note());
    }

    @Test
    void trackingRejectsInvalidAndUnknownIds() {
        assertError(400, "invalid_parcel_id", () -> service.tracking("PP-12"));
        assertError(400, "invalid_parcel_id", () -> service.tracking("pp-000001"));
        assertError(400, "invalid_parcel_id", () -> service.tracking(null));
        assertError(404, "parcel_not_found", () -> service.tracking("PP-000101"));
        assertError(404, "parcel_not_found", () -> service.tracking("PP-000999"));
        assertError(404, "parcel_not_found", () -> service.tracking("PP-000000"));
    }

    // ------------------------------------------------------------------------------------------ history

    @Test
    void historyPagesAreTwentyTwentyAndFive() {
        HistoryPage p1 = service.history(SPECIAL_PARCEL, 20, null);
        assertEquals(20, p1.items().size());
        assertEquals(20, p1.limit());
        assertEquals(SPECIAL_PARCEL, p1.parcelId());
        assertNotNull(p1.nextCursor());
        assertEquals(1, p1.items().get(0).seq());
        assertEquals(20, p1.items().get(19).seq());
        assertEquals("CREATED", p1.items().get(0).status());

        HistoryPage p2 = service.history(SPECIAL_PARCEL, 20, p1.nextCursor());
        assertEquals(20, p2.items().size());
        assertNotNull(p2.nextCursor());
        assertEquals(21, p2.items().get(0).seq());
        assertEquals(40, p2.items().get(19).seq());

        HistoryPage p3 = service.history(SPECIAL_PARCEL, 20, p2.nextCursor());
        assertEquals(5, p3.items().size());
        assertNull(p3.nextCursor());
        assertEquals(41, p3.items().get(0).seq());
        assertEquals(45, p3.items().get(4).seq());
    }

    @Test
    void historyWithLimitOneHundredReturnsEverythingWithoutACursor() {
        HistoryPage page = service.history(SPECIAL_PARCEL, 100, null);
        assertEquals(45, page.items().size());
        assertNull(page.nextCursor());
        assertEquals(100, page.limit());
    }

    @Test
    void historyOfExactlyOnePageHasNoNextCursor() {
        HistoryPage page = service.history(SPECIAL_PARCEL, 45, null);
        assertEquals(45, page.items().size());
        assertNull(page.nextCursor());
        HistoryPage almost = service.history(SPECIAL_PARCEL, 44, null);
        assertEquals(44, almost.items().size());
        assertEquals(Cursor.encodeSeq(44), almost.nextCursor());
    }

    @Test
    void historyTreatsNullAndEmptyCursorAsTheFirstPage() {
        assertEquals(1, service.history(SPECIAL_PARCEL, 5, null).items().get(0).seq());
        assertEquals(1, service.history(SPECIAL_PARCEL, 5, "").items().get(0).seq());
    }

    @Test
    void historyCursorAtOrBeyondTheEndGivesAnEmptyPage() {
        HistoryPage atEnd = service.history(SPECIAL_PARCEL, 20, Cursor.encodeSeq(45));
        assertTrue(atEnd.items().isEmpty());
        assertNull(atEnd.nextCursor());
        HistoryPage beyond = service.history(SPECIAL_PARCEL, 20, Cursor.encodeSeq(5000));
        assertTrue(beyond.items().isEmpty());
        assertNull(beyond.nextCursor());
    }

    @Test
    void historyRejectsBadInput() {
        assertError(400, "invalid_parcel_id", () -> service.history("PP-12", 20, null));
        assertError(400, "invalid_limit", () -> service.history(SPECIAL_PARCEL, 0, null));
        assertError(400, "invalid_limit", () -> service.history(SPECIAL_PARCEL, 101, null));
        assertError(400, "invalid_limit", () -> service.history(SPECIAL_PARCEL, -5, null));
        assertError(400, "invalid_cursor", () -> service.history(SPECIAL_PARCEL, 20, "not-a-cursor"));
        assertError(400, "invalid_cursor", () -> service.history(SPECIAL_PARCEL, 20, Cursor.encodeId("PP-000001")));
        assertError(404, "parcel_not_found", () -> service.history("PP-000999", 20, null));
        // 400 rules are checked before the 404 lookup
        assertError(400, "invalid_cursor", () -> service.history("PP-000999", 20, "not-a-cursor"));
    }

    @Test
    void anEventAppendedBetweenPagesIsNeitherDuplicatedNorSkipped() {
        HistoryPage first = service.history(SPECIAL_PARCEL, 20, null);
        service.addEvent(SPECIAL_PARCEL, cmd("between-pages-1", "IN_TRANSIT", "Aster Hub", "late scan"));
        List<Integer> seqs = new ArrayList<>();
        first.items().forEach(e -> seqs.add(e.seq()));
        String cursor = first.nextCursor();
        while (cursor != null) {
            HistoryPage page = service.history(SPECIAL_PARCEL, 20, cursor);
            page.items().forEach(e -> seqs.add(e.seq()));
            cursor = page.nextCursor();
        }
        assertEquals(46, seqs.size());
        for (int i = 0; i < seqs.size(); i++) {
            assertEquals(i + 1, seqs.get(i));
        }
    }

    // ------------------------------------------------------------------------------------------ list

    @Test
    void listWalksFivePagesOfTwentyInAscendingOrder() {
        List<String> ids = new ArrayList<>();
        String cursor = null;
        int pages = 0;
        do {
            ParcelPage page = service.list(Optional.empty(), 20, cursor);
            assertEquals(20, page.limit());
            assertEquals(20, page.items().size());
            page.items().forEach(p -> ids.add(p.parcelId()));
            cursor = page.nextCursor();
            pages++;
            if (pages < 5) {
                assertNotNull(cursor);
            }
        } while (cursor != null && pages < 10);
        assertEquals(5, pages);
        assertNull(cursor);
        assertEquals(100, ids.size());
        assertEquals(100, new HashSet<>(ids).size());
        for (int i = 0; i < 100; i++) {
            assertEquals(String.format("PP-%06d", i + 1), ids.get(i));
        }
    }

    @Test
    void listWithLimitOneHundredIsASinglePage() {
        ParcelPage page = service.list(Optional.empty(), 100, null);
        assertEquals(100, page.items().size());
        assertNull(page.nextCursor());
        assertEquals(100, page.limit());
        ParcelSummary last = page.items().get(99);
        assertEquals("PP-000100", last.parcelId());
        assertEquals("DELIVERED", last.status());
    }

    @Test
    void listStatusFilterReturnsThirtyFortyThirty() {
        assertEquals(30, countWalking(Optional.of(ParcelStatus.CREATED), 7));
        assertEquals(40, countWalking(Optional.of(ParcelStatus.IN_TRANSIT), 15));
        assertEquals(30, countWalking(Optional.of(ParcelStatus.DELIVERED), 100));
        assertEquals(100, countWalking(Optional.empty(), 33));
    }

    private int countWalking(Optional<ParcelStatus> filter, int limit) {
        int count = 0;
        String previous = "";
        String cursor = null;
        for (int guard = 0; guard < 200; guard++) {
            ParcelPage page = service.list(filter, limit, cursor);
            for (ParcelSummary s : page.items()) {
                filter.ifPresent(f -> assertEquals(f.name(), s.status()));
                assertTrue(s.parcelId().compareTo(previous) > 0);
                previous = s.parcelId();
                count++;
            }
            cursor = page.nextCursor();
            if (cursor == null) {
                return count;
            }
        }
        throw new AssertionError("list did not end");
    }

    @Test
    void listNextCursorIsNullWhenTheFilteredRemainderFitsExactly() {
        ParcelPage page = service.list(Optional.of(ParcelStatus.DELIVERED), 30, null);
        assertEquals(30, page.items().size());
        assertNull(page.nextCursor());
        ParcelPage shorter = service.list(Optional.of(ParcelStatus.DELIVERED), 29, null);
        assertEquals(29, shorter.items().size());
        assertNotNull(shorter.nextCursor());
        ParcelPage rest = service.list(Optional.of(ParcelStatus.DELIVERED), 29, shorter.nextCursor());
        assertEquals(1, rest.items().size());
        assertNull(rest.nextCursor());
    }

    @Test
    void listRejectsBadInputAndAcceptsANullFilter() {
        assertError(400, "invalid_limit", () -> service.list(Optional.empty(), 0, null));
        assertError(400, "invalid_limit", () -> service.list(Optional.empty(), 101, null));
        assertError(400, "invalid_cursor", () -> service.list(Optional.empty(), 20, "not-a-cursor"));
        assertError(400, "invalid_cursor", () -> service.list(Optional.empty(), 20, Cursor.encodeSeq(3)));
        assertEquals(20, service.list(null, 20, null).items().size());
        assertEquals(20, service.list(Optional.empty(), 20, "").items().size());
        assertTrue(service.list(Optional.empty(), 20, Cursor.encodeId("PP-000100")).items().isEmpty());
    }

    // ------------------------------------------------------------------------------------------ addEvent

    @Test
    void addEventHappyPathAppendsAndUpdatesTheParcel() {
        AddEventResult r = service.addEvent(CREATED_PARCEL, cmd("evt-0000001", "IN_TRANSIT", "Aster Hub", "picked up"));
        assertFalse(r.replayed());
        assertEquals("evt-0000001", r.eventId());
        assertEquals(2, r.event().seq());
        assertEquals("IN_TRANSIT", r.event().status());
        assertEquals("Aster Hub", r.event().location());
        assertEquals("picked up", r.event().note());
        assertEquals("2026-02-01T10:15:30Z", r.event().occurredAt());

        TrackingView v = service.tracking(CREATED_PARCEL);
        assertEquals("IN_TRANSIT", v.status());
        assertEquals(2, v.eventCount());
        assertEquals(r.event(), v.lastEvent());
        assertEquals("2026-01-04T00:00:00Z", v.estimatedDelivery());
        assertEquals(384, service.eventCount());
        assertEquals(100, service.parcelCount());
    }

    @Test
    void aNullNoteIsStoredAsAnEmptyString() {
        AddEventResult r = service.addEvent(TRANSIT_PARCEL, cmd("evt-0000002", "IN_TRANSIT", "Birch Depot", null));
        assertEquals("", r.event().note());
    }

    @Test
    void deliveringClearsTheEstimateAndBlocksFurtherEvents() {
        AddEventResult r = service.addEvent(TRANSIT_PARCEL, cmd("evt-0000003", "DELIVERED", "Northvale", "left at door"));
        assertFalse(r.replayed());
        TrackingView v = service.tracking(TRANSIT_PARCEL);
        assertEquals("DELIVERED", v.status());
        assertNull(v.estimatedDelivery());
        assertError(409, "already_delivered", () -> service.courierFor(TRANSIT_PARCEL));
        assertError(409, "invalid_transition",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000004", "IN_TRANSIT", "Aster Hub", null)));
        assertError(409, "invalid_transition",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000005", "DELIVERED", "Aster Hub", null)));
    }

    @Test
    void theSameEventIdWithTheSameContentIsAReplay() {
        EventCommand command = cmd("evt-0000006", "IN_TRANSIT", "Cedar Hub", "scan");
        AddEventResult first = service.addEvent(TRANSIT_PARCEL, command);
        int countAfterFirst = service.tracking(TRANSIT_PARCEL).eventCount();
        AddEventResult second = service.addEvent(TRANSIT_PARCEL, command);
        assertFalse(first.replayed());
        assertTrue(second.replayed());
        assertEquals(first.event(), second.event());
        assertEquals(countAfterFirst, service.tracking(TRANSIT_PARCEL).eventCount());
        assertEquals(384, service.eventCount());
    }

    @Test
    void aReplayWithANullNoteMatchesTheStoredEmptyNote() {
        service.addEvent(TRANSIT_PARCEL, cmd("evt-0000007", "IN_TRANSIT", "Cedar Hub", null));
        AddEventResult again = service.addEvent(TRANSIT_PARCEL, cmd("evt-0000007", "IN_TRANSIT", "Cedar Hub", ""));
        assertTrue(again.replayed());
    }

    @Test
    void aReplayStillWorksAfterTheParcelWasDelivered() {
        EventCommand delivered = cmd("evt-0000008", "DELIVERED", "Northvale", "ok");
        service.addEvent(TRANSIT_PARCEL, delivered);
        // The transition rule would now refuse it, but the idempotency check comes first.
        assertTrue(service.addEvent(TRANSIT_PARCEL, delivered).replayed());
    }

    @Test
    void theSameEventIdWithDifferentContentIsRejected() {
        service.addEvent(TRANSIT_PARCEL, cmd("evt-0000009", "IN_TRANSIT", "Cedar Hub", "scan"));
        int count = service.tracking(TRANSIT_PARCEL).eventCount();
        assertError(409, "event_id_reused",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000009", "IN_TRANSIT", "Dune Depot", "scan")));
        assertError(409, "event_id_reused",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000009", "IN_TRANSIT", "Cedar Hub", "other")));
        assertError(409, "event_id_reused",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000009", "DELIVERED", "Cedar Hub", "scan")));
        assertEquals(count, service.tracking(TRANSIT_PARCEL).eventCount());
    }

    @Test
    void eventIdsAreScopedPerParcel() {
        AddEventResult a = service.addEvent(TRANSIT_PARCEL, cmd("shared-event-id", "IN_TRANSIT", "Cedar Hub", null));
        AddEventResult b = service.addEvent("PP-000041", cmd("shared-event-id", "IN_TRANSIT", "Cedar Hub", null));
        assertFalse(a.replayed());
        assertFalse(b.replayed());
    }

    @Test
    void invalidTransitionsAreRejectedAndNothingIsAppended() {
        // CREATED can never be posted, whatever the current status
        assertError(409, "invalid_transition",
                () -> service.addEvent(CREATED_PARCEL, cmd("evt-0000010", "CREATED", "Aster Hub", null)));
        assertError(409, "invalid_transition",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000011", "CREATED", "Aster Hub", null)));
        assertError(409, "invalid_transition",
                () -> service.addEvent(DELIVERED_PARCEL, cmd("evt-0000012", "CREATED", "Aster Hub", null)));
        // CREATED -> DELIVERED is not allowed, DELIVERED is final
        assertError(409, "invalid_transition",
                () -> service.addEvent(CREATED_PARCEL, cmd("evt-0000013", "DELIVERED", "Aster Hub", null)));
        assertError(409, "invalid_transition",
                () -> service.addEvent(DELIVERED_PARCEL, cmd("evt-0000014", "IN_TRANSIT", "Aster Hub", null)));
        assertError(409, "invalid_transition",
                () -> service.addEvent(DELIVERED_PARCEL, cmd("evt-0000015", "DELIVERED", "Aster Hub", null)));
        assertEquals(383, service.eventCount());
        assertEquals("CREATED", service.tracking(CREATED_PARCEL).status());
    }

    @Test
    void aRejectedEventIdCanBeUsedAgainWithAValidTransition() {
        assertError(409, "invalid_transition",
                () -> service.addEvent(CREATED_PARCEL, cmd("evt-0000016", "DELIVERED", "Aster Hub", null)));
        AddEventResult r = service.addEvent(CREATED_PARCEL, cmd("evt-0000016", "IN_TRANSIT", "Aster Hub", null));
        assertFalse(r.replayed());
    }

    @Test
    void addEventValidatesTheParcelId() {
        EventCommand ok = cmd("evt-0000017", "IN_TRANSIT", "Aster Hub", null);
        assertError(400, "invalid_parcel_id", () -> service.addEvent("PP-12", ok));
        assertError(400, "invalid_parcel_id", () -> service.addEvent(null, ok));
        assertError(404, "parcel_not_found", () -> service.addEvent("PP-000999", ok));
    }

    @Test
    void addEventValidatesTheEventId() {
        String[] bad = {null, "", "short", "1234567", "a".repeat(65), "has space 123", "bad/char/id", "emoji-id-éé"};
        for (String id : bad) {
            assertError(400, "invalid_request",
                    () -> service.addEvent(TRANSIT_PARCEL, cmd(id, "IN_TRANSIT", "Aster Hub", null)));
        }
        assertFalse(service.addEvent(TRANSIT_PARCEL, cmd("12345678", "IN_TRANSIT", "Aster Hub", null)).replayed());
        assertFalse(service.addEvent(TRANSIT_PARCEL, cmd("a".repeat(64), "IN_TRANSIT", "Aster Hub", null)).replayed());
        assertFalse(service.addEvent(TRANSIT_PARCEL, cmd("A.b_c-d.e_f-1", "IN_TRANSIT", "Aster Hub", null)).replayed());
    }

    @Test
    void addEventValidatesTheStatus() {
        assertError(400, "invalid_request",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000018", null, "Aster Hub", null)));
        String[] unknown = {"", "LOST", "in_transit", "In_Transit", " IN_TRANSIT", "IN_TRANSIT ", "DELIVERED!"};
        for (String status : unknown) {
            assertError(400, "invalid_status",
                    () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000019", status, "Aster Hub", null)));
        }
    }

    @Test
    void addEventValidatesTheLocation() {
        String[] bad = {null, "", "<script>", "Aster;Hub", "x".repeat(61), "café", "line\nbreak"};
        for (String location : bad) {
            assertError(400, "invalid_request",
                    () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000020", "IN_TRANSIT", location, null)));
        }
        assertFalse(service.addEvent(TRANSIT_PARCEL, cmd("evt-0000021", "IN_TRANSIT", "x".repeat(60), null)).replayed());
        assertFalse(service.addEvent(TRANSIT_PARCEL, cmd("evt-0000022", "IN_TRANSIT", "St. John's, Hub-2", null)).replayed());
    }

    @Test
    void addEventValidatesTheNote() {
        assertError(400, "invalid_request",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000023", "IN_TRANSIT", "Aster Hub", "n".repeat(201))));
        assertError(400, "invalid_request",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000024", "IN_TRANSIT", "Aster Hub", "two\nlines")));
        assertError(400, "invalid_request",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000025", "IN_TRANSIT", "Aster Hub", "tab\there")));
        assertError(400, "invalid_request",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000026", "IN_TRANSIT", "Aster Hub", "nul\u0000char")));
        AddEventResult r = service.addEvent(TRANSIT_PARCEL, cmd("evt-0000027", "IN_TRANSIT", "Aster Hub", "n".repeat(200)));
        assertEquals(200, r.event().note().length());
    }

    @Test
    void addEventRejectsAMissingCommand() {
        assertError(400, "invalid_request", () -> service.addEvent(TRANSIT_PARCEL, null));
    }

    @Test
    void validationOrderIsParcelThenEventIdThenStatusThenLocationThenNoteThenTransition() {
        // unknown parcel wins over everything in the body
        assertError(404, "parcel_not_found", () -> service.addEvent("PP-000999", cmd(null, null, null, null)));
        // eventId before status
        assertError(400, "invalid_request", () -> service.addEvent(TRANSIT_PARCEL, cmd("bad", "LOST", "<>", "x")));
        // status before location
        assertError(400, "invalid_status",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000028", "LOST", "<>", "x".repeat(300))));
        // all fields valid, only the transition is wrong: transition (409) comes last
        assertError(409, "invalid_transition",
                () -> service.addEvent(DELIVERED_PARCEL, cmd("evt-0000029", "IN_TRANSIT", "Aster Hub", null)));
        // a field violation wins over a transition violation
        assertError(400, "invalid_request",
                () -> service.addEvent(DELIVERED_PARCEL, cmd("evt-0000030", "IN_TRANSIT", "<>", null)));
    }

    @Test
    void occurredAtIsTheClockInstantTruncatedToSeconds() {
        AddEventResult r = service.addEvent(TRANSIT_PARCEL, cmd("evt-0000031", "IN_TRANSIT", "Aster Hub", null));
        assertEquals("2026-02-01T10:15:30Z", r.event().occurredAt());
        assertFalse(r.event().occurredAt().contains("."));
    }

    // ------------------------------------------------------------------------------------------ courierFor, reset

    @Test
    void courierForReturnsTheAssignedCourierOrRefusesDelivered() {
        assertEquals("CR-02", service.courierFor(CREATED_PARCEL));
        assertEquals("CR-01", service.courierFor(SPECIAL_PARCEL));
        assertError(409, "already_delivered", () -> service.courierFor(DELIVERED_PARCEL));
        assertError(400, "invalid_parcel_id", () -> service.courierFor("PP-12"));
        assertError(404, "parcel_not_found", () -> service.courierFor("PP-000999"));
    }

    @Test
    void resetRestoresTheFixtureAndForgetsEventIds() {
        service.addEvent(TRANSIT_PARCEL, cmd("evt-0000032", "DELIVERED", "Northvale", null));
        service.addEvent(CREATED_PARCEL, cmd("evt-0000033", "IN_TRANSIT", "Aster Hub", null));
        assertEquals(385, service.eventCount());

        service.reset();

        assertEquals(100, service.parcelCount());
        assertEquals(383, service.eventCount());
        assertEquals("IN_TRANSIT", service.tracking(TRANSIT_PARCEL).status());
        assertEquals("CREATED", service.tracking(CREATED_PARCEL).status());
        assertEquals(45, service.tracking(SPECIAL_PARCEL).eventCount());
        // the event id is forgotten: the same id is a fresh append, not a replay
        AddEventResult again = service.addEvent(TRANSIT_PARCEL, cmd("evt-0000032", "DELIVERED", "Northvale", null));
        assertFalse(again.replayed());
    }

    // ------------------------------------------------------------------------------------------ concurrency

    @Test
    void concurrentAppendsGiveContiguousUniqueSequenceNumbers() throws Exception {
        final int threads = 16;
        final int perThread = 25;
        final int initial = service.tracking(TRANSIT_PARCEL).eventCount();
        final CyclicBarrier start = new CyclicBarrier(threads);
        final ConcurrentLinkedQueue<Integer> seqs = new ConcurrentLinkedQueue<>();
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        try {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                final int thread = t;
                Callable<Integer> worker = () -> {
                    start.await(30, TimeUnit.SECONDS);
                    int done = 0;
                    for (int n = 0; n < perThread; n++) {
                        String id = String.format("t%02d-n%02d-concurrent", thread, n);
                        AddEventResult r = service.addEvent(TRANSIT_PARCEL, cmd(id, "IN_TRANSIT", "Aster Hub", "load"));
                        assertFalse(r.replayed());
                        seqs.add(r.event().seq());
                        done++;
                    }
                    return done;
                };
                futures.add(executor.submit(worker));
            }
            for (Future<Integer> f : futures) {
                assertEquals(perThread, f.get(60, TimeUnit.SECONDS));
            }
        } finally {
            executor.shutdownNow();
        }

        int total = threads * perThread;
        assertEquals(total, seqs.size());
        Set<Integer> unique = new HashSet<>(seqs);
        assertEquals(total, unique.size(), "duplicate seq values");
        for (int seq = initial + 1; seq <= initial + total; seq++) {
            assertTrue(unique.contains(seq), "missing seq " + seq);
        }
        TrackingView v = service.tracking(TRANSIT_PARCEL);
        assertEquals(initial + total, v.eventCount());
        assertEquals(initial + total, v.lastEvent().seq());
        List<Integer> history = allSeqs(TRANSIT_PARCEL);
        assertEquals(initial + total, history.size());
        for (int i = 0; i < history.size(); i++) {
            assertEquals(i + 1, history.get(i));
        }
        assertEquals(383 + total, service.eventCount());
    }

    @Test
    void concurrentPostsOfTheSameEventIdAppendExactlyOnce() throws Exception {
        final int threads = 16;
        final String parcel = "PP-000041";
        final int initial = service.tracking(parcel).eventCount();
        final EventCommand command = cmd("same-event-for-all", "IN_TRANSIT", "Aster Hub", "race");
        final CyclicBarrier start = new CyclicBarrier(threads);
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        int fresh = 0;
        int replays = 0;
        try {
            List<Future<Boolean>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                Callable<Boolean> worker = () -> {
                    start.await(30, TimeUnit.SECONDS);
                    return service.addEvent(parcel, command).replayed();
                };
                futures.add(executor.submit(worker));
            }
            for (Future<Boolean> f : futures) {
                if (f.get(60, TimeUnit.SECONDS)) {
                    replays++;
                } else {
                    fresh++;
                }
            }
        } finally {
            executor.shutdownNow();
        }
        assertEquals(1, fresh);
        assertEquals(threads - 1, replays);
        assertEquals(initial + 1, service.tracking(parcel).eventCount());
    }
}
`````

## `backend/courier-sim/src/test/java/com/senior/parcelpath/courier/CourierSimTest.java`

`````java
package com.senior.parcelpath.courier;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of the courier simulator against a real server on an ephemeral loopback port, using the JDK HTTP client.
 * GENERATED / NOT EXECUTED. Every test starts its own simulator so counters and configuration never leak between tests.
 */
class CourierSimTest {

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(2))
            .build();

    private CourierSimMain.Handle sim;

    @BeforeEach
    void startSimulator() throws IOException {
        sim = CourierSimMain.start(0, 0);
    }

    @AfterEach
    void stopSimulator() {
        sim.stop();
    }

    @AfterAll
    static void closeClient() {
        CLIENT.close();
    }

    // ---------------------------------------------------------------- helpers

    private URI uri(String pathAndQuery) {
        return URI.create("http://127.0.0.1:" + sim.port() + pathAndQuery);
    }

    private HttpResponse<String> get(String pathAndQuery) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri(pathAndQuery)).timeout(Duration.ofSeconds(10)).GET().build();
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String pathAndQuery) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri(pathAndQuery)).timeout(Duration.ofSeconds(10))
                .POST(HttpRequest.BodyPublishers.noBody()).build();
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /** Value of a numeric property of a flat JSON object. */
    private static long number(String json, String key) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(key) + "\":(-?[0-9]+)").matcher(json);
        assertTrue(matcher.find(), "property " + key + " missing in " + json);
        return Long.parseLong(matcher.group(1));
    }

    private long stat(String key) {
        try {
            return number(get("/courier/stats").body(), key);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("stats request failed: " + e, e);
        }
    }

    /** Polls a condition every 10 ms for at most {@code timeoutMs}; polling is the only way to observe a server thread. */
    private static boolean waitFor(BooleanSupplier condition, long timeoutMs) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return true;
            }
            Thread.sleep(10);
        }
        return condition.getAsBoolean();
    }

    private static void assertJsonError(HttpResponse<String> response, int status, String code) {
        assertEquals(status, response.statusCode(), response.body());
        assertTrue(response.body().contains("\"status\":" + status), response.body());
        assertTrue(response.body().contains("\"error\":\"" + code + "\""), response.body());
        assertTrue(response.body().contains("\"message\":\""), response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/json"));
    }

    // ---------------------------------------------------------------- tests

    @Test
    void etaHappyPath() throws Exception {
        HttpResponse<String> response = get("/courier/CR-01/eta?parcel=PP-000050");
        assertEquals(200, response.statusCode());
        assertEquals("{\"courierId\":\"CR-01\",\"parcelId\":\"PP-000050\",\"etaMinutes\":35}", response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/json"));
    }

    @Test
    void etaFormulaForThreeParcels() throws Exception {
        // etaMinutes = 15 + (index * 7) % 165
        assertEquals(15 + (1 * 7) % 165, number(get("/courier/CR-02/eta?parcel=PP-000001").body(), "etaMinutes"));
        assertEquals(15 + (100 * 7) % 165, number(get("/courier/CR-02/eta?parcel=PP-000100").body(), "etaMinutes"));
        assertEquals(15 + (999 * 7) % 165, number(get("/courier/CR-02/eta?parcel=PP-000999").body(), "etaMinutes"));
        // spelled out, so a wrong formula in both places cannot hide: 22, 55, 78
        assertEquals(22, number(get("/courier/CR-02/eta?parcel=PP-000001").body(), "etaMinutes"));
        assertEquals(55, number(get("/courier/CR-02/eta?parcel=PP-000100").body(), "etaMinutes"));
        assertEquals(78, number(get("/courier/CR-02/eta?parcel=PP-000999").body(), "etaMinutes"));
    }

    @Test
    void delayQueryOverridesDefaultDelayAndTakesAtLeastThatLong() throws Exception {
        // delayMs on the query is a delay that IS the thing under test: measured with a bounded tolerance.
        long start = System.nanoTime();
        HttpResponse<String> slow = get("/courier/CR-01/eta?parcel=PP-000001&delayMs=250");
        long slowMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertEquals(200, slow.statusCode());
        assertTrue(slowMs >= 240, "took only " + slowMs + " ms");

        // a simulator whose default is 5 s still answers at once when the query says delayMs=0
        CourierSimMain.Handle slowDefault = CourierSimMain.start(0, 5000);
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + slowDefault.port()
                            + "/courier/CR-01/eta?parcel=PP-000001&delayMs=0"))
                    .timeout(Duration.ofSeconds(4)).GET().build();
            long begin = System.nanoTime();
            HttpResponse<String> fast = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            long fastMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - begin);
            assertEquals(200, fast.statusCode());
            assertTrue(fastMs < 2000, "delayMs=0 should override the 5 s default, took " + fastMs + " ms");
        } finally {
            slowDefault.stop();
        }
    }

    @Test
    void configChangesTheDefaultDelay() throws Exception {
        HttpResponse<String> config = post("/courier/config?delayMs=200");
        assertEquals(200, config.statusCode());
        assertEquals("{\"defaultDelayMs\":200}", config.body());
        assertEquals(200, stat("defaultDelayMs"));

        long start = System.nanoTime();
        HttpResponse<String> response = get("/courier/CR-01/eta?parcel=PP-000001");
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertEquals(200, response.statusCode());
        assertTrue(elapsedMs >= 190, "default delay not applied, took " + elapsedMs + " ms");

        assertEquals("{\"defaultDelayMs\":0}", post("/courier/config?delayMs=0").body());
    }

    @Test
    void invalidCourierIdIsRejected() throws Exception {
        assertJsonError(get("/courier/CR-1/eta?parcel=PP-000001"), 400, "invalid_request");
        assertJsonError(get("/courier/XX-01/eta?parcel=PP-000001"), 400, "invalid_request");
        assertJsonError(get("/courier/CR-001/eta?parcel=PP-000001"), 400, "invalid_request");
        assertEquals(0, stat("requests"), "rejected requests are not counted");
    }

    @Test
    void invalidParcelIdIsRejected() throws Exception {
        assertJsonError(get("/courier/CR-01/eta"), 400, "invalid_request");
        assertJsonError(get("/courier/CR-01/eta?parcel=PP-12"), 400, "invalid_request");
        assertJsonError(get("/courier/CR-01/eta?parcel=pp-000001"), 400, "invalid_request");
        assertJsonError(get("/courier/CR-01/eta?parcel=PP-0000012"), 400, "invalid_request");
        assertEquals(0, stat("requests"));
    }

    @Test
    void invalidDelayIsRejected() throws Exception {
        assertJsonError(get("/courier/CR-01/eta?parcel=PP-000001&delayMs=abc"), 400, "invalid_request");
        assertJsonError(get("/courier/CR-01/eta?parcel=PP-000001&delayMs=-1"), 400, "invalid_request");
        assertJsonError(get("/courier/CR-01/eta?parcel=PP-000001&delayMs=10001"), 400, "invalid_request");
        assertJsonError(get("/courier/CR-01/eta?parcel=PP-000001&delayMs="), 400, "invalid_request");
        assertJsonError(post("/courier/config?delayMs=10001"), 400, "invalid_request");
        assertJsonError(post("/courier/config?delayMs=x"), 400, "invalid_request");
        assertJsonError(post("/courier/config"), 400, "invalid_request");
        assertEquals(0, stat("defaultDelayMs"), "a rejected config must not change the delay");
    }

    @Test
    void wrongMethodsAreRejectedWith405() throws Exception {
        assertJsonError(post("/courier/CR-01/eta?parcel=PP-000001"), 405, "method_not_allowed");
        assertJsonError(get("/courier/config?delayMs=5"), 405, "method_not_allowed");
        assertJsonError(get("/courier/stats/reset"), 405, "method_not_allowed");
        assertJsonError(post("/courier/health"), 405, "method_not_allowed");
        assertJsonError(post("/courier/stats"), 405, "method_not_allowed");
    }

    @Test
    void statsCountersAfterRequests() throws Exception {
        for (int i = 0; i < 3; i++) {
            assertEquals(200, get("/courier/CR-01/eta?parcel=PP-000050").statusCode());
        }
        // completed is counted just after the last byte is written: poll instead of racing the server thread
        assertTrue(waitFor(() -> stat("completed") == 3 && stat("inFlight") == 0, 2000));
        String json = get("/courier/stats").body();
        assertEquals(3, number(json, "requests"));
        assertEquals(3, number(json, "completed"));
        assertEquals(0, number(json, "aborted"));
        assertEquals(0, number(json, "inFlight"));
        assertTrue(number(json, "maxInFlight") >= 1);
        assertEquals(0, number(json, "defaultDelayMs"));
        assertEquals(-1, number(json, "lastDeadlineHeaderMs"));
        // ?format is accepted and ignored
        assertEquals(200, get("/courier/stats?format=flat").statusCode());
    }

    @Test
    void resetClearsCountersButKeepsTheDefaultDelay() throws Exception {
        assertEquals("{\"defaultDelayMs\":30}", post("/courier/config?delayMs=30").body());
        assertEquals(200, get("/courier/CR-01/eta?parcel=PP-000001").statusCode());
        // completed() runs just before inFlight is decremented: wait for both so reset sees inFlight == 0
        assertTrue(waitFor(() -> stat("completed") == 1 && stat("inFlight") == 0, 2000));

        HttpResponse<String> reset = post("/courier/stats/reset");
        assertEquals(200, reset.statusCode());
        assertEquals("{\"status\":\"reset\"}", reset.body());

        String json = get("/courier/stats").body();
        assertEquals(0, number(json, "requests"));
        assertEquals(0, number(json, "completed"));
        assertEquals(0, number(json, "aborted"));
        assertEquals(0, number(json, "maxInFlight"));
        assertEquals(-1, number(json, "lastDeadlineHeaderMs"));
        assertEquals(30, number(json, "defaultDelayMs"));
    }

    @Test
    void healthIsUp() throws Exception {
        HttpResponse<String> response = get("/courier/health");
        assertEquals(200, response.statusCode());
        assertEquals("{\"status\":\"UP\"}", response.body());
    }

    @Test
    void deadlineHeaderIsRecordedButNotObeyed() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri("/courier/CR-01/eta?parcel=PP-000001&delayMs=200"))
                .header("X-Deadline-Ms", "50").timeout(Duration.ofSeconds(10)).GET().build();
        long start = System.nanoTime();
        HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertEquals(200, response.statusCode(), "a deadline header must never shorten the answer");
        assertTrue(elapsedMs >= 190, "the simulator obeyed the header, took " + elapsedMs + " ms");
        assertEquals(50, stat("lastDeadlineHeaderMs"));

        HttpRequest garbage = HttpRequest.newBuilder(uri("/courier/CR-01/eta?parcel=PP-000001"))
                .header("X-Deadline-Ms", "soon").timeout(Duration.ofSeconds(10)).GET().build();
        assertEquals(200, CLIENT.send(garbage, HttpResponse.BodyHandlers.ofString()).statusCode());
        assertEquals(-1, stat("lastDeadlineHeaderMs"));

        assertEquals(200, get("/courier/CR-01/eta?parcel=PP-000001").statusCode());
        assertEquals(-1, stat("lastDeadlineHeaderMs"));
    }

    @Test
    void unknownPathsAreJson404() throws Exception {
        assertJsonError(get("/courier/CR-01/other?parcel=PP-000001"), 404, "not_found");
        assertJsonError(get("/courier/CR-01"), 404, "not_found");
        assertJsonError(get("/courier/healthx"), 404, "not_found");
    }

    @Test
    void abortedIsCountedWhenTheClientClosesItsSocketDuringTheDelay() throws Exception {
        byte[] request = ("GET /courier/CR-01/eta?parcel=PP-000001&delayMs=300 HTTP/1.1\r\n"
                + "Host: 127.0.0.1\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII);
        try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), sim.port())) {
            // SO_LINGER 0: close() sends a reset at once, so the server's later write fails deterministically
            socket.setSoLinger(true, 0);
            OutputStream out = socket.getOutputStream();
            out.write(request);
            out.flush();
            assertTrue(waitFor(() -> stat("inFlight") == 1, 2000), "request never reached the handler");
        } // socket closed here, while the server is still sleeping

        // the server notices only when it writes, after the remaining delay: poll for up to 2 s
        assertTrue(waitFor(() -> stat("aborted") >= 1, 2000), "abort was not counted");
        assertEquals(0, stat("completed"), "an aborted request must not count as completed");
        assertTrue(waitFor(() -> stat("inFlight") == 0, 2000));
    }

    @Test
    void maxInFlightReachesAtLeastFiveWithTenConcurrentRequests() throws Exception {
        List<CompletableFuture<HttpResponse<String>>> futures = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            HttpRequest request = HttpRequest.newBuilder(uri("/courier/CR-01/eta?parcel=PP-000050&delayMs=300"))
                    .timeout(Duration.ofSeconds(10)).GET().build();
            futures.add(CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofString()));
        }
        CompletableFuture.allOf(futures.toArray(new CompletableFuture<?>[0])).get(15, TimeUnit.SECONDS);
        for (CompletableFuture<HttpResponse<String>> future : futures) {
            assertEquals(200, future.get().statusCode());
        }
        assertTrue(waitFor(() -> stat("completed") == 10, 2000));
        long max = stat("maxInFlight");
        assertTrue(max >= 5, "maxInFlight was only " + max);
        assertEquals(10, stat("requests"));
    }
}
`````

## `backend/grpc-contract/src/test/java/com/senior/parcelpath/grpc/v1/ProtoCompatibilityTest.java`

`````java
package com.senior.parcelpath.grpc.v1;

import com.google.protobuf.CodedOutputStream;
import com.google.protobuf.Descriptors;
import com.google.protobuf.UnknownFieldSet;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves the additive evolution rules of the proto file (ADR-012) with the generated classes: an old (v1.0) payload is
 * read by the new code with defaults, unknown fields and unknown enum numbers survive, and the field numbers match the
 * table in the proto comments. Nothing here needs a network or a server.
 */
class ProtoCompatibilityTest {

    private static TrackingReply v11Reply() {
        return TrackingReply.newBuilder()
                .setParcelId("PP-000050")
                .setStatus(ParcelStatus.PARCEL_STATUS_IN_TRANSIT)
                .setOrigin("Southgate")
                .setDestination("Lakeside")
                .setWeightGrams(2050)
                .setEventCount(45)
                .setLastEvent(TrackingEvent.newBuilder()
                        .setSeq(45)
                        .setStatus(ParcelStatus.PARCEL_STATUS_IN_TRANSIT)
                        .setLocation("Aster Hub")
                        .setNote("Scanned at hub")
                        .setOccurredAt("2026-01-03T23:00:00Z"))
                .setCourierId("CR-01")
                .setEstimatedDelivery("2026-01-06T01:00:00Z")
                .build();
    }

    /** What a v1.0 server wrote: fields 1..7 only (courier_id and estimated_delivery cleared). */
    private static byte[] v10Bytes() {
        return v11Reply().toBuilder().clearCourierId().clearEstimatedDelivery().build().toByteArray();
    }

    private static void assertField(Descriptors.Descriptor message, String name, int number) {
        Descriptors.FieldDescriptor field = message.findFieldByName(name);
        assertNotNull(field, message.getName() + "." + name + " must exist");
        assertEquals(number, field.getNumber(), message.getName() + "." + name);
    }

    @Test
    void aV10PayloadParsesWithDefaultsForTheV11Fields() throws Exception {
        byte[] v10 = v10Bytes();
        TrackingReply parsed = TrackingReply.parseFrom(v10);
        assertEquals("PP-000050", parsed.getParcelId());
        assertEquals(ParcelStatus.PARCEL_STATUS_IN_TRANSIT, parsed.getStatus());
        assertEquals("Southgate", parsed.getOrigin());
        assertEquals("Lakeside", parsed.getDestination());
        assertEquals(2050, parsed.getWeightGrams());
        assertEquals(45, parsed.getEventCount());
        assertTrue(parsed.hasLastEvent());
        assertEquals(45, parsed.getLastEvent().getSeq());
        assertEquals("", parsed.getCourierId());
        assertEquals("", parsed.getEstimatedDelivery());
        assertTrue(parsed.getUnknownFields().asMap().isEmpty());
    }

    @Test
    void aV10ReaderSeesTheV11FieldsAsUnknownFieldsEightAndNine() throws Exception {
        // UnknownFieldSet.parseFrom reads the bytes without any schema, which is what a v1.0 client effectively does.
        UnknownFieldSet schemaless = UnknownFieldSet.parseFrom(v11Reply().toByteArray());
        assertTrue(schemaless.hasField(8));
        assertTrue(schemaless.hasField(9));
        assertEquals("CR-01", schemaless.getField(8).getLengthDelimitedList().get(0).toStringUtf8());
        assertEquals("2026-01-06T01:00:00Z", schemaless.getField(9).getLengthDelimitedList().get(0).toStringUtf8());
        // fields 1..7 keep their numbers and wire types, so an old reader still finds them
        for (int number = 1; number <= 7; number++) {
            assertTrue(schemaless.hasField(number), "field " + number);
        }
    }

    @Test
    void anUnknownFieldNumberIsKeptAndSurvivesAReserialization() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(v10Bytes());
        CodedOutputStream extra = CodedOutputStream.newInstance(out);
        extra.writeInt32(99, 7);
        extra.writeString(98, "from-the-future");
        extra.flush();

        TrackingReply parsed = TrackingReply.parseFrom(out.toByteArray());
        assertEquals("PP-000050", parsed.getParcelId());
        assertEquals(45, parsed.getEventCount());
        assertTrue(parsed.getUnknownFields().hasField(99));
        assertTrue(parsed.getUnknownFields().hasField(98));
        assertEquals(List.of(7L), parsed.getUnknownFields().getField(99).getVarintList());

        TrackingReply again = TrackingReply.parseFrom(parsed.toByteArray());
        assertTrue(again.getUnknownFields().hasField(99));
        assertTrue(again.getUnknownFields().hasField(98));
        assertEquals(parsed, again);
    }

    @Test
    void anUnknownEnumNumberParsesAsUnrecognizedWithoutAnException() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        CodedOutputStream writer = CodedOutputStream.newInstance(out);
        writer.writeString(1, "PP-000001");
        writer.writeEnum(2, 42);
        writer.flush();

        TrackingReply parsed = TrackingReply.parseFrom(out.toByteArray());
        assertEquals("PP-000001", parsed.getParcelId());
        assertEquals(ParcelStatus.UNRECOGNIZED, parsed.getStatus());
        assertEquals(42, parsed.getStatusValue());

        TrackingReply again = TrackingReply.parseFrom(parsed.toByteArray());
        assertEquals(42, again.getStatusValue());
    }

    @Test
    void enumNumbersAreStableAndZeroIsUnspecified() {
        assertEquals(0, ParcelStatus.PARCEL_STATUS_UNSPECIFIED.getNumber());
        assertEquals(1, ParcelStatus.PARCEL_STATUS_CREATED.getNumber());
        assertEquals(2, ParcelStatus.PARCEL_STATUS_IN_TRANSIT.getNumber());
        assertEquals(3, ParcelStatus.PARCEL_STATUS_DELIVERED.getNumber());
        assertEquals(ParcelStatus.PARCEL_STATUS_UNSPECIFIED, TrackingReply.getDefaultInstance().getStatus());
    }

    @Test
    void trackingReplyFieldNumbersMatchTheDocumentedTable() {
        Descriptors.Descriptor d = TrackingReply.getDescriptor();
        assertField(d, "parcel_id", 1);
        assertField(d, "status", 2);
        assertField(d, "origin", 3);
        assertField(d, "destination", 4);
        assertField(d, "weight_grams", 5);
        assertField(d, "event_count", 6);
        assertField(d, "last_event", 7);
        assertField(d, "courier_id", 8);
        assertField(d, "estimated_delivery", 9);
        assertEquals(9, d.getFields().size(), "no field may be added without updating this test and the proto comments");
    }

    @Test
    void theOtherMessagesKeepTheirFieldNumbers() {
        Descriptors.Descriptor history = HistoryRequest.getDescriptor();
        assertField(history, "parcel_id", 1);
        assertField(history, "limit", 2);
        assertField(history, "cursor", 3);
        assertEquals(3, history.getFields().size());

        Descriptors.Descriptor event = TrackingEvent.getDescriptor();
        assertField(event, "seq", 1);
        assertField(event, "status", 2);
        assertField(event, "location", 3);
        assertField(event, "note", 4);
        assertField(event, "occurred_at", 5);

        assertField(TrackingRequest.getDescriptor(), "parcel_id", 1);

        Descriptors.Descriptor historyReply = HistoryReply.getDescriptor();
        assertField(historyReply, "parcel_id", 1);
        assertField(historyReply, "items", 2);
        assertField(historyReply, "next_cursor", 3);
        assertField(historyReply, "limit", 4);

        assertField(EtaRequest.getDescriptor(), "parcel_id", 1);
        Descriptors.Descriptor eta = EtaReply.getDescriptor();
        assertField(eta, "parcel_id", 1);
        assertField(eta, "courier_id", 2);
        assertField(eta, "eta_minutes", 3);
        assertField(eta, "source", 4);
    }

    @Test
    void theServiceHasExactlyTheThreeDocumentedMethods() {
        Descriptors.ServiceDescriptor service = ParcelTrackingProto.getDescriptor().findServiceByName("ParcelTracking");
        assertNotNull(service);
        assertEquals(3, service.getMethods().size());
        Set<String> names = new HashSet<>();
        for (Descriptors.MethodDescriptor method : service.getMethods()) {
            names.add(method.getName());
        }
        assertEquals(Set.of("GetTracking", "ListHistory", "GetEta"), names);
        assertEquals("parcelpath.v1.ParcelTracking", ParcelTrackingGrpc.SERVICE_NAME);

        Descriptors.MethodDescriptor getTracking = service.findMethodByName("GetTracking");
        assertEquals("TrackingRequest", getTracking.getInputType().getName());
        assertEquals("TrackingReply", getTracking.getOutputType().getName());
        Descriptors.MethodDescriptor listHistory = service.findMethodByName("ListHistory");
        assertEquals("HistoryRequest", listHistory.getInputType().getName());
        assertEquals("HistoryReply", listHistory.getOutputType().getName());
        Descriptors.MethodDescriptor getEta = service.findMethodByName("GetEta");
        assertEquals("EtaRequest", getEta.getInputType().getName());
        assertEquals("EtaReply", getEta.getOutputType().getName());
    }
}
`````

## `backend/lab-tools/src/test/java/com/senior/parcelpath/lab/ArgsTest.java`

`````java
package com.senior.parcelpath.lab;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the strict argument parser. GENERATED / NOT EXECUTED. */
class ArgsTest {

    private static final Set<String> VALUES = Set.of("base", "requests", "mode", "parcel", "big");
    private static final Set<String> FLAGS = Set.of("mutate");

    private static Args parse(String... argv) {
        return Args.parse(argv, VALUES, FLAGS);
    }

    @Test
    void defaultsApplyWhenAbsent() {
        Args args = parse();
        assertEquals(200, args.integer("requests", 200, 1, 1000));
        assertEquals("x", args.string("base", "x"));
        assertNull(args.string("base", null));
        assertEquals("PP-000001", args.parcel("parcel", "PP-000001"));
        assertEquals("h1-new", args.choice("mode", "h1-new", "h1-new", "h2c"));
        assertEquals(5L, args.longValue("big", 5L, 1L, 10L));
        assertFalse(args.flag("mutate"));
        assertFalse(args.has("base"));
    }

    @Test
    void valuesAndFlagsAreParsed() {
        Args args = parse("--base", "http://127.0.0.1:20401", "--requests", "50", "--mutate", "--mode", "h2c",
                "--parcel", "PP-000050", "--big", "9000000000");
        assertTrue(args.has("base"));
        assertEquals("http://127.0.0.1:20401", args.required("base"));
        assertEquals(50, args.integer("requests", 200, 1, 1000));
        assertTrue(args.flag("mutate"));
        assertEquals("h2c", args.choice("mode", null, "h1-new", "h2c"));
        assertEquals("PP-000050", args.parcel("parcel", null));
        assertEquals(9_000_000_000L, args.longValue("big", 0, 0, 10_000_000_000L));
    }

    @Test
    void outOfRangeAndNonNumericValuesAreUsageErrors() {
        assertThrows(Args.UsageException.class, () -> parse("--requests", "0").integer("requests", 200, 1, 1000));
        assertThrows(Args.UsageException.class, () -> parse("--requests", "1001").integer("requests", 200, 1, 1000));
        assertThrows(Args.UsageException.class, () -> parse("--requests", "ten").integer("requests", 200, 1, 1000));
        assertThrows(Args.UsageException.class, () -> parse("--big", "11").longValue("big", 5, 1, 10));
        assertEquals(1000, parse("--requests", "1000").integer("requests", 200, 1, 1000));
        assertEquals(1, parse("--requests", "1").integer("requests", 200, 1, 1000));
    }

    @Test
    void unknownOptionIsAUsageErrorAndDoesNotEchoTheValue() {
        Args.UsageException unknown = assertThrows(Args.UsageException.class, () -> parse("--nope", "1"));
        assertTrue(unknown.getMessage().contains("--nope"));
        Args.UsageException equalsForm = assertThrows(Args.UsageException.class, () -> parse("--base=SECRETVALUE"));
        assertFalse(equalsForm.getMessage().contains("SECRETVALUE"), equalsForm.getMessage());
        assertThrows(Args.UsageException.class, () -> parse("stray"));
        assertThrows(Args.UsageException.class, () -> parse("--"));
    }

    @Test
    void missingValueIsAUsageError() {
        assertThrows(Args.UsageException.class, () -> parse("--base"));
        assertThrows(Args.UsageException.class, () -> parse("--base", "--mutate"));
    }

    @Test
    void duplicateOptionsAreUsageErrors() {
        assertThrows(Args.UsageException.class, () -> parse("--base", "a", "--base", "b"));
        assertThrows(Args.UsageException.class, () -> parse("--mutate", "--mutate"));
    }

    @Test
    void requiredAndChoiceAndParcelAreChecked() {
        assertThrows(Args.UsageException.class, () -> parse().required("base"));
        assertThrows(Args.UsageException.class, () -> parse("--mode", "bogus").choice("mode", null, "h1-new", "h2c"));
        assertThrows(Args.UsageException.class, () -> parse().requiredChoice("mode", "h1-new", "h2c"));
        assertEquals("h2c", parse("--mode", "h2c").requiredChoice("mode", "h1-new", "h2c"));
        assertThrows(Args.UsageException.class, () -> parse("--parcel", "PP-1").parcel("parcel", null));
        assertThrows(Args.UsageException.class, () -> parse("--parcel", "pp-000001").parcel("parcel", null));
    }
}
`````

## `backend/lab-tools/src/test/java/com/senior/parcelpath/lab/CliDispatchTest.java`

`````java
package com.senior.parcelpath.lab;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of command dispatch, exit statuses and the loopback-only safety rule. No test opens a network connection:
 * every refused or invalid command line is rejected while the options are parsed. GENERATED / NOT EXECUTED.
 */
class CliDispatchTest {

    @Test
    void noArgumentsIsAUsageErrorWithUsageOnStderr() {
        LabTestSupport.Result result = LabTestSupport.run();
        assertEquals(2, result.status());
        assertTrue(result.stderr().contains("usage:"), result.stderr());
        assertEquals("", result.stdout(), "stdout must stay clean on a usage error");
    }

    @Test
    void unknownCommandIsAUsageErrorWithUsageOnStderr() {
        LabTestSupport.Result result = LabTestSupport.run("frobnicate");
        assertEquals(2, result.status());
        assertTrue(result.stderr().contains("unknown command"), result.stderr());
        assertTrue(result.stderr().contains("usage:"), result.stderr());
        assertEquals("", result.stdout());
    }

    @Test
    void helpPrintsUsageAndReturnsZero() {
        LabTestSupport.Result result = LabTestSupport.run("--help");
        assertEquals(0, result.status());
        assertTrue(result.stdout().contains("usage:"), result.stdout());
        assertTrue(result.stdout().contains("grpc-call"));
        assertFalse(result.stdout().contains("result=done"));
    }

    @Test
    void unknownOptionAndOutOfRangeValueExitWithTwo() {
        assertEquals(2, LabTestSupport.run("serbench", "--bogus", "1").status());
        assertEquals(2, LabTestSupport.run("serbench", "--events", "0").status());
        assertEquals(2, LabTestSupport.run("slowload", "--requests", "5").status(), "--base is required");
    }

    @Test
    void nonLoopbackBaseIsRefused() {
        for (String command : new String[] {"slowload", "abort", "connbench", "contract"}) {
            String[] args = switch (command) {
                case "slowload" -> new String[] {"slowload", "--base", "http://example.com:80", "--requests", "1",
                        "--concurrency", "1"};
                case "abort" -> new String[] {"abort", "--base", "http://example.com:80", "--requests", "1",
                        "--abort-after-ms", "1"};
                case "connbench" -> new String[] {"connbench", "--mode", "h1-new", "--base", "http://10.0.0.5:20401"};
                default -> new String[] {"contract", "--base", "http://192.168.1.10:20401", "--contracts", "."};
            };
            LabTestSupport.Result result = LabTestSupport.run(args);
            assertEquals(2, result.status(), command + ": " + result.stderr());
            assertTrue(result.stderr().contains("127.0.0.1 or localhost"), result.stderr());
            assertEquals("", result.stdout());
        }
    }

    @Test
    void nonLoopbackRestAndTargetsAreRefused() {
        LabTestSupport.Result parity = LabTestSupport.run("parity", "--rest", "http://example.com:20401",
                "--grpc", "127.0.0.1:20402");
        assertEquals(2, parity.status(), parity.stderr());
        assertTrue(parity.stderr().contains("--rest"), parity.stderr());

        LabTestSupport.Result parityGrpc = LabTestSupport.run("parity", "--rest", "http://127.0.0.1:20401",
                "--grpc", "example.com:20402");
        assertEquals(2, parityGrpc.status(), parityGrpc.stderr());

        assertEquals(2, LabTestSupport.run("grpcbench", "--target", "10.1.2.3:20402", "--mode", "reuse").status());
        assertEquals(2, LabTestSupport.run("grpc-call", "--target", "example.org:20402", "--method", "GetTracking",
                "--parcel", "PP-000001").status());
    }

    @Test
    void loopbackParsingAcceptsOnlyTheTwoHostsAndRejectsTricks() {
        assertEquals("http://127.0.0.1:20401", Loopback.base("--base", "http://127.0.0.1:20401").url());
        assertEquals("https://localhost:20403", Loopback.base("--base", "https://localhost:20403/").url());
        assertEquals("http://localhost:80", Loopback.base("--base", "http://LOCALHOST").url());
        assertEquals("127.0.0.1:20402", Loopback.target("--target", "127.0.0.1:20402").text());
        assertEquals("localhost:1", Loopback.target("--target", "localhost:1").text());

        // the host is the parsed URI host, never a substring
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://127.0.0.1@example.com"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://127.0.0.1.example.com:80"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://localhost.example.com"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "ftp://127.0.0.1"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://127.0.0.1:20401/api"));
        assertThrows(Args.UsageException.class, () -> Loopback.base("--base", "http://[::1]:20401"));
        assertThrows(Args.UsageException.class, () -> Loopback.target("--target", "0.0.0.0:20402"));
        assertThrows(Args.UsageException.class, () -> Loopback.target("--target", "127.0.0.1"));
        assertThrows(Args.UsageException.class, () -> Loopback.target("--target", "127.0.0.1:0"));
        assertThrows(Args.UsageException.class, () -> Loopback.target("--target", "127.0.0.1:70000"));
    }
}
`````

## `backend/lab-tools/src/test/java/com/senior/parcelpath/lab/ConnBenchHttpTest.java`

`````java
package com.senior.parcelpath.lab;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@code connbench} against a tiny in-test JDK HttpServer on an ephemeral loopback port (no external network).
 * The server records the client TCP port of every request, which is how the tests see connection reuse.
 * GENERATED / NOT EXECUTED.
 */
class ConnBenchHttpTest {

    private static final byte[] BODY = "{\"parcelId\":\"PP-000001\",\"status\":\"CREATED\"}"
            .getBytes(StandardCharsets.UTF_8);

    private HttpServer server;
    private ExecutorService executor;
    private final Set<Integer> remotePorts = ConcurrentHashMap.newKeySet();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/api/v1/parcels/PP-000001/tracking", exchange -> {
            remotePorts.add(exchange.getRemoteAddress().getPort());
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            // fixed Content-Length so the connection can be kept alive
            exchange.sendResponseHeaders(200, BODY.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(BODY);
            }
        });
        executor = Executors.newVirtualThreadPerTaskExecutor();
        server.setExecutor(executor);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
        executor.shutdownNow();
    }

    private String base() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @Test
    void h1NewOpensAFreshConnectionForEveryRequest() {
        LabTestSupport.Result result = LabTestSupport.run("connbench", "--mode", "h1-new", "--base", base(),
                "--requests", "20");
        assertEquals(0, result.status(), result.stderr());
        assertEquals("h1-new", result.get("mode"));
        assertEquals("20", result.get("requests"));
        assertEquals("20", result.get("ok"), result.stdout());
        assertEquals("0", result.get("errors"));
        assertEquals("HTTP/1.1", result.get("http_version_seen"));
        assertEquals("done", result.get("result"));
        // 10 warm-up requests plus the 20 measured ones each used their own connection: at least 20 distinct ports
        assertTrue(remotePorts.size() >= 20, "distinct client ports: " + remotePorts.size());
    }

    @Test
    void h1KeepAliveReusesOneConnection() {
        LabTestSupport.Result result = LabTestSupport.run("connbench", "--mode", "h1-keepalive", "--base", base(),
                "--requests", "20");
        assertEquals(0, result.status(), result.stderr());
        assertEquals("20", result.get("ok"), result.stdout());
        assertEquals("0", result.get("errors"));
        assertEquals("HTTP/1.1", result.get("http_version_seen"));
        assertTrue(remotePorts.size() <= 2, "distinct client ports: " + remotePorts.size());
        assertTrue(Double.parseDouble(result.get("p50_ms")) >= 0.0);
        assertTrue(Double.parseDouble(result.get("throughput_per_s")) > 0.0);
    }

    @Test
    void tlsModesNeedAnHttpsBaseAndACertificate() {
        // plain http base with a TLS mode, and https without --cacert: both are usage errors, nothing is sent
        LabTestSupport.Result wrongScheme = LabTestSupport.run("connbench", "--mode", "tls-h1", "--base", base(),
                "--cacert", "does-not-matter.pem");
        assertEquals(2, wrongScheme.status(), wrongScheme.stderr());

        LabTestSupport.Result noCert = LabTestSupport.run("connbench", "--mode", "tls-h2", "--base",
                "https://localhost:" + server.getAddress().getPort());
        assertEquals(2, noCert.status(), noCert.stderr());
        assertTrue(noCert.stderr().contains("--cacert"), noCert.stderr());

        LabTestSupport.Result plainWithHttps = LabTestSupport.run("connbench", "--mode", "h1-new", "--base",
                "https://localhost:" + server.getAddress().getPort());
        assertEquals(2, plainWithHttps.status(), plainWithHttps.stderr());
        assertEquals(0, remotePorts.size(), "usage errors must not send any request");
    }
}
`````

## `backend/lab-tools/src/test/java/com/senior/parcelpath/lab/ContractMutationTest.java`

`````java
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
`````

## `backend/lab-tools/src/test/java/com/senior/parcelpath/lab/LabTestSupport.java`

`````java
package com.senior.parcelpath.lab;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Test helper: runs {@link Cli#run} with captured streams and parses the {@code key=value} output. Not a test class.
 * GENERATED / NOT EXECUTED.
 */
final class LabTestSupport {

    private LabTestSupport() {
    }

    /** Exit status, raw stdout, raw stderr and the parsed key=value lines of one run (last value wins per key). */
    record Result(int status, String stdout, String stderr, Map<String, String> values) {
        String get(String key) {
            return values.get(key);
        }
    }

    static Result run(String... args) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int status;
        try (PrintStream outStream = new PrintStream(out, true, StandardCharsets.UTF_8);
             PrintStream errStream = new PrintStream(err, true, StandardCharsets.UTF_8)) {
            status = Cli.run(args, outStream, errStream);
        }
        String stdout = out.toString(StandardCharsets.UTF_8);
        String stderr = err.toString(StandardCharsets.UTF_8);
        Map<String, String> values = new LinkedHashMap<>();
        for (String line : stdout.split("\\R")) {
            int eq = line.indexOf('=');
            if (eq > 0) {
                values.put(line.substring(0, eq), line.substring(eq + 1));
            }
        }
        return new Result(status, stdout, stderr, values);
    }
}
`````

## `backend/lab-tools/src/test/java/com/senior/parcelpath/lab/PercentilesTest.java`

`````java
package com.senior.parcelpath.lab;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests of the nearest-rank percentile helper. GENERATED / NOT EXECUTED. */
class PercentilesTest {

    private static long[] oneToHundredMillis() {
        long[] nanos = new long[100];
        for (int i = 0; i < nanos.length; i++) {
            nanos[i] = (i + 1) * 1_000_000L;
        }
        return nanos;
    }

    @Test
    void nearestRankOnOneHundredSamples() {
        long[] nanos = oneToHundredMillis();
        assertEquals("50.000", Percentiles.p50(nanos));
        assertEquals("95.000", Percentiles.p95(nanos));
        assertEquals("99.000", Percentiles.p99(nanos));
    }

    @Test
    void nearestRankOnTenSamples() {
        long[] nanos = new long[10];
        for (int i = 0; i < nanos.length; i++) {
            nanos[i] = (i + 1) * 1_000_000L;
        }
        assertEquals("5.000", Percentiles.p50(nanos));   // ceil(0.50 * 10) = rank 5
        assertEquals("10.000", Percentiles.p95(nanos));  // ceil(9.5) = rank 10
        assertEquals("10.000", Percentiles.p99(nanos));
    }

    @Test
    void emptyInputGivesZero() {
        assertEquals("0.000", Percentiles.p50(new long[0]));
        assertEquals("0.000", Percentiles.p95(new long[0]));
        assertEquals("0.000", Percentiles.p99(new long[0]));
        assertEquals(0.0, Percentiles.maxMs(new long[0]));
    }

    @Test
    void singleSampleIsEveryPercentile() {
        long[] nanos = {2_500_000L};
        assertEquals("2.500", Percentiles.p50(nanos));
        assertEquals("2.500", Percentiles.p95(nanos));
        assertEquals("2.500", Percentiles.p99(nanos));
    }

    @Test
    void unsortedInputIsHandledAndNotModified() {
        long[] nanos = {9_000_000L, 1_000_000L, 5_000_000L, 3_000_000L, 7_000_000L};
        long[] copy = nanos.clone();
        assertEquals("5.000", Percentiles.p50(nanos)); // sorted 1,3,5,7,9: rank ceil(2.5) = 3 -> 5 ms
        assertEquals(9.0, Percentiles.maxMs(nanos));
        assertArrayEquals(copy, nanos);
    }

    @Test
    void formatUsesThreeDecimalsAndADot() {
        assertEquals("1.500", Percentiles.format(1.5));
        assertEquals("0.001", Percentiles.format(0.001));
        assertEquals("1234.568", Percentiles.format(1234.5678));
        assertEquals("10.0", Percentiles.throughputPerSecond(10, 1_000_000_000L));
        assertEquals("0.0", Percentiles.throughputPerSecond(10, 0));
    }
}
`````

## `backend/lab-tools/src/test/java/com/senior/parcelpath/lab/SerBenchTest.java`

`````java
package com.senior.parcelpath.lab;

import com.senior.parcelpath.core.api.HistoryPage;
import com.senior.parcelpath.grpc.v1.HistoryReply;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@code serbench} through {@link Cli#run}. Only deterministic facts are asserted (sizes, keys, exit status);
 * the timings are printed but never asserted. GENERATED / NOT EXECUTED.
 */
class SerBenchTest {

    private static final List<String> KEYS = List.of("events", "json_bytes", "protobuf_bytes", "json_gzip_bytes",
            "protobuf_gzip_bytes", "json_ns_per_op", "protobuf_ns_per_op", "iterations", "note");

    @Test
    void protobufIsSmallerThanJsonAndAllKeysArePrinted() {
        LabTestSupport.Result result = LabTestSupport.run("serbench", "--events", "20", "--iterations", "200");
        assertEquals(0, result.status(), result.stderr());
        for (String key : KEYS) {
            assertNotNull(result.get(key), "missing key " + key + " in " + result.stdout());
        }
        assertEquals("20", result.get("events"));
        assertEquals("200", result.get("iterations"));
        assertEquals("microbenchmark_not_JMH_indicative_only", result.get("note"));

        long json = Long.parseLong(result.get("json_bytes"));
        long proto = Long.parseLong(result.get("protobuf_bytes"));
        assertTrue(proto > 0 && proto < json, "protobuf " + proto + " should be smaller than json " + json);
        assertTrue(Long.parseLong(result.get("protobuf_gzip_bytes")) > 0);
        assertTrue(Long.parseLong(result.get("json_gzip_bytes")) > 0);
        assertTrue(Long.parseLong(result.get("json_ns_per_op")) >= 0);
        assertTrue(Long.parseLong(result.get("protobuf_ns_per_op")) >= 0);
    }

    @Test
    void resultDoneIsTheLastLineAndStdoutHasOnlyKeyValueLines() {
        LabTestSupport.Result result = LabTestSupport.run("serbench", "--events", "5", "--iterations", "50");
        assertEquals(0, result.status(), result.stderr());
        String[] lines = result.stdout().split("\\R");
        assertEquals("result=done", lines[lines.length - 1]);
        for (String line : lines) {
            assertTrue(line.matches("[A-Za-z0-9_]+=\\S*"), "not a key=value line: " + line);
        }
    }

    @Test
    void bothMessagesCarryTheSameContent() {
        HistoryPage page = SerBenchCommand.buildPage(20);
        HistoryReply reply = SerBenchCommand.buildReply(20);
        assertEquals(page.parcelId(), reply.getParcelId());
        assertEquals(page.items().size(), reply.getItemsCount());
        assertEquals(page.limit(), reply.getLimit());
        assertEquals(page.nextCursor(), reply.getNextCursor());
        assertEquals(page.items().get(0).location(), reply.getItems(0).getLocation());
        assertEquals(page.items().get(19).occurredAt(), reply.getItems(19).getOccurredAt());
        assertEquals("CREATED", GrpcSupport.statusName(reply.getItems(0).getStatus()));
        assertEquals("IN_TRANSIT", GrpcSupport.statusName(reply.getItems(1).getStatus()));
        assertEquals(page.items().get(1).status(), GrpcSupport.statusName(reply.getItems(1).getStatus()));
    }
}
`````

## `backend/lab-tools/src/test/java/com/senior/parcelpath/lab/SlowLoadTest.java`

`````java
package com.senior.parcelpath.lab;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@code slowload} against an in-test JDK HttpServer whose ETA endpoint answers after 100 ms (the delay is the
 * simulated slow courier). The tests assert counts and a generous wall-time bound, not precise latencies.
 * GENERATED / NOT EXECUTED.
 */
class SlowLoadTest {

    private static final byte[] ETA = "{\"parcelId\":\"PP-000050\",\"courierId\":\"CR-01\",\"etaMinutes\":35,\"source\":\"courier\"}"
            .getBytes(StandardCharsets.UTF_8);

    private HttpServer server;
    private ExecutorService executor;
    private final AtomicInteger served = new AtomicInteger();
    private final AtomicReference<String> lastDeadlineHeader = new AtomicReference<>();
    private volatile int answerStatus = 200;
    private volatile long delayMs = 100;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/api/v1/parcels/", exchange -> {
            try {
                served.incrementAndGet();
                lastDeadlineHeader.set(exchange.getRequestHeaders().getFirst("X-Deadline-Ms"));
                try {
                    Thread.sleep(delayMs); // the simulated slow courier: the delay is the thing under test
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                byte[] body = answerStatus == 200
                        ? ETA
                        : ("{\"status\":" + answerStatus + ",\"error\":\"x\",\"message\":\"y\"}")
                                .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(answerStatus, body.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(body);
                }
            } finally {
                exchange.close();
            }
        });
        executor = Executors.newVirtualThreadPerTaskExecutor();
        server.setExecutor(executor);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
        executor.shutdownNow();
    }

    private String base() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @Test
    void twentyRequestsAtConcurrencyTenAllSucceedQuickly() {
        LabTestSupport.Result result = LabTestSupport.run("slowload", "--base", base(), "--requests", "20",
                "--concurrency", "10", "--parcel", "PP-000050");
        assertEquals(0, result.status(), result.stderr());
        assertEquals("20", result.get("requests"));
        assertEquals("20", result.get("ok_200"), result.stdout());
        assertEquals("0", result.get("errors"));
        assertEquals("0", result.get("client_timeouts"));
        assertEquals("0", result.get("deadline_504"));
        assertEquals("0", result.get("other"));
        assertEquals("done", result.get("result"));
        long elapsed = Long.parseLong(result.get("elapsed_ms"));
        // two waves of 100 ms plus connection setup; 1500 ms leaves a wide margin for a slow machine
        assertTrue(elapsed < 1500, "elapsed_ms=" + elapsed);
        assertTrue(Double.parseDouble(result.get("p50_ms")) >= 90.0, "p50_ms=" + result.get("p50_ms"));
        assertEquals(20, served.get());
    }

    @Test
    void deadlineHeaderIsSentAndStatusesAreClassified() {
        answerStatus = 504;
        delayMs = 0;
        LabTestSupport.Result result = LabTestSupport.run("slowload", "--base", base(), "--requests", "6",
                "--concurrency", "3", "--deadline-ms", "500");
        assertEquals(0, result.status(), result.stderr());
        assertEquals("6", result.get("deadline_504"), result.stdout());
        assertEquals("0", result.get("ok_200"));
        assertEquals("0", result.get("errors"));
        assertEquals("500", lastDeadlineHeader.get());
    }

    @Test
    void clientTimeoutsAreCountedAsErrorsAndTimeouts() {
        delayMs = 600; // longer than the 150 ms client timeout below: every request times out on the client side
        LabTestSupport.Result result = LabTestSupport.run("slowload", "--base", base(), "--requests", "4",
                "--concurrency", "4", "--client-timeout-ms", "150");
        assertEquals(0, result.status(), result.stderr());
        assertEquals("0", result.get("ok_200"));
        assertEquals("4", result.get("errors"), result.stdout());
        assertEquals("4", result.get("client_timeouts"), result.stdout());
    }

    @Test
    void timeoutDetectionWalksTheCauseChain() {
        assertTrue(SlowLoadCommand.isTimeout(new HttpTimeoutException("request timed out")));
        assertTrue(SlowLoadCommand.isTimeout(new IOException("wrapper", new HttpTimeoutException("inner"))));
        assertFalse(SlowLoadCommand.isTimeout(new IOException("connection refused")));
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/ConnectionReuseTest.java`

`````java
package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.HttpSupport;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.RawHttp;
import com.senior.parcelpath.mvc.support.Waits;
import java.io.IOException;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Connection reuse seen from the server (S04-07): {@code connections.distinctRemotePorts} of {@code /lab/stats} is the number
 * of distinct client TCP ports seen on tracking requests, a PROXY for the number of connections (known defect 8). One
 * keep-alive client needs one or two connections for 40 requests; {@code Connection: close} costs one connection per
 * request. Shared application context.
 */
@Timeout(120)
class ConnectionReuseTest extends AbstractMvcTest {

    @Test
    void aKeepAliveClientReusesItsConnection() {
        // Proves: 40 sequential requests of one HTTP/1.1 client use at most 2 distinct client ports (normally 1).
        HttpSupport client = new HttpSupport(runtimeInfo.restPort());
        for (int i = 0; i < 40; i++) {
            Response response = client.get(trackingPath("PP-000050"));
            assertEquals(200, response.status(), "request " + i + ": " + response.body());
        }
        // The counter of the last request is written by the filter after the response left the server: wait (bounded).
        Waits.until(Duration.ofSeconds(3), () -> flatInt("requests.total") == 40, () -> flatStats().toString());
        int ports = flatInt("connections.distinctRemotePorts");
        assertTrue(ports >= 1 && ports <= 2, "40 keep-alive requests used " + ports + " client ports");
        assertEquals(40, flatInt("requests.total"));
    }

    @Test
    void connectionCloseCostsOneConnectionPerRequest() throws IOException {
        // Proves: 20 requests with Connection: close (a restricted header, so raw sockets) show at least 15 distinct client
        // ports (a few may be reused by the operating system, hence the tolerance: defect 8).
        for (int i = 0; i < 20; i++) {
            String raw = RawHttp.roundTrip(runtimeInfo.restPort(),
                    RawHttp.getRequest(runtimeInfo.restPort(), trackingPath("PP-000050")), Duration.ofSeconds(5));
            assertEquals(200, RawHttp.status(raw), "request " + i + ": " + raw);
        }
        int ports = flatInt("connections.distinctRemotePorts");
        assertTrue(ports >= 15, "20 closed connections showed only " + ports + " distinct client ports");
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/ContractSuiteTest.java`

`````java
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
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/CourierEventApiTest.java`

`````java
package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.Asserts;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import com.senior.parcelpath.mvc.support.RawHttp;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * The courier event endpoint {@code POST /api/v1/parcels/{id}/events} (brief 3.1): the order of the checks (token, id, body,
 * fields, transition), every rejection with its exact status and code, idempotent replays by eventId, the transition rules,
 * and the 411 and 413 body-size rules. The 503 case (token not configured) is in SecureDefaultsTest. Shared application
 * context; the state is reset before every test.
 */
@Timeout(120)
class CourierEventApiTest extends AbstractMvcTest {

    private static final String EVENTS_PATH = eventsPath("PP-000001");

    private Response post(String parcelId, String body, Map<String, String> headers) {
        return http.post(eventsPath(parcelId), body, headers);
    }

    private static Map<String, String> tokenAnd(String name, String value) {
        return Map.of("X-Courier-Token", COURIER_TOKEN, name, value);
    }

    private void assertEventCount(String parcelId, int expected, String when) {
        assertEquals(expected, Json.num(tracking(parcelId), "eventCount"), "eventCount of " + parcelId + " " + when);
    }

    @Test
    void aMissingTokenIs401() {
        // Proves: unauthorized 401 without X-Courier-Token, and nothing is stored.
        Response response = post("PP-000001", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", "x"), Map.of());
        Asserts.error(response, 401, "unauthorized");
        assertEventCount("PP-000001", 1, "after the refused event");
    }

    @Test
    void aWrongTokenIs401() {
        // Proves: unauthorized 401 for a wrong token, including one of the right length and a one-character token.
        for (String token : List.of("test-courier-token-0002", "x", "test-courier-token-0001-extra", " ")) {
            Response response = post("PP-000001", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", "x"),
                    Map.of("X-Courier-Token", token));
            Asserts.error(response, 401, "unauthorized");
        }
        assertEventCount("PP-000001", 1, "after the refused events");
    }

    @Test
    void authorisationIsCheckedBeforeTheIdAndTheBody() {
        // Proves: order of checks: 401 beats an invalid id, a malformed body and a wrong media type.
        Asserts.error(post("PP-1", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null), Map.of()), 401, "unauthorized");
        Asserts.error(post("PP-000001", "{\"eventId\":", Map.of()), 401, "unauthorized");
        Asserts.error(post("PP-000001", "x", Map.of("Content-Type", "text/plain")), 401, "unauthorized");
    }

    @Test
    void theIdIsCheckedBeforeTheBody() {
        // Proves: order of checks: an invalid id is 400 invalid_parcel_id even when the body is malformed; an unknown id is 404.
        Asserts.error(post("PP-1", "{\"eventId\":", tokenAnd("X-Probe", "1")), 400, "invalid_parcel_id");
        Asserts.error(postEvent("PP-000101", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null)), 404, "parcel_not_found");
    }

    @Test
    void aWrongMediaTypeIs415() {
        // Proves: unsupported_media_type 415 for text/plain and application/xml; JSON with a charset is accepted.
        String body = eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null);
        for (String type : List.of("text/plain", "application/xml")) {
            Asserts.error(post("PP-000001", body, tokenAnd("Content-Type", type)), 415, "unsupported_media_type");
        }
        assertEventCount("PP-000001", 1, "after the refused events");
        Response accepted = post("PP-000001", body, tokenAnd("Content-Type", "application/json; charset=UTF-8"));
        assertEquals(201, accepted.status(), accepted.body());
    }

    @Test
    void malformedJsonIs400MalformedJson() {
        // Proves: malformed_json 400 for a truncated document and for text that is not JSON at all.
        for (String body : List.of("{\"eventId\":", "not json", "{'eventId':'single quotes'}")) {
            Asserts.error(postEvent("PP-000001", body), 400, "malformed_json");
        }
        assertEventCount("PP-000001", 1, "after the refused events");
    }

    @Test
    void anUnknownPropertyIs400InvalidRequest() {
        // Proves: the strict reader (ADR-012): a property that is not part of the body is rejected, nothing is stored.
        String body = "{\"eventId\":\"" + uniqueEventId() + "\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\","
                + "\"priority\":1}";
        Asserts.error(postEvent("PP-000001", body), 400, "invalid_request");
        assertEventCount("PP-000001", 1, "after the refused event");
    }

    @Test
    void missingRequiredPropertiesAre400InvalidRequest() {
        // Proves: eventId, status and location are required; an empty object and a JSON array are not events.
        String id = uniqueEventId();
        List<String> bodies = List.of(
                "{\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\"}",
                "{\"eventId\":\"" + id + "\",\"location\":\"Aster Hub\"}",
                "{\"eventId\":\"" + id + "\",\"status\":\"IN_TRANSIT\"}",
                "{}",
                "[]");
        for (String body : bodies) {
            Asserts.error(postEvent("PP-000001", body), 400, "invalid_request");
        }
    }

    @Test
    void wrongPropertyTypesAre400InvalidRequest() {
        // Proves: no lenient coercion: a number or an object where text is required is invalid_request.
        String id = uniqueEventId();
        List<String> bodies = List.of(
                "{\"eventId\":12345678,\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\"}",
                "{\"eventId\":\"" + id + "\",\"status\":\"IN_TRANSIT\",\"location\":123}",
                "{\"eventId\":\"" + id + "\",\"status\":\"IN_TRANSIT\",\"location\":[\"Aster Hub\"]}",
                "{\"eventId\":\"" + id + "\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":42}",
                "{\"eventId\":\"" + id + "\",\"status\":\"IN_TRANSIT\",\"location\":{\"name\":\"Aster Hub\"}}");
        for (String body : bodies) {
            Asserts.error(postEvent("PP-000001", body), 400, "invalid_request");
        }
    }

    @Test
    void fieldRuleViolationsAre400InvalidRequest() {
        // Proves: eventId ^[A-Za-z0-9._-]{8,64}$, location ^[A-Za-z0-9 .,'-]{1,60}$, note at most 200 characters without
        // control characters.
        String ok = uniqueEventId();
        List<String> bodies = List.of(
                eventJson("short", "IN_TRANSIT", "Aster Hub", null),
                eventJson("x".repeat(65), "IN_TRANSIT", "Aster Hub", null),
                eventJson("bad id with spaces!", "IN_TRANSIT", "Aster Hub", null),
                eventJson(ok, "IN_TRANSIT", "", null),
                eventJson(ok, "IN_TRANSIT", "L".repeat(61), null),
                eventJson(ok, "IN_TRANSIT", "<script>", null),
                eventJson(ok, "IN_TRANSIT", "Aster Hub", "n".repeat(201)),
                "{\"eventId\":\"" + ok + "\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":\"bell\\u0007here\"}");
        for (String body : bodies) {
            Asserts.error(postEvent("PP-000001", body), 400, "invalid_request");
        }
        assertEventCount("PP-000001", 1, "after the refused events");
    }

    @Test
    void theLimitsOfTheFieldRulesAreAccepted() {
        // Proves: the inclusive bounds: eventId of 8 and of 64 characters, location of 60, note of 200 characters.
        assertEquals(201, postEvent("PP-000001", eventJson("a".repeat(8), "IN_TRANSIT", "Aster Hub", null)).status());
        assertEquals(201, postEvent("PP-000001", eventJson("b".repeat(64), "IN_TRANSIT", "Aster Hub", null)).status());
        assertEquals(201, postEvent("PP-000001", eventJson(uniqueEventId(), "IN_TRANSIT", "L".repeat(60), "n".repeat(200))).status());
        assertEventCount("PP-000001", 4, "after three accepted events");
    }

    @Test
    void anUnknownStatusNameIs400InvalidStatus() {
        // Proves: invalid_status 400 for a name that is not a status; the names are exact upper case.
        for (String status : List.of("LOST", "in_transit", "ARRIVED")) {
            Asserts.error(postEvent("PP-000001", eventJson(uniqueEventId(), status, "Aster Hub", null)), 400, "invalid_status");
        }
    }

    @Test
    void createdCannotBePostedAsAnEvent() {
        // Proves: CREATED is a valid status name that may never follow anything: 409 invalid_transition.
        Asserts.error(postEvent("PP-000001", eventJson(uniqueEventId(), "CREATED", "Aster Hub", null)), 409, "invalid_transition");
        Asserts.error(postEvent("PP-000050", eventJson(uniqueEventId(), "CREATED", "Aster Hub", null)), 409, "invalid_transition");
    }

    @Test
    void aValidEventIs201AndTheReplayIs200WithoutAppending() {
        // Proves: ADR-014: 201 replayed=false, then the identical request 200 replayed=true; the count grows only once.
        String body = eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", "left the origin hub");
        Response created = postEvent("PP-000001", body);
        assertEquals(201, created.status(), created.body());
        JsonNode createdBody = Json.tree(created.body());
        assertEquals(false, createdBody.path("replayed").booleanValue(), created.body());
        assertNotNull(Json.str(createdBody, "eventId"));
        JsonNode event = createdBody.path("event");
        assertEquals(2, Json.num(event, "seq"));
        assertEquals("IN_TRANSIT", Json.str(event, "status"));
        assertEquals("Aster Hub", Json.str(event, "location"));
        assertEquals("left the origin hub", Json.str(event, "note"));
        assertNotNull(Json.str(event, "occurredAt"));
        assertEventCount("PP-000001", 2, "after the first post");

        Response replay = postEvent("PP-000001", body);
        assertEquals(200, replay.status(), replay.body());
        JsonNode replayBody = Json.tree(replay.body());
        assertEquals(true, replayBody.path("replayed").booleanValue(), replay.body());
        assertEquals(2, Json.num(replayBody.path("event"), "seq"), "the replay returns the stored event");
        assertEventCount("PP-000001", 2, "after the replay");
    }

    @Test
    void anAcceptedEventChangesTheStatusTheCountAndTheLastEvent() {
        // Proves: the parcel view follows the events: CREATED -> IN_TRANSIT -> DELIVERED, count and last event updated.
        assertEquals(201, postEvent("PP-000001", eventJson(uniqueEventId(), "IN_TRANSIT", "Birch Depot", "scanned")).status());
        JsonNode inTransit = tracking("PP-000001");
        assertEquals("IN_TRANSIT", Json.str(inTransit, "status"));
        assertEquals(2, Json.num(inTransit, "eventCount"));
        assertEquals("Birch Depot", Json.str(inTransit.path("lastEvent"), "location"));
        assertEquals(2, Json.num(inTransit.path("lastEvent"), "seq"));
        assertEquals("CR-02", Json.str(inTransit, "courierId"));

        assertEquals(201, postEvent("PP-000001", eventJson(uniqueEventId(), "DELIVERED", "Highfield", "handed over")).status());
        JsonNode delivered = tracking("PP-000001");
        assertEquals("DELIVERED", Json.str(delivered, "status"));
        assertEquals(3, Json.num(delivered, "eventCount"));
        assertEquals("DELIVERED", Json.str(delivered.path("lastEvent"), "status"));

        Asserts.error(postEvent("PP-000001", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null)), 409, "invalid_transition");
        assertEventCount("PP-000001", 3, "after the refused transition");
    }

    @Test
    void aNullOrMissingNoteIsStoredAsAnEmptyString() {
        // Proves: brief 3.1: note is optional and null is stored as the empty string (in the reply and in the history).
        Response omitted = postEvent("PP-000001", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null));
        assertEquals(201, omitted.status(), omitted.body());
        assertEquals("", Json.str(Json.tree(omitted.body()).path("event"), "note"), omitted.body());
        String explicitNull = "{\"eventId\":\"" + uniqueEventId() + "\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":null}";
        Response nulled = postEvent("PP-000001", explicitNull);
        assertEquals(201, nulled.status(), nulled.body());
        assertEquals("", Json.str(Json.tree(nulled.body()).path("event"), "note"), nulled.body());
        JsonNode items = Json.tree(http.get(historyPath("PP-000001")).body()).path("items");
        assertEquals(3, items.size());
        assertEquals("", Json.str(items.get(2), "note"));
    }

    @Test
    void anAcceptedEventIsVisibleInTheHistory() {
        // Proves: the event is appended at the end of the history with the next seq and the posted values.
        assertEquals(201, postEvent("PP-000050", eventJson(uniqueEventId(), "IN_TRANSIT", "Gale Hub", "extra scan")).status());
        JsonNode page = Json.tree(http.get(historyPath("PP-000050") + "?limit=100").body());
        JsonNode items = page.path("items");
        assertEquals(46, items.size());
        JsonNode last = items.get(45);
        assertEquals(46, Json.num(last, "seq"));
        assertEquals("IN_TRANSIT", Json.str(last, "status"));
        assertEquals("Gale Hub", Json.str(last, "location"));
        assertEquals("extra scan", Json.str(last, "note"));
    }

    @Test
    void theSameEventIdWithDifferentContentIs409EventIdReused() {
        // Proves: ADR-014: same eventId but another location, note or status is event_id_reused 409; the count is unchanged.
        String id = uniqueEventId();
        assertEquals(201, postEvent("PP-000001", eventJson(id, "IN_TRANSIT", "Aster Hub", "first")).status());
        Asserts.error(postEvent("PP-000001", eventJson(id, "IN_TRANSIT", "Birch Depot", "first")), 409, "event_id_reused");
        Asserts.error(postEvent("PP-000001", eventJson(id, "IN_TRANSIT", "Aster Hub", "second")), 409, "event_id_reused");
        Asserts.error(postEvent("PP-000001", eventJson(id, "DELIVERED", "Aster Hub", "first")), 409, "event_id_reused");
        assertEventCount("PP-000001", 2, "after the refused reuses");
    }

    @Test
    void aDeliveredParcelRefusesFurtherEvents() {
        // Proves: DELIVERED -> nothing: IN_TRANSIT and DELIVERED after DELIVERED are invalid_transition 409.
        Asserts.error(postEvent("PP-000100", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null)), 409, "invalid_transition");
        Asserts.error(postEvent("PP-000100", eventJson(uniqueEventId(), "DELIVERED", "Riverton", null)), 409, "invalid_transition");
        assertEventCount("PP-000100", 3, "after the refused events");
    }

    @Test
    void aCreatedParcelCannotBeDeliveredDirectlyAndDeliveryHappensOnce() {
        // Proves: the transition table: CREATED -> DELIVERED is refused, CREATED -> IN_TRANSIT -> DELIVERED is accepted,
        // and a further DELIVERED (with a new event id) is refused.
        Asserts.error(postEvent("PP-000001", eventJson(uniqueEventId(), "DELIVERED", "Highfield", null)), 409, "invalid_transition");
        assertEquals(201, postEvent("PP-000001", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null)).status());
        assertEquals(201, postEvent("PP-000001", eventJson(uniqueEventId(), "DELIVERED", "Highfield", null)).status());
        Asserts.error(postEvent("PP-000001", eventJson(uniqueEventId(), "DELIVERED", "Highfield", null)), 409, "invalid_transition");
    }

    @Test
    void aRequestWithoutContentLengthIs411() throws IOException {
        // Proves: length_required 411 for a chunked request (no Content-Length); sent on a raw socket because
        // java.net.http always sets the length. The check C-15 is the BodyLimitFilter.
        String json = eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null);
        int length = json.getBytes(StandardCharsets.UTF_8).length;
        String request = "POST " + EVENTS_PATH +" HTTP/1.1\r\n"
                + "Host: 127.0.0.1:" + runtimeInfo.restPort() + "\r\n"
                + "X-Courier-Token: " + COURIER_TOKEN + "\r\n"
                + "Content-Type: application/json\r\n"
                + "Transfer-Encoding: chunked\r\n"
                + "Connection: close\r\n\r\n"
                + Integer.toHexString(length) + "\r\n" + json + "\r\n0\r\n\r\n";
        String raw = RawHttp.roundTrip(runtimeInfo.restPort(), request, Duration.ofSeconds(5));
        assertEquals(411, RawHttp.status(raw), raw);
        assertTrue(raw.contains("\"error\":\"length_required\""), raw);
        assertEventCount("PP-000001", 1, "after the refused request");
    }

    @Test
    void aBodyOverTheLimitIs413() {
        // Proves: payload_too_large 413 for a body of 16385 bytes (limit 16384), nothing stored.
        Response response = postEvent("PP-000001", bodyOfExactly(16385));
        Asserts.error(response, 413, "payload_too_large");
        assertEventCount("PP-000001", 1, "after the refused request");
    }

    @Test
    void aBodyExactlyAtTheLimitIsNotTooLarge() {
        // Proves: the limit is "over 16384 bytes": a body of exactly 16384 bytes is read and then fails the field rule on
        // the 16 KB note (400 invalid_request), not 413.
        Response response = postEvent("PP-000001", bodyOfExactly(16384));
        assertFalse(response.status() == 413, "16384 bytes are allowed: " + response.body());
        Asserts.error(response, 400, "invalid_request");
    }

    /** A JSON event body whose note makes the UTF-8 size exactly {@code bytes}. */
    private static String bodyOfExactly(int bytes) {
        String prefix = "{\"eventId\":\"" + uniqueEventId() + "\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":\"";
        String suffix = "\"}";
        int padding = bytes - prefix.getBytes(StandardCharsets.UTF_8).length - suffix.length();
        String body = prefix + "a".repeat(padding) + suffix;
        assertEquals(bytes, body.getBytes(StandardCharsets.UTF_8).length);
        return body;
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/EtaTimeoutTest.java`

`````java
package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.Asserts;
import com.senior.parcelpath.mvc.support.FakeCourier;
import com.senior.parcelpath.mvc.support.HttpSupport;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import com.senior.parcelpath.mvc.support.StandaloneApp;
import com.senior.parcelpath.mvc.support.Waits;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;
import tools.jackson.databind.JsonNode;

/**
 * The ETA endpoint against a slow or failing courier (brief 3.4): the formula, the timeout budget (header and default), the
 * 502 and 409 mappings, the headers the courier receives, and the point of the whole lesson: a stuck ETA call does not slow
 * down tracking. All timing tolerances are PREDICTIONS (check C-20). Shared application context.
 */
@Timeout(120)
class EtaTimeoutTest extends AbstractMvcTest {

    @Test
    void anImmediateCourierGivesTheFormulaMinutes() {
        // Proves: 200 EtaView with etaMinutes = 15 + (index * 7) % 165, the parcel's courier and source "courier".
        for (String parcel : List.of("PP-000001", "PP-000010", "PP-000050", "PP-000070")) {
            Response response = eta(parcel, null);
            assertEquals(200, response.status(), parcel + " -> " + response.body());
            JsonNode body = Json.tree(response.body());
            assertEquals(parcel, Json.str(body, "parcelId"));
            int index = Integer.parseInt(parcel.substring(3));
            assertEquals(String.format("CR-%02d", (index % 5) + 1), Json.str(body, "courierId"), parcel);
            assertEquals(15 + (index * 7) % 165, Json.num(body, "etaMinutes"), parcel);
            assertEquals(FakeCourier.expectedEtaMinutes(parcel), Json.num(body, "etaMinutes"));
            assertEquals("courier", Json.str(body, "source"));
        }
        assertEquals(35, Json.num(Json.tree(eta("PP-000050", null).body()), "etaMinutes"));
    }

    @Test
    void aShortDeadlineGives504WithinTheBudget() {
        // Proves: S04-05 / brief 3.4: courier delay 1500 ms, X-Deadline-Ms 300: 504 deadline_exceeded, PREDICTED within
        // budget + 150 ms (asserted at 900 ms to leave slack for a slow machine).
        FAKE.delayMs(1500);
        long start = System.nanoTime();
        Response response = eta("PP-000050", "300");
        long elapsed = Waits.elapsedMs(start);
        Asserts.error(response, 504, "deadline_exceeded");
        assertTrue(elapsed < 900, "the 504 must arrive within the budget, took " + elapsed + " ms");
    }

    @Test
    void theDefaultBudgetGives504AfterAboutOneSecond() {
        // Proves: without X-Deadline-Ms the budget is 1000 ms: courier delay 3000 ms -> 504 in about 1000 ms (+ 500 ms slack).
        FAKE.delayMs(3000);
        long start = System.nanoTime();
        Response response = eta("PP-000050", null);
        long elapsed = Waits.elapsedMs(start);
        Asserts.error(response, 504, "deadline_exceeded");
        assertTrue(elapsed < 1500, "the default budget is 1000 ms, took " + elapsed + " ms");
        assertTrue(elapsed >= 500, "the call must really wait for the courier first, took " + elapsed + " ms");
    }

    @Test
    void aFailingCourierGives502() {
        // Proves: a non-2xx answer of the courier is 502 courier_unavailable (the 500 of the courier is not passed through).
        FAKE.mode(FakeCourier.Mode.HTTP_500);
        Response response = eta("PP-000050", null);
        Asserts.error(response, 502, "courier_unavailable");
        assertEquals(1, FAKE.requests());
    }

    @Test
    void aCourierAnswerOfTheWrongFormIs502() {
        // Proves: brief 3.4: an answer that is not valid JSON of the expected shape is 502 courier_unavailable.
        FAKE.mode(FakeCourier.Mode.GARBAGE);
        Asserts.error(eta("PP-000050", null), 502, "courier_unavailable");
        FAKE.mode(FakeCourier.Mode.WRONG_SHAPE);
        Asserts.error(eta("PP-000050", null), 502, "courier_unavailable");
    }

    @Test
    void aCourierThatRefusesConnectionsGives502() throws IOException {
        // Proves: connection refused is 502 courier_unavailable. The shared courier cannot be stopped without breaking the
        // other tests (a restart on the same port is not guaranteed), so a second application is started whose courier base
        // URL is a port that was bound and closed a moment ago.
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByAddress(new byte[] {127, 0, 0, 1}))) {
            closedPort = socket.getLocalPort();
        }
        try (ConfigurableApplicationContext other = StandaloneApp.start(WebApplicationType.SERVLET,
                "parcelpath.lab.enabled=false", "parcelpath.courier.base-url=http://127.0.0.1:" + closedPort)) {
            HttpSupport otherHttp = new HttpSupport(StandaloneApp.restPort(other));
            Response response = otherHttp.get(etaPath("PP-000050"), Map.of("X-Deadline-Ms", "3000"));
            Asserts.error(response, 502, "courier_unavailable");
            assertEquals(200, otherHttp.get(trackingPath("PP-000050")).status(), "tracking does not need the courier");
        }
    }

    @Test
    void aDeliveredParcelGives409WithoutCallingTheCourier() {
        // Proves: already_delivered 409 from TrackingService.courierFor, before any courier call.
        Asserts.error(eta("PP-000100", null), 409, "already_delivered");
        assertEquals(0, FAKE.requests());
    }

    @Test
    void theCourierReceivesTheRequestIdAndTheRemainingDeadline() {
        // Proves: brief 3.4: the courier request carries X-Request-Id and X-Deadline-Ms: <remaining>, never above the budget.
        Response response = http.get(etaPath("PP-000050"), Map.of("X-Request-Id", "req-eta-0001", "X-Deadline-Ms", "2000"));
        assertEquals(200, response.status(), response.body());
        assertEquals("req-eta-0001", FAKE.lastRequestId());
        long remaining = FAKE.lastDeadlineHeaderMs();
        assertTrue(remaining >= 1 && remaining <= 2000, "the courier sees the remaining budget, not more: " + remaining);
    }

    @Test
    void parallelEtaCallsOverlapInsteadOfQueueing() throws Exception {
        // Proves: eight ETA calls to a courier that needs 400 ms each finish together (about 400 ms), not one after the
        // other (3200 ms): the blocking handler of MVC occupies one thread per call, and the pool has plenty of them.
        FAKE.delayMs(400);
        int calls = 8;
        ExecutorService pool = Executors.newFixedThreadPool(calls);
        try {
            CountDownLatch ready = new CountDownLatch(calls);
            CountDownLatch go = new CountDownLatch(1);
            List<Future<Response>> futures = new ArrayList<>();
            for (int i = 0; i < calls; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return eta("PP-000050", "3000");
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "all callers are ready");
            long start = System.nanoTime();
            go.countDown();
            for (Future<Response> future : futures) {
                Response response = future.get(15, TimeUnit.SECONDS);
                assertEquals(200, response.status(), response.body());
            }
            long elapsed = Waits.elapsedMs(start);
            assertTrue(elapsed < 1600, "eight overlapping 400 ms calls took " + elapsed + " ms");
        } finally {
            pool.shutdownNow();
        }
        assertEquals(calls, FAKE.requests());
    }

    @Test
    void trackingStaysFastWhileAnEtaCallIsStuck() throws Exception {
        // Proves: the lesson of the week: a slow courier holds only the ETA handler. Tracking, which never calls the courier,
        // answers in under 200 ms while an ETA call waits 1500 ms for the courier (run concurrently).
        for (int i = 0; i < 3; i++) {
            assertEquals(200, http.get(trackingPath("PP-000050")).status(), "warm-up");
        }
        FAKE.delayMs(1500);
        CompletableFuture<Response> stuck = CompletableFuture.supplyAsync(() -> eta("PP-000050", "3000"));
        // Wait (bounded) until the courier really holds the call: an asynchronous effect without a completion signal.
        Waits.until(Duration.ofSeconds(3), () -> FAKE.inFlight() >= 1, () -> "the ETA call never reached the courier");

        for (int i = 0; i < 5; i++) {
            long start = System.nanoTime();
            Response tracking = http.get(trackingPath("PP-000050"));
            long elapsed = Waits.elapsedMs(start);
            assertEquals(200, tracking.status(), tracking.body());
            assertTrue(elapsed < 200, "tracking took " + elapsed + " ms while an ETA call was stuck");
        }
        assertEquals(0, FAKE.completed(), "the stuck call was still waiting during the tracking calls");

        Response eta = stuck.get(10, TimeUnit.SECONDS);
        assertEquals(200, eta.status(), "the stuck call finishes normally within its budget: " + eta.body());
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/GrpcApiTest.java`

`````java
package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.grpc.v1.EtaReply;
import com.senior.parcelpath.grpc.v1.EtaRequest;
import com.senior.parcelpath.grpc.v1.HistoryReply;
import com.senior.parcelpath.grpc.v1.HistoryRequest;
import com.senior.parcelpath.grpc.v1.ParcelStatus;
import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc.ParcelTrackingBlockingStub;
import com.senior.parcelpath.grpc.v1.TrackingEvent;
import com.senior.parcelpath.grpc.v1.TrackingReply;
import com.senior.parcelpath.grpc.v1.TrackingRequest;
import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.FakeCourier;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * The gRPC API (brief 3.2) through a real channel to the real, ephemeral gRPC port: happy paths, every status mapping with
 * the {@code error-code} trailer, history pages, the limit rules and the ETA call against the fake courier. Shared
 * application context.
 */
@Timeout(120)
class GrpcApiTest extends AbstractMvcTest {

    private static TrackingRequest trackingRequest(String parcelId) {
        return TrackingRequest.newBuilder().setParcelId(parcelId).build();
    }

    private static HistoryRequest historyRequest(String parcelId, int limit, String cursor) {
        return HistoryRequest.newBuilder().setParcelId(parcelId).setLimit(limit).setCursor(cursor).build();
    }

    private static EtaRequest etaRequest(String parcelId) {
        return EtaRequest.newBuilder().setParcelId(parcelId).build();
    }

    private static List<Integer> seqs(HistoryReply reply) {
        List<Integer> seqs = new ArrayList<>();
        for (TrackingEvent event : reply.getItemsList()) {
            seqs.add(event.getSeq());
        }
        return seqs;
    }

    private static List<Integer> range(int from, int toInclusive) {
        List<Integer> values = new ArrayList<>();
        for (int i = from; i <= toInclusive; i++) {
            values.add(i);
        }
        return values;
    }

    private static void assertFailure(StatusRuntimeException failure, Status.Code code, String errorCode) {
        assertEquals(code, failure.getStatus().getCode(), "gRPC status: " + failure);
        assertEquals(errorCode, errorCode(failure), "error-code trailer: " + failure);
        String description = String.valueOf(failure.getStatus().getDescription());
        for (String forbidden : List.of("Exception", "\tat ", "org.", "java.", "SQL")) {
            assertFalse(description.contains(forbidden), "the description leaks '" + forbidden + "': " + description);
        }
    }

    @Test
    void getTrackingReturnsTheFixtureValues() {
        // Proves: GetTracking of PP-000050: every field of TrackingReply incl. the v1.1 additions courier_id and estimated_delivery.
        TrackingReply reply = blockingStub().getTracking(trackingRequest("PP-000050"));
        assertEquals("PP-000050", reply.getParcelId());
        assertEquals(ParcelStatus.PARCEL_STATUS_IN_TRANSIT, reply.getStatus());
        assertEquals("Southgate", reply.getOrigin());
        assertEquals("Lakeside", reply.getDestination());
        assertEquals(2050, reply.getWeightGrams());
        assertEquals(45, reply.getEventCount());
        assertEquals("CR-01", reply.getCourierId());
        assertEquals("2026-01-06T01:00:00Z", reply.getEstimatedDelivery());
        assertTrue(reply.hasLastEvent());
        assertEquals(45, reply.getLastEvent().getSeq());
        assertEquals(ParcelStatus.PARCEL_STATUS_IN_TRANSIT, reply.getLastEvent().getStatus());
        assertEquals("Scanned at hub", reply.getLastEvent().getNote());
        assertEquals("2026-01-03T23:00:00Z", reply.getLastEvent().getOccurredAt());
    }

    @Test
    void aDeliveredParcelHasAnEmptyEstimatedDelivery() {
        // Proves: the REST null becomes the empty string; DELIVERED maps to PARCEL_STATUS_DELIVERED.
        TrackingReply reply = blockingStub().getTracking(trackingRequest("PP-000100"));
        assertEquals(ParcelStatus.PARCEL_STATUS_DELIVERED, reply.getStatus());
        assertEquals("", reply.getEstimatedDelivery());
        assertEquals("CR-01", reply.getCourierId());
        assertEquals(3, reply.getEventCount());
        assertEquals("Riverton", reply.getLastEvent().getLocation());
        assertEquals("Delivered to recipient", reply.getLastEvent().getNote());
    }

    @Test
    void anUnknownParcelIsNotFound() {
        // Proves: parcel_not_found -> NOT_FOUND with the error-code trailer, on all three methods.
        ParcelTrackingBlockingStub stub = blockingStub();
        assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.getTracking(trackingRequest("PP-000101"))),
                Status.Code.NOT_FOUND, "parcel_not_found");
        assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.listHistory(historyRequest("PP-000101", 0, ""))),
                Status.Code.NOT_FOUND, "parcel_not_found");
        assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.getEta(etaRequest("PP-000101"))),
                Status.Code.NOT_FOUND, "parcel_not_found");
    }

    @Test
    void anInvalidParcelIdIsInvalidArgument() {
        // Proves: invalid_parcel_id -> INVALID_ARGUMENT with the error-code trailer; an empty id is invalid too.
        ParcelTrackingBlockingStub stub = blockingStub();
        for (String id : List.of("PP-1", "pp-000001", "", "PP-000001 ")) {
            assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.getTracking(trackingRequest(id))),
                    Status.Code.INVALID_ARGUMENT, "invalid_parcel_id");
            assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.listHistory(historyRequest(id, 0, ""))),
                    Status.Code.INVALID_ARGUMENT, "invalid_parcel_id");
            assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.getEta(etaRequest(id))),
                    Status.Code.INVALID_ARGUMENT, "invalid_parcel_id");
        }
        assertEquals(0, FAKE.requests(), "an invalid id never reaches the courier");
    }

    @Test
    void listHistoryWalksThreePagesOfTwentyTwentyAndFive() {
        // Proves: ListHistory pages like REST: 20, 20, 5 events, seq 1..45, next_cursor empty on the last page.
        ParcelTrackingBlockingStub stub = blockingStub();
        HistoryReply first = stub.listHistory(historyRequest("PP-000050", 20, ""));
        assertEquals(range(1, 20), seqs(first));
        assertFalse(first.getNextCursor().isEmpty());
        assertEquals(20, first.getLimit());
        HistoryReply second = stub.listHistory(historyRequest("PP-000050", 20, first.getNextCursor()));
        assertEquals(range(21, 40), seqs(second));
        assertFalse(second.getNextCursor().isEmpty());
        HistoryReply third = stub.listHistory(historyRequest("PP-000050", 20, second.getNextCursor()));
        assertEquals(range(41, 45), seqs(third));
        assertEquals("", third.getNextCursor(), "an empty next_cursor marks the last page");
        assertEquals("PP-000050", third.getParcelId());
    }

    @Test
    void aLimitOfZeroMeansTheDefaultOfTwenty() {
        // Proves: HistoryRequest.limit 0 -> default 20 (proto3 cannot tell "unset" from 0).
        HistoryReply reply = blockingStub().listHistory(historyRequest("PP-000050", 0, ""));
        assertEquals(20, reply.getItemsCount());
        assertEquals(20, reply.getLimit());
    }

    @Test
    void anInvalidLimitOrCursorIsInvalidArgument() {
        // Proves: limit above 100 or negative -> invalid_limit; a garbage cursor -> invalid_cursor; both INVALID_ARGUMENT.
        ParcelTrackingBlockingStub stub = blockingStub();
        for (int limit : List.of(101, -1, 1000)) {
            assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.listHistory(historyRequest("PP-000050", limit, ""))),
                    Status.Code.INVALID_ARGUMENT, "invalid_limit");
        }
        assertFailure(assertThrows(StatusRuntimeException.class,
                () -> stub.listHistory(historyRequest("PP-000050", 20, "garbage"))),
                Status.Code.INVALID_ARGUMENT, "invalid_cursor");
        assertEquals(100, stub.listHistory(historyRequest("PP-000050", 100, "")).getLimit(), "100 is the inclusive maximum");
    }

    @Test
    void getEtaAnswersTheFormulaMinutes() {
        // Proves: GetEta against the immediate fake courier: etaMinutes 15 + (50 * 7) % 165 = 35, courier CR-01, source courier.
        EtaReply reply = blockingStub().getEta(etaRequest("PP-000050"));
        assertEquals("PP-000050", reply.getParcelId());
        assertEquals("CR-01", reply.getCourierId());
        assertEquals(FakeCourier.expectedEtaMinutes("PP-000050"), reply.getEtaMinutes());
        assertEquals(35, reply.getEtaMinutes());
        assertEquals("courier", reply.getSource());
    }

    @Test
    void etaForADeliveredParcelIsFailedPrecondition() {
        // Proves: already_delivered -> FAILED_PRECONDITION, and the courier is not called.
        ParcelTrackingBlockingStub stub = blockingStub();
        assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.getEta(etaRequest("PP-000100"))),
                Status.Code.FAILED_PRECONDITION, "already_delivered");
        assertEquals(0, FAKE.requests());
    }

    @Test
    void aFailingCourierIsUnavailable() {
        // Proves: courier_unavailable -> UNAVAILABLE when the courier answers 500.
        FAKE.mode(FakeCourier.Mode.HTTP_500);
        ParcelTrackingBlockingStub stub = blockingStub();
        assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.getEta(etaRequest("PP-000050"))),
                Status.Code.UNAVAILABLE, "courier_unavailable");
    }

    @Test
    void anOversizedInboundMessageIsResourceExhausted() {
        // Proves: brief 3.2: the server accepts at most 65536 inbound bytes (grpc.max-inbound-message-bytes); a 70000-character
        // parcel id is refused by grpc-java itself with RESOURCE_EXHAUSTED (no error-code trailer is expected here).
        ParcelTrackingBlockingStub stub = blockingStub();
        StatusRuntimeException failure = assertThrows(StatusRuntimeException.class,
                () -> stub.getTracking(trackingRequest("P".repeat(70_000))));
        assertEquals(Status.Code.RESOURCE_EXHAUSTED, failure.getStatus().getCode(), failure.toString());
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/GrpcDeadlineAndCancelTest.java`

`````java
package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.grpc.v1.EtaReply;
import com.senior.parcelpath.grpc.v1.EtaRequest;
import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc.ParcelTrackingBlockingStub;
import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc.ParcelTrackingStub;
import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.Waits;
import io.grpc.Context;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Deadlines and cancellation over gRPC (brief 3.4 and 3.5, S04-06) against a courier that needs 2 to 3 seconds: the client
 * deadline ends the call, the server default deadline applies when the client sets none, and a cancelled call is cancelled
 * towards the courier too, which the courier observes as an aborted request (C-09, C-10, C-11, all UNVERIFIED). The late
 * abort needs the courier to write its answer, so the abort checks poll (bounded to 3 seconds). Shared application context.
 */
@Timeout(120)
class GrpcDeadlineAndCancelTest extends AbstractMvcTest {

    private static EtaRequest etaRequest() {
        return EtaRequest.newBuilder().setParcelId("PP-000050").build();
    }

    @Test
    void aClientDeadlineEndsTheCallWithDeadlineExceeded() {
        // Proves: a blocking GetEta with a 300 ms deadline against a 2000 ms courier ends with DEADLINE_EXCEEDED within 1000 ms.
        FAKE.delayMs(2000);
        ParcelTrackingBlockingStub stub = blockingStub().withDeadlineAfter(300, TimeUnit.MILLISECONDS);
        long start = System.nanoTime();
        StatusRuntimeException failure = assertThrows(StatusRuntimeException.class, () -> stub.getEta(etaRequest()));
        long elapsed = Waits.elapsedMs(start);
        assertEquals(Status.Code.DEADLINE_EXCEEDED, failure.getStatus().getCode(), failure.toString());
        assertTrue(elapsed < 1000, "the call must end near its 300 ms deadline, took " + elapsed + " ms");
    }

    @Test
    void theClientDeadlineAlsoCancelsTheCourierCall() {
        // Proves: brief 3.4 and 3.5: when the client deadline passes, the in-flight courier call is ended and the courier sees
        // an aborted request (its write fails once it wakes up after 2000 ms). The courier timeout is the remaining budget
        // minus the 50 ms reserve, so the budget timeout of the courier call (counted as courier.timeouts) normally fires a
        // little BEFORE the context deadline cancels the call (counted as courier.cancelled); either one counts as the end
        // of the courier call, and the HttpClient closes the exchange in both cases.
        FAKE.delayMs(2000);
        ParcelTrackingBlockingStub stub = blockingStub().withDeadlineAfter(300, TimeUnit.MILLISECONDS);
        assertThrows(StatusRuntimeException.class, () -> stub.getEta(etaRequest()));

        // Waiting for an asynchronous effect: the server learns about the expired deadline after the client did.
        Waits.until(Duration.ofSeconds(3), () -> flatInt("courier.cancelled") + flatInt("courier.timeouts") >= 1,
                () -> "neither courier.timeouts nor courier.cancelled moved: " + flatStats());
        Waits.until(Duration.ofSeconds(3), () -> FAKE.aborted() >= 1,
                () -> "the courier never saw an aborted request (requests=" + FAKE.requests() + ", completed=" + FAKE.completed() + ")");
    }

    @Test
    void aCancelledCallIsObservedAsCancelledAndReachesTheCourier() throws InterruptedException {
        // Proves: S04-06: the client cancels an async GetEta after the courier received it: the client observes CANCELLED,
        // courier.cancelled >= 1 and the courier's aborted >= 1 (bounded polls of at most 3 s each).
        FAKE.delayMs(2000);
        ParcelTrackingStub stub = asyncStub();
        CountDownLatch finished = new CountDownLatch(1);
        AtomicReference<Status> observed = new AtomicReference<>();
        StreamObserver<EtaReply> observer = new StreamObserver<>() {
            @Override
            public void onNext(EtaReply value) {
                observed.compareAndSet(null, Status.OK);
            }

            @Override
            public void onError(Throwable t) {
                observed.compareAndSet(null, Status.fromThrowable(t));
                finished.countDown();
            }

            @Override
            public void onCompleted() {
                observed.compareAndSet(null, Status.OK);
                finished.countDown();
            }
        };

        Context.CancellableContext cancellable = Context.current().withCancellation();
        cancellable.run(() -> stub.getEta(etaRequest(), observer));

        // Cancel only after the courier really holds the request (about 200 ms in practice): an asynchronous effect.
        Waits.until(Duration.ofSeconds(3), () -> FAKE.requests() >= 1, () -> "the call never reached the courier");
        cancellable.cancel(null);

        assertTrue(finished.await(3, TimeUnit.SECONDS), "the client must observe the end of the call");
        assertNotNull(observed.get());
        assertEquals(Status.Code.CANCELLED, observed.get().getCode(), observed.get().toString());

        Waits.until(Duration.ofSeconds(3), () -> flatInt("courier.cancelled") >= 1,
                () -> "courier.cancelled stayed 0: " + flatStats());
        Waits.until(Duration.ofSeconds(3), () -> FAKE.aborted() >= 1,
                () -> "the courier never saw an aborted request (requests=" + FAKE.requests() + ", completed=" + FAKE.completed() + ")");
    }

    @Test
    void withoutAClientDeadlineTheServerDefaultOfOneSecondApplies() {
        // Proves: brief 3.2: no client deadline means the server default budget (1000 ms): a 3000 ms courier ends with
        // DEADLINE_EXCEEDED (trailer deadline_exceeded) after about one second, never after three.
        FAKE.delayMs(3000);
        ParcelTrackingBlockingStub stub = blockingStub();
        long start = System.nanoTime();
        StatusRuntimeException failure = assertThrows(StatusRuntimeException.class, () -> stub.getEta(etaRequest()));
        long elapsed = Waits.elapsedMs(start);
        assertEquals(Status.Code.DEADLINE_EXCEEDED, failure.getStatus().getCode(), failure.toString());
        assertEquals("deadline_exceeded", errorCode(failure));
        assertTrue(elapsed < 1500, "the default budget is 1000 ms, took " + elapsed + " ms");
        assertTrue(elapsed >= 500, "the call must really wait for the courier first, took " + elapsed + " ms");
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/Http2CleartextTest.java`

`````java
package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.HttpSupport;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import java.io.IOException;
import java.net.http.HttpClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * HTTP/2 over cleartext (h2c) on the REST port (brief 3.1, {@code server.http2.enabled=true}). Whether the JDK
 * {@link HttpClient} upgrade to h2c is accepted by Tomcat 11 is UNVERIFIED (check C-04): the tests assert what is certain
 * (the request is answered, with HTTP/1.1 or HTTP/2) and print the negotiated version so the first run documents the
 * result. Shared application context.
 */
@Timeout(120)
class Http2CleartextTest extends AbstractMvcTest {

    @Test
    void anHttp2ClientIsAnsweredOverCleartext() throws IOException, InterruptedException {
        // Proves: C-04 UNVERIFIED: a client that prefers HTTP/2 gets a 200 over cleartext, whichever version results.
        HttpClient client = HttpSupport.newClient(HttpClient.Version.HTTP_2);
        Response response = HttpSupport.sendWith(client, "http://127.0.0.1:" + runtimeInfo.restPort() + "/api/v1/parcels/PP-000050/tracking");
        System.out.println("Http2CleartextTest: negotiated version over cleartext = " + response.version() + " (C-04 UNVERIFIED)");
        assertEquals(200, response.status(), response.body());
        assertTrue(response.version() == HttpClient.Version.HTTP_1_1 || response.version() == HttpClient.Version.HTTP_2,
                "unexpected version " + response.version());
    }

    @Test
    void bothProtocolVersionsReturnTheSameBody() throws IOException, InterruptedException {
        // Proves: the protocol version changes the framing, never the content.
        String url = "http://127.0.0.1:" + runtimeInfo.restPort() + "/api/v1/parcels/PP-000050/history?limit=10";
        Response h1 = HttpSupport.sendWith(HttpSupport.newClient(HttpClient.Version.HTTP_1_1), url);
        Response h2 = HttpSupport.sendWith(HttpSupport.newClient(HttpClient.Version.HTTP_2), url);
        assertEquals(200, h1.status(), h1.body());
        assertEquals(200, h2.status(), h2.body());
        assertEquals(h1.body(), h2.body());
        assertEquals(HttpClient.Version.HTTP_1_1, h1.version());
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/PaginationApiTest.java`

`````java
package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * Keyset pagination (ADR-006): the 45-event history of PP-000050 in pages of 20, 20 and 5, the list of 100 parcels in five
 * pages, and the stability of the cursors when a courier event is appended between two page requests. Shared application
 * context.
 */
@Timeout(120)
class PaginationApiTest extends AbstractMvcTest {

    /** One fetched page: the parsed body plus the values the tests look at. */
    private record Page(JsonNode body, List<Integer> seqs, String nextCursor, int limit) {
    }

    private Page historyPage(String parcelId, int limit, String cursor) {
        String path = historyPath(parcelId) + "?limit=" + limit + (cursor == null ? "" : "&cursor=" + cursor);
        Response response = http.get(path);
        assertEquals(200, response.status(), path + " -> " + response.body());
        JsonNode body = Json.tree(response.body());
        List<Integer> seqs = new ArrayList<>();
        JsonNode items = body.path("items");
        for (int i = 0; i < items.size(); i++) {
            seqs.add(Json.num(items.get(i), "seq"));
        }
        return new Page(body, seqs, Json.str(body, "nextCursor"), Json.num(body, "limit"));
    }

    private static List<Integer> range(int from, int toInclusive) {
        List<Integer> values = new ArrayList<>();
        for (int i = from; i <= toInclusive; i++) {
            values.add(i);
        }
        return values;
    }

    @Test
    void theHistoryOfParcel50WalksThreePagesOfTwentyTwentyAndFive() {
        // Proves: brief 4: 45 events, limit=20 gives pages of 20, 20 and 5 with seq 1..45 in order, nextCursor null at the end.
        Page first = historyPage("PP-000050", 20, null);
        assertEquals(range(1, 20), first.seqs());
        assertNotNull(first.nextCursor(), "page 1 has a cursor");
        assertEquals(20, first.limit());

        Page second = historyPage("PP-000050", 20, first.nextCursor());
        assertEquals(range(21, 40), second.seqs());
        assertNotNull(second.nextCursor(), "page 2 has a cursor");

        Page third = historyPage("PP-000050", 20, second.nextCursor());
        assertEquals(range(41, 45), third.seqs());
        assertNull(third.nextCursor(), "the last page has no cursor");
        assertEquals(20, third.limit(), "the limit field echoes the effective limit, not the page size");
    }

    @Test
    void theListWalksFivePagesOfTwentyInAscendingIdOrder() {
        // Proves: the list cursor (by id) walks 100 parcels in 5 pages of 20 without gaps or duplicates.
        List<String> ids = new ArrayList<>();
        String cursor = null;
        int pages = 0;
        do {
            String path = "/api/v1/parcels?limit=20" + (cursor == null ? "" : "&cursor=" + cursor);
            Response response = http.get(path);
            assertEquals(200, response.status(), path + " -> " + response.body());
            JsonNode body = Json.tree(response.body());
            JsonNode items = body.path("items");
            assertEquals(20, items.size(), "page " + (pages + 1));
            for (int i = 0; i < items.size(); i++) {
                ids.add(Json.str(items.get(i), "parcelId"));
            }
            cursor = Json.str(body, "nextCursor");
            pages++;
            assertTrue(pages <= 5, "more than five pages: " + ids.size() + " ids so far");
        } while (cursor != null);
        assertEquals(5, pages);
        assertEquals(100, ids.size());
        for (int i = 0; i < 100; i++) {
            assertEquals(String.format("PP-%06d", i + 1), ids.get(i), "position " + i);
        }
    }

    @Test
    void aCourierEventAppendedBetweenPagesChangesNeitherEarlierItemsNorCreatesDuplicates() {
        // Proves: S04-03: a keyset cursor is stable for appends: page 1 re-read is identical, page 2 starts at seq 21 and
        // page 3 ends with the new event (seq 46); every seq appears once.
        Page first = historyPage("PP-000050", 20, null);
        assertEquals(range(1, 20), first.seqs());

        Response appended = postEvent("PP-000050", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", "between pages"));
        assertEquals(201, appended.status(), appended.body());

        Page second = historyPage("PP-000050", 20, first.nextCursor());
        assertEquals(range(21, 40), second.seqs());
        Page third = historyPage("PP-000050", 20, second.nextCursor());
        assertEquals(range(41, 46), third.seqs(), "the five old events and the new one");
        assertNull(third.nextCursor());

        List<Integer> all = new ArrayList<>(first.seqs());
        all.addAll(second.seqs());
        all.addAll(third.seqs());
        assertEquals(range(1, 46), all, "no gap and no duplicate across the three pages");

        Page firstAgain = historyPage("PP-000050", 20, null);
        assertEquals(first.body().path("items"), firstAgain.body().path("items"), "the earlier page did not change");
        assertEquals(first.nextCursor(), firstAgain.nextCursor(), "the cursor of page 1 did not change");
    }

    @Test
    void aLastPageThatIsExactlyFullHasNoCursor() {
        // Proves: nextCursor is null on the last page even when that page is full (no empty trailing page): 45 events at
        // limit 45, and the 3 events of PP-000100 one by one.
        Page whole = historyPage("PP-000050", 45, null);
        assertEquals(range(1, 45), whole.seqs());
        assertNull(whole.nextCursor(), "limit 45 returns everything: no cursor");

        Page one = historyPage("PP-000100", 1, null);
        assertEquals(List.of(1), one.seqs());
        assertNotNull(one.nextCursor());
        Page two = historyPage("PP-000100", 1, one.nextCursor());
        assertEquals(List.of(2), two.seqs());
        assertNotNull(two.nextCursor());
        Page three = historyPage("PP-000100", 1, two.nextCursor());
        assertEquals(List.of(3), three.seqs());
        assertNull(three.nextCursor(), "the third and last event ends the walk");
    }

    @Test
    void theEffectiveLimitIsEchoedForHistoryAndList() {
        // Proves: HistoryPage.limit and ParcelPage.limit echo the effective limit: the default 20 or the requested one.
        assertEquals(20, historyPage("PP-000050", 20, null).limit());
        assertEquals(7, historyPage("PP-000050", 7, null).limit());
        assertEquals(20, Json.num(Json.tree(http.get("/api/v1/parcels").body()), "limit"));
        assertEquals(7, Json.num(Json.tree(http.get("/api/v1/parcels?limit=7").body()), "limit"));
        assertEquals(20, Json.num(Json.tree(http.get(historyPath("PP-000050")).body()), "limit"));
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/ProtocolParityTest.java`

`````java
package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.grpc.v1.HistoryReply;
import com.senior.parcelpath.grpc.v1.HistoryRequest;
import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc.ParcelTrackingBlockingStub;
import com.senior.parcelpath.grpc.v1.TrackingEvent;
import com.senior.parcelpath.grpc.v1.TrackingReply;
import com.senior.parcelpath.grpc.v1.TrackingRequest;
import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * The same-result rule of brief 3.2: for every one of the 100 fixture parcels the REST JSON and the gRPC reply carry the same
 * values, field by field (status mapping, {@code estimatedDelivery} null versus empty string, {@code lastEvent}), and the
 * first history page equals on items, cursor and effective limit. The error mapping of both protocols agrees as well.
 * Shared application context.
 */
@Timeout(120)
class ProtocolParityTest extends AbstractMvcTest {

    private static String parcelId(int index) {
        return String.format("PP-%06d", index);
    }

    /** REST text status to the proto enum name: IN_TRANSIT to PARCEL_STATUS_IN_TRANSIT. */
    private static String protoStatus(String restStatus) {
        return "PARCEL_STATUS_" + restStatus;
    }

    /** REST null to proto empty string. */
    private static String emptyIfNull(String restValue) {
        return restValue == null ? "" : restValue;
    }

    private static void assertSameEvent(JsonNode rest, TrackingEvent grpc, String context) {
        assertEquals(Json.num(rest, "seq"), grpc.getSeq(), context + " seq");
        assertEquals(protoStatus(Json.str(rest, "status")), grpc.getStatus().name(), context + " status");
        assertEquals(Json.str(rest, "location"), grpc.getLocation(), context + " location");
        assertEquals(Json.str(rest, "note"), grpc.getNote(), context + " note");
        assertEquals(Json.str(rest, "occurredAt"), grpc.getOccurredAt(), context + " occurredAt");
    }

    private static void assertSameHistoryPage(JsonNode rest, HistoryReply grpc, String context) {
        assertEquals(Json.str(rest, "parcelId"), grpc.getParcelId(), context + " parcelId");
        JsonNode items = rest.path("items");
        assertEquals(items.size(), grpc.getItemsCount(), context + " item count");
        for (int i = 0; i < items.size(); i++) {
            assertSameEvent(items.get(i), grpc.getItems(i), context + " item " + i);
        }
        assertEquals(emptyIfNull(Json.str(rest, "nextCursor")), grpc.getNextCursor(), context + " nextCursor");
        assertEquals(Json.num(rest, "limit"), grpc.getLimit(), context + " limit");
    }

    @Test
    void trackingMatchesForAllHundredParcels() {
        // Proves: GetTracking equals REST tracking for PP-000001 .. PP-000100, field by field.
        ParcelTrackingBlockingStub stub = blockingStub();
        for (int i = 1; i <= 100; i++) {
            String id = parcelId(i);
            Response response = http.get(trackingPath(id));
            assertEquals(200, response.status(), id + " -> " + response.body());
            JsonNode rest = Json.tree(response.body());
            TrackingReply grpc = stub.getTracking(TrackingRequest.newBuilder().setParcelId(id).build());

            assertEquals(Json.str(rest, "parcelId"), grpc.getParcelId(), id + " parcelId");
            assertEquals(protoStatus(Json.str(rest, "status")), grpc.getStatus().name(), id + " status");
            assertEquals(Json.str(rest, "origin"), grpc.getOrigin(), id + " origin");
            assertEquals(Json.str(rest, "destination"), grpc.getDestination(), id + " destination");
            assertEquals(Json.num(rest, "weightGrams"), grpc.getWeightGrams(), id + " weightGrams");
            assertEquals(Json.num(rest, "eventCount"), grpc.getEventCount(), id + " eventCount");
            assertEquals(Json.str(rest, "courierId"), grpc.getCourierId(), id + " courierId");
            assertEquals(emptyIfNull(Json.str(rest, "estimatedDelivery")), grpc.getEstimatedDelivery(), id + " estimatedDelivery");
            assertTrue(grpc.hasLastEvent(), id + " has a last event");
            assertSameEvent(rest.path("lastEvent"), grpc.getLastEvent(), id + " lastEvent");
        }
    }

    @Test
    void theFirstHistoryPageMatchesForAllHundredParcels() {
        // Proves: ListHistory (limit 0 = default) equals the REST history without parameters: items, next cursor, limit.
        ParcelTrackingBlockingStub stub = blockingStub();
        for (int i = 1; i <= 100; i++) {
            String id = parcelId(i);
            Response response = http.get(historyPath(id));
            assertEquals(200, response.status(), id + " -> " + response.body());
            HistoryReply grpc = stub.listHistory(HistoryRequest.newBuilder().setParcelId(id).setLimit(0).setCursor("").build());
            assertSameHistoryPage(Json.tree(response.body()), grpc, id);
        }
    }

    @Test
    void everyPageOfTheLongHistoryMatchesWithTheSameCursors() {
        // Proves: the opaque cursor is the same string on both protocols: walking PP-000050 with limit 20 yields equal pages.
        ParcelTrackingBlockingStub stub = blockingStub();
        String cursor = null;
        int pages = 0;
        do {
            String path = historyPath("PP-000050") + "?limit=20" + (cursor == null ? "" : "&cursor=" + cursor);
            JsonNode rest = Json.tree(http.get(path).body());
            HistoryReply grpc = stub.listHistory(HistoryRequest.newBuilder().setParcelId("PP-000050").setLimit(20)
                    .setCursor(cursor == null ? "" : cursor).build());
            assertSameHistoryPage(rest, grpc, "page " + (pages + 1));
            cursor = Json.str(rest, "nextCursor");
            pages++;
            assertTrue(pages <= 3, "PP-000050 has three pages at limit 20");
        } while (cursor != null);
        assertEquals(3, pages);
    }

    @Test
    void theErrorsOfBothProtocolsAgree() {
        // Proves: REST 400 invalid_* <-> INVALID_ARGUMENT and 404 <-> NOT_FOUND, with the REST code as the error-code trailer.
        ParcelTrackingBlockingStub stub = blockingStub();

        Response badId = http.get(trackingPath("PP-1"));
        StatusRuntimeException badIdFailure = assertThrows(StatusRuntimeException.class,
                () -> stub.getTracking(TrackingRequest.newBuilder().setParcelId("PP-1").build()));
        assertEquals(400, badId.status());
        assertEquals(Status.Code.INVALID_ARGUMENT, badIdFailure.getStatus().getCode());
        assertEquals(Json.str(Json.tree(badId.body()), "error"), errorCode(badIdFailure));

        Response missing = http.get(trackingPath("PP-000101"));
        StatusRuntimeException missingFailure = assertThrows(StatusRuntimeException.class,
                () -> stub.getTracking(TrackingRequest.newBuilder().setParcelId("PP-000101").build()));
        assertEquals(404, missing.status());
        assertEquals(Status.Code.NOT_FOUND, missingFailure.getStatus().getCode());
        assertEquals(Json.str(Json.tree(missing.body()), "error"), errorCode(missingFailure));

        Response badLimit = http.get(historyPath("PP-000050") + "?limit=101");
        StatusRuntimeException badLimitFailure = assertThrows(StatusRuntimeException.class,
                () -> stub.listHistory(HistoryRequest.newBuilder().setParcelId("PP-000050").setLimit(101).build()));
        assertEquals(400, badLimit.status());
        assertEquals(Status.Code.INVALID_ARGUMENT, badLimitFailure.getStatus().getCode());
        assertEquals(Json.str(Json.tree(badLimit.body()), "error"), errorCode(badLimitFailure));
        assertNotNull(errorCode(badLimitFailure));
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/RequestStatsTest.java`

`````java
package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc.ParcelTrackingBlockingStub;
import com.senior.parcelpath.grpc.v1.TrackingRequest;
import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.FakeCourier;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import com.senior.parcelpath.mvc.support.Waits;
import io.grpc.StatusRuntimeException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * The lab endpoints of brief 3.7 on a lab-enabled context: the shape of {@code /lab/stats} and its flat format, the request
 * counters by status, thread sets, courier and gRPC counters, the reset of the statistics and of the fixture. Shared
 * application context (platform threads).
 */
@Timeout(120)
class RequestStatsTest extends AbstractMvcTest {

    private static void assertHasObject(JsonNode parent, String name) {
        assertTrue(parent.has(name) && parent.get(name).isObject(), name + " must be an object: " + parent);
    }

    private static void assertHasKeys(JsonNode object, List<String> keys) {
        for (String key : keys) {
            assertTrue(object.has(key), "missing key " + key + " in " + object);
        }
    }

    @Test
    void theStatsJsonHasTheDocumentedShape() {
        // Proves: brief 3.7: sections runtime, requests, connections, threads, courier, grpc with their keys.
        Response response = http.get("/lab/stats");
        assertEquals(200, response.status(), response.body());
        assertTrue(String.valueOf(response.header("Content-Type")).startsWith("application/json"), response.headers().toString());
        JsonNode stats = Json.tree(response.body());
        for (String section : List.of("runtime", "requests", "connections", "threads", "courier", "grpc")) {
            assertHasObject(stats, section);
        }
        assertHasKeys(stats.path("runtime"), List.of("mode", "virtualThreads", "tomcatMaxThreads", "deadlineDefaultMs", "unboundedCourier"));
        assertHasKeys(stats.path("requests"), List.of("total", "inFlight", "maxInFlight", "byStatus"));
        assertHasObject(stats.path("requests"), "byStatus");
        assertHasKeys(stats.path("connections"), List.of("distinctRemotePorts"));
        assertHasKeys(stats.path("threads"), List.of("distinctHandlerThreads", "virtualHandlerThreads"));
        assertHasKeys(stats.path("courier"), List.of("calls", "ok", "timeouts", "unavailable", "cancelled"));
        assertHasKeys(stats.path("grpc"), List.of("calls", "byCode"));
        assertHasObject(stats.path("grpc"), "byCode");

        JsonNode runtime = stats.path("runtime");
        assertEquals("mvc-platform", Json.str(runtime, "mode"));
        assertEquals(false, runtime.path("virtualThreads").booleanValue());
        assertTrue(Json.num(runtime, "tomcatMaxThreads") > 0, runtime.toString());
        assertEquals(1000, Json.num(runtime, "deadlineDefaultMs"));
        assertEquals(false, runtime.path("unboundedCourier").booleanValue());
    }

    @Test
    void theFlatFormatIsOnePathValueLinePerNumberOrString() {
        // Proves: ?format=flat is text/plain with path=value lines that shell scripts can read; after a reset the counters are 0.
        Response response = http.get("/lab/stats?format=flat");
        assertEquals(200, response.status(), response.body());
        assertTrue(String.valueOf(response.header("Content-Type")).startsWith("text/plain"), response.headers().toString());
        for (String line : response.body().split("\\R")) {
            if (!line.isBlank()) {
                assertTrue(line.matches("[A-Za-z0-9._-]+=.*"), "not a path=value line: '" + line + "'");
            }
        }
        Map<String, String> flat = flatStats();
        assertEquals("mvc-platform", flat.get("runtime.mode"));
        assertEquals("false", flat.get("runtime.virtualThreads"));
        assertEquals("0", flat.get("requests.total"));
        assertEquals("0", flat.get("courier.cancelled"));
        assertEquals("0", flat.get("grpc.calls"));
        assertNotNull(flat.get("connections.distinctRemotePorts"));
    }

    @Test
    void requestsAreCountedByStatus() {
        // Proves: requests.total and requests.byStatus follow the known calls: three 200, two 400 and one 404.
        for (int i = 0; i < 3; i++) {
            assertEquals(200, http.get(trackingPath("PP-000001")).status());
        }
        for (int i = 0; i < 2; i++) {
            assertEquals(400, http.get(trackingPath("PP-1")).status());
        }
        assertEquals(404, http.get(trackingPath("PP-000101")).status());
        // Waiting for a counter that another thread updates when the request ends.
        Waits.until(Duration.ofSeconds(3), () -> flatInt("requests.total") == 6, () -> flatStats().toString());
        assertEquals(3, flatInt("requests.byStatus.200"));
        assertEquals(2, flatInt("requests.byStatus.400"));
        assertEquals(1, flatInt("requests.byStatus.404"));
        JsonNode byStatus = labStats().path("requests").path("byStatus");
        assertEquals(3, byStatus.path("200").intValue());
        assertEquals(0, flatInt("requests.inFlight"));
    }

    @Test
    void theLabEndpointsThemselvesAreNotCounted() {
        // Proves: brief 3.7: reading the statistics does not change them.
        for (int i = 0; i < 3; i++) {
            assertEquals(200, http.get("/lab/stats").status());
            assertEquals(200, http.get("/lab/stats?format=flat").status());
        }
        assertEquals(0, flatInt("requests.total"));
    }

    @Test
    void handlerThreadsAreCounted() {
        // Proves: after requests distinctHandlerThreads >= 1; with platform threads virtualHandlerThreads stays 0.
        for (int i = 0; i < 5; i++) {
            assertEquals(200, http.get(trackingPath("PP-000050")).status());
        }
        Waits.until(Duration.ofSeconds(3), () -> flatInt("threads.distinctHandlerThreads") >= 1, () -> flatStats().toString());
        assertEquals(0, flatInt("threads.virtualHandlerThreads"));
        assertTrue(flatInt("connections.distinctRemotePorts") >= 1, "one client connection at least");
    }

    @Test
    void theStatsResetZeroesEverything() {
        // Proves: POST /lab/stats/reset clears counters, ports and thread sets.
        for (int i = 0; i < 4; i++) {
            assertEquals(200, http.get(trackingPath("PP-000001")).status());
        }
        assertEquals(200, eta("PP-000050", null).status());
        Waits.until(Duration.ofSeconds(3), () -> flatInt("requests.total") >= 5, () -> flatStats().toString());
        assertTrue(flatInt("courier.calls") >= 1);

        Response reset = http.post("/lab/stats/reset", null, Map.of());
        assertEquals(200, reset.status(), reset.body());
        Map<String, String> flat = flatStats();
        for (String key : List.of("requests.total", "requests.maxInFlight", "connections.distinctRemotePorts",
                "threads.distinctHandlerThreads", "threads.virtualHandlerThreads", "courier.calls", "courier.ok", "grpc.calls")) {
            assertEquals("0", flat.get(key), key + " after the reset: " + flat);
        }
        assertFalse(flat.containsKey("requests.byStatus.200") && !"0".equals(flat.get("requests.byStatus.200")),
                "requests.byStatus.200 after the reset: " + flat);
    }

    @Test
    void courierCountersFollowTheEtaOutcomes() {
        // Proves: courier.calls/ok/unavailable/timeouts count a success, a 500 of the courier and a timeout.
        // The outcome counter is incremented by the thread that completes the courier future, a moment after the handler
        // thread was released and answered: wait (bounded) for each counter instead of reading it at once.
        assertEquals(200, eta("PP-000050", null).status());
        Waits.until(Duration.ofSeconds(3), () -> flatInt("courier.ok") == 1, () -> flatStats().toString());
        assertEquals(1, flatInt("courier.calls"));

        FAKE.mode(FakeCourier.Mode.HTTP_500);
        assertEquals(502, eta("PP-000050", null).status());
        Waits.until(Duration.ofSeconds(3), () -> flatInt("courier.unavailable") == 1, () -> flatStats().toString());
        assertEquals(2, flatInt("courier.calls"));

        FAKE.mode(FakeCourier.Mode.OK);
        FAKE.delayMs(1500);
        assertEquals(504, eta("PP-000050", "300").status());
        Waits.until(Duration.ofSeconds(3), () -> flatInt("courier.timeouts") == 1, () -> flatStats().toString());
        assertEquals(3, flatInt("courier.calls"));
        assertEquals(1, flatInt("courier.ok"), "the successful call count is unchanged");
    }

    @Test
    void grpcCountersFollowTheCalls() {
        // Proves: grpc.calls and grpc.byCode count one OK and one NOT_FOUND call.
        ParcelTrackingBlockingStub stub = blockingStub();
        stub.getTracking(TrackingRequest.newBuilder().setParcelId("PP-000001").build());
        try {
            stub.getTracking(TrackingRequest.newBuilder().setParcelId("PP-000101").build());
        } catch (StatusRuntimeException expected) {
            // NOT_FOUND is the point of this call
        }
        // Waiting for a counter that the server updates when the call closes, possibly after the client has its answer.
        Waits.until(Duration.ofSeconds(3), () -> flatInt("grpc.calls") == 2, () -> flatStats().toString());
        assertEquals(1, flatInt("grpc.byCode.OK"));
        assertEquals(1, flatInt("grpc.byCode.NOT_FOUND"));
    }

    @Test
    void theFixtureResetRestoresTheOriginalState() {
        // Proves: POST /lab/reset calls TrackingService.reset(): 200 {"status":"reset","parcels":100,"events":383}.
        assertEquals(201, postEvent("PP-000001", eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null)).status());
        assertEquals(2, Json.num(tracking("PP-000001"), "eventCount"));

        Response reset = http.post("/lab/reset", null, Map.of());
        assertEquals(200, reset.status(), reset.body());
        JsonNode body = Json.tree(reset.body());
        assertEquals("reset", Json.str(body, "status"));
        assertEquals(100, Json.num(body, "parcels"));
        assertEquals(383, Json.num(body, "events"));
        assertEquals(1, Json.num(tracking("PP-000001"), "eventCount"), "the courier event is forgotten");
        assertEquals("CREATED", Json.str(tracking("PP-000001"), "status"));
    }

    @Test
    void theLabConfigDescribesTheEffectiveSettings() {
        // Proves: GET /lab/config answers 200 with a non-empty JSON object (its keys are not part of the contract).
        Response response = http.get("/lab/config");
        assertEquals(200, response.status(), response.body());
        JsonNode config = Json.tree(response.body());
        assertTrue(config.isObject() && config.size() > 0, response.body());
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/RestApiTest.java`

`````java
package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.Asserts;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * The REST contract of brief 3.1 on the happy paths: exact tracking fields of three fixture parcels (brief 4), the v1.1
 * additions, caching and request-id headers, unknown paths and wrong methods, and the parcel list with its filters.
 * Shared application context.
 */
@Timeout(120)
class RestApiTest extends AbstractMvcTest {

    private static final List<String> HUBS = List.of("Aster Hub", "Birch Depot", "Cedar Hub", "Dune Depot", "Elm Hub",
            "Fern Depot", "Gale Hub", "Heath Depot", "Iris Hub", "Juniper Depot", "Kestrel Hub", "Linden Depot");

    @Test
    void trackingOfCreatedParcelHasTheExactFields() {
        // Proves: PP-000001 (i=1): CREATED, Eastmere -> Highfield, 237 g, CR-02, one event, estimate createdAt + 72 h.
        Response response = http.get(trackingPath("PP-000001"));
        assertEquals(200, response.status(), response.body());
        assertTrue(String.valueOf(response.header("Content-Type")).startsWith("application/json"), response.headers().toString());
        JsonNode body = Json.tree(response.body());
        assertEquals("PP-000001", Json.str(body, "parcelId"));
        assertEquals("CREATED", Json.str(body, "status"));
        assertEquals("Eastmere", Json.str(body, "origin"));
        assertEquals("Highfield", Json.str(body, "destination"));
        assertEquals(237, Json.num(body, "weightGrams"));
        assertEquals(1, Json.num(body, "eventCount"));
        assertEquals("CR-02", Json.str(body, "courierId"));
        assertEquals("2026-01-04T00:00:00Z", Json.str(body, "estimatedDelivery"));
        JsonNode last = body.path("lastEvent");
        assertEquals(1, Json.num(last, "seq"));
        assertEquals("CREATED", Json.str(last, "status"));
        assertEquals("Eastmere", Json.str(last, "location"));
        assertEquals("Label created", Json.str(last, "note"));
        assertEquals("2026-01-01T00:00:00Z", Json.str(last, "occurredAt"));
    }

    @Test
    void trackingOfTheSpecialParcelHasFortyFiveEvents() {
        // Proves: PP-000050 (i=50): IN_TRANSIT, Southgate -> Lakeside, 2050 g, CR-01, 45 events, last event 22 h after creation.
        JsonNode body = tracking("PP-000050");
        assertEquals("PP-000050", Json.str(body, "parcelId"));
        assertEquals("IN_TRANSIT", Json.str(body, "status"));
        assertEquals("Southgate", Json.str(body, "origin"));
        assertEquals("Lakeside", Json.str(body, "destination"));
        assertEquals(2050, Json.num(body, "weightGrams"));
        assertEquals(45, Json.num(body, "eventCount"));
        assertEquals("CR-01", Json.str(body, "courierId"));
        // createdAt = 2026-01-01T00:00:00Z + 49 h
        assertEquals("2026-01-06T01:00:00Z", Json.str(body, "estimatedDelivery"));
        JsonNode last = body.path("lastEvent");
        assertEquals(45, Json.num(last, "seq"));
        assertEquals("IN_TRANSIT", Json.str(last, "status"));
        assertEquals("Scanned at hub", Json.str(last, "note"));
        assertTrue(HUBS.contains(Json.str(last, "location")), "the location is one of the hubs: " + Json.str(last, "location"));
        // event 45 (k = 44) is 44 * 30 minutes = 22 h after createdAt 2026-01-03T01:00:00Z
        assertEquals("2026-01-03T23:00:00Z", Json.str(last, "occurredAt"));
    }

    @Test
    void trackingOfADeliveredParcelHasNullEstimateAndKeepsTheCourier() {
        // Proves: v1.1 additions: courierId is present, estimatedDelivery is the JSON null (property kept) for DELIVERED.
        Response response = http.get(trackingPath("PP-000100"));
        assertEquals(200, response.status(), response.body());
        assertTrue(response.bodyContains("\"estimatedDelivery\":null"), "the property is kept with a null value: " + response.body());
        JsonNode body = Json.tree(response.body());
        assertEquals("DELIVERED", Json.str(body, "status"));
        assertEquals("Highfield", Json.str(body, "origin"));
        assertEquals("Riverton", Json.str(body, "destination"));
        assertEquals(3900, Json.num(body, "weightGrams"));
        assertEquals("CR-01", Json.str(body, "courierId"));
        assertTrue(body.path("estimatedDelivery").isNull(), response.body());
        assertEquals(3, Json.num(body, "eventCount"));
        JsonNode last = body.path("lastEvent");
        assertEquals(3, Json.num(last, "seq"));
        assertEquals("DELIVERED", Json.str(last, "status"));
        assertEquals("Riverton", Json.str(last, "location"));
        assertEquals("Delivered to recipient", Json.str(last, "note"));
        assertEquals("2026-01-05T04:00:00Z", Json.str(last, "occurredAt"));
    }

    @Test
    void trackingPropertiesAreWrittenInRecordComponentOrder() {
        // Proves: JSON property order is the record component order of TrackingView (brief 3.1).
        String body = http.get(trackingPath("PP-000050")).body();
        List<String> order = List.of("parcelId", "status", "origin", "destination", "weightGrams", "eventCount", "lastEvent",
                "courierId", "estimatedDelivery");
        int previous = -1;
        for (String property : order) {
            int position = body.indexOf("\"" + property + "\":");
            assertTrue(position > previous, property + " must come after the previous property in " + body);
            previous = position;
        }
    }

    @Test
    void trackingAndHistoryAreNeverCached() {
        // Proves: Cache-Control: no-store on tracking and history (brief 3.1).
        assertEquals("no-store", http.get(trackingPath("PP-000001")).header("Cache-Control"));
        assertEquals("no-store", http.get(historyPath("PP-000001")).header("Cache-Control"));
    }

    @Test
    void aRequestIdIsGeneratedWhenNoneIsSent() {
        // Proves: every response carries X-Request-Id; without an incoming one it is a UUID (success and error responses).
        String uuid = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";
        String ok = http.get(trackingPath("PP-000001")).header("X-Request-Id");
        String error = http.get(trackingPath("PP-000101")).header("X-Request-Id");
        assertNotNull(ok);
        assertNotNull(error);
        assertTrue(ok.matches(uuid), "a generated id is a UUID: " + ok);
        assertTrue(error.matches(uuid), "a generated id is a UUID: " + error);
        assertNotEquals(ok, error, "two requests get two ids");
    }

    @Test
    void aValidIncomingRequestIdIsEchoed() {
        // Proves: an incoming X-Request-Id of 1-64 characters [A-Za-z0-9_-] is echoed, at both ends of the length range.
        String longest = "a1_-".repeat(16);
        assertEquals(64, longest.length());
        for (String id : List.of("r", "req-2026_ABC-0001", longest)) {
            Response response = http.get(trackingPath("PP-000001"), Map.of("X-Request-Id", id));
            assertEquals(200, response.status(), response.body());
            assertEquals(id, response.header("X-Request-Id"));
        }
    }

    @Test
    void anInvalidIncomingRequestIdIsReplaced() {
        // Proves: 65 characters or a character outside [A-Za-z0-9_-] is not echoed (no header injection, no log forging).
        for (String id : List.of("x".repeat(65), "has space", "semi;colon", "dot.dot", "slash/slash")) {
            Response response = http.get(trackingPath("PP-000001"), Map.of("X-Request-Id", id));
            assertEquals(200, response.status(), response.body());
            String answered = response.header("X-Request-Id");
            assertNotNull(answered, "the response still carries an id for '" + id + "'");
            assertNotEquals(id, answered, "'" + id + "' must be replaced");
            assertEquals(36, answered.length(), "the replacement is a UUID: " + answered);
        }
    }

    @Test
    void anUnknownPathIs404NotFound() {
        // Proves: unknown path 404 not_found with the uniform error body (not a Spring white label page).
        Asserts.error(http.get("/api/v1/nothing-here"), 404, "not_found");
        Asserts.error(http.get("/nowhere"), 404, "not_found");
        Asserts.error(http.get("/api/v1/parcels/PP-000001/unknown"), 404, "not_found");
    }

    @Test
    void aWrongMethodIs405MethodNotAllowed() {
        // Proves: a mapped path with the wrong method answers 405 method_not_allowed.
        Asserts.error(http.send("POST", trackingPath("PP-000001"), "{}", Map.of()), 405, "method_not_allowed");
        Asserts.error(http.send("DELETE", trackingPath("PP-000001"), null, Map.of()), 405, "method_not_allowed");
        Asserts.error(http.send("PUT", "/api/v1/parcels", "{}", Map.of()), 405, "method_not_allowed");
        Asserts.error(http.send("GET", eventsPath("PP-000001"), null, Map.of()), 405, "method_not_allowed");
    }

    @Test
    void theHealthEndpointIsUp() {
        // Proves: GET /actuator/health answers 200 {"status":"UP"}.
        Response response = http.get("/actuator/health");
        assertEquals(200, response.status(), response.body());
        assertEquals("UP", Json.str(Json.tree(response.body()), "status"));
    }

    @Test
    void theHistoryOfAOneEventParcelIsOnePageWithoutCursor() {
        // Proves: history shape: parcelId, items oldest first, nextCursor null, limit echoes the default 20.
        Response response = http.get(historyPath("PP-000001"));
        assertEquals(200, response.status(), response.body());
        JsonNode body = Json.tree(response.body());
        assertEquals("PP-000001", Json.str(body, "parcelId"));
        assertEquals(1, body.path("items").size());
        assertEquals(1, Json.num(body.path("items").get(0), "seq"));
        assertEquals("CREATED", Json.str(body.path("items").get(0), "status"));
        assertTrue(body.path("nextCursor").isNull(), "nextCursor is the JSON null on the last page: " + response.body());
        assertTrue(response.bodyContains("\"nextCursor\":null"), response.body());
        assertEquals(20, Json.num(body, "limit"));
    }

    @Test
    void theListReturnsTheFirstPageOfTwentyInIdOrder() {
        // Proves: GET /api/v1/parcels: ascending id, default limit 20, a cursor because more parcels follow.
        Response response = http.get("/api/v1/parcels");
        assertEquals(200, response.status(), response.body());
        JsonNode body = Json.tree(response.body());
        JsonNode items = body.path("items");
        assertEquals(20, items.size());
        assertEquals(20, Json.num(body, "limit"));
        assertNotNull(Json.str(body, "nextCursor"), "a cursor is expected: " + response.body());
        assertEquals("PP-000001", Json.str(items.get(0), "parcelId"));
        assertEquals("PP-000020", Json.str(items.get(19), "parcelId"));
        JsonNode first = items.get(0);
        assertEquals("CREATED", Json.str(first, "status"));
        assertEquals("Eastmere", Json.str(first, "origin"));
        assertEquals("Highfield", Json.str(first, "destination"));
    }

    @Test
    void theListSummaryHasOnlyTheFourSummaryProperties() {
        // Proves: ParcelSummary carries parcelId, status, origin, destination in this order and nothing else.
        String body = http.get("/api/v1/parcels?limit=1").body();
        assertTrue(body.startsWith("{\"items\":[{\"parcelId\":\"PP-000001\",\"status\":\"CREATED\",\"origin\":\"Eastmere\","
                + "\"destination\":\"Highfield\"}],\"nextCursor\":\""), body);
    }

    @Test
    void aLimitOfOneHundredReturnsAllParcelsInOnePage() {
        // Proves: brief 4: limit=100 returns the 100 fixture parcels, nextCursor null.
        JsonNode body = Json.tree(http.get("/api/v1/parcels?limit=100").body());
        assertEquals(100, body.path("items").size());
        assertTrue(body.path("nextCursor").isNull());
        assertEquals(100, Json.num(body, "limit"));
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            ids.add(Json.str(body.path("items").get(i), "parcelId"));
        }
        assertEquals(100, ids.size(), "no duplicates");
        assertEquals("PP-000100", Json.str(body.path("items").get(99), "parcelId"));
    }

    @Test
    void theStatusFilterSelectsThirtyFortyAndThirtyParcels() {
        // Proves: brief 4 fixture counts through the status filter: 30 CREATED, 40 IN_TRANSIT, 30 DELIVERED.
        Map<String, Integer> expected = Map.of("CREATED", 30, "IN_TRANSIT", 40, "DELIVERED", 30);
        for (Map.Entry<String, Integer> entry : expected.entrySet()) {
            Response response = http.get("/api/v1/parcels?status=" + entry.getKey() + "&limit=100");
            assertEquals(200, response.status(), response.body());
            JsonNode items = Json.tree(response.body()).path("items");
            assertEquals(entry.getValue().intValue(), items.size(), entry.getKey());
            for (int i = 0; i < items.size(); i++) {
                assertEquals(entry.getKey(), Json.str(items.get(i), "status"));
            }
        }
    }

    @Test
    void anEmptyStatusFilterAndAMissingOneBehaveTheSame() {
        // Proves: RequestValidation.statusFilter: null or empty means no filter.
        JsonNode none = Json.tree(http.get("/api/v1/parcels?limit=100").body());
        JsonNode empty = Json.tree(http.get("/api/v1/parcels?status=&limit=100").body());
        assertEquals(none, empty);
        assertFalse(empty.path("items").size() == 0);
        assertNull(Json.str(empty, "nextCursor"));
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/RestDisconnectIsNotCancelledTest.java`

`````java
package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.RawHttp;
import com.senior.parcelpath.mvc.support.Waits;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Known defect 7 (brief 9): on Spring MVC a REST client disconnect is NOT propagated to the courier call. This test
 * DOCUMENTS A LIMITATION, it does not assert desirable behaviour: it is the PREDICTED behaviour of Tomcat plus a blocking
 * {@code get} in the handler (checks C-09 and C-11), the contrast to gRPC and WebFlux, which do cancel (S04-06). If a future
 * change makes the handler cancel on disconnect, this test fails on purpose and the defect list must be updated.
 *
 * <p>The ETA request carries {@code X-Deadline-Ms: 3000}, above the courier delay of 1000 ms, so the handler thread simply
 * waits for the courier's answer; without that header the 1000 ms default budget would end the call by timeout, which cancels
 * the courier call for a different reason and would make the courier see an abort. Shared application context.
 */
@Timeout(120)
class RestDisconnectIsNotCancelledTest extends AbstractMvcTest {

    @Test
    void aClientThatHangsUpDoesNotCancelTheCourierCall() throws IOException {
        // Proves: PREDICTED limitation: after the client closed its socket, the courier still gets no abort and the
        // application counts no cancellation.
        FAKE.delayMs(1000);
        int port = runtimeInfo.restPort();
        long start = System.nanoTime();
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 3000);
            OutputStream out = socket.getOutputStream();
            out.write(RawHttp.getRequest(port, "/api/v1/parcels/PP-000050/eta", "X-Deadline-Ms: 3000")
                    .getBytes(StandardCharsets.ISO_8859_1));
            out.flush();
            // Hang up only after the courier holds the request (about 200 ms in practice): an asynchronous effect.
            Waits.until(Duration.ofSeconds(3), () -> FAKE.requests() >= 1, () -> "the ETA call never reached the courier");
        }

        // The courier answers after 1000 ms; wait until 1500 ms after the request was sent so that its write has happened.
        // The delay IS the thing under test: an abort, if it were to happen, would be counted at that moment.
        long remaining = 1500 - Waits.elapsedMs(start);
        if (remaining > 0) {
            try {
                Thread.sleep(remaining);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted", e);
            }
        }
        assertEquals(1, FAKE.requests(), "the request reached the courier exactly once");
        assertEquals(0, FAKE.aborted(), "PREDICTED (defect 7): the handler still waits, so the courier is not aborted");
        assertEquals(0, flatInt("courier.cancelled"), "PREDICTED (defect 7): no cancellation is counted on REST/MVC");
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/SecureDefaultsTest.java`

`````java
package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.Asserts;
import com.senior.parcelpath.mvc.support.HttpSupport;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import com.senior.parcelpath.mvc.support.StandaloneApp;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.annotation.DirtiesContext;

/**
 * The secure defaults, on a context with lab mode OFF (like Week 03's SecureDefaultsTest): the lab endpoints do not exist,
 * only {@code health} and {@code metrics} are exposed by the actuator, the server is bound to loopback and error bodies leak
 * nothing internal. Two further tests start an additional application context: one with an EMPTY courier token (events are
 * disabled, 503) and one that reads the packaged {@code application.properties} to check the loopback default. Own context,
 * closed after the class; the statistics are not reset because the lab endpoints are off.
 */
@SpringBootTest(
        classes = ParcelPathMvcApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractMvcTest.P_ADDRESS,
            AbstractMvcTest.P_LAB_OFF,
            AbstractMvcTest.P_TOKEN,
            AbstractMvcTest.P_GRPC_PORT,
            AbstractMvcTest.P_VIRTUAL_OFF
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class SecureDefaultsTest extends AbstractMvcTest {

    @Value("${server.address}")
    private String serverAddress;

    @Autowired
    private ApplicationContext context;

    @Override
    protected boolean labEnabled() {
        return false;
    }

    @Test
    void labEndpointsAnswer404NotFoundWhenLabModeIsOff() {
        // Proves: brief 3.7: every method on /lab/** is 404 not_found without parcelpath.lab.enabled=true.
        Asserts.error(http.get("/lab/stats"), 404, "not_found");
        Asserts.error(http.get("/lab/stats?format=flat"), 404, "not_found");
        Asserts.error(http.get("/lab/config"), 404, "not_found");
        Asserts.error(http.post("/lab/reset", null, Map.of()), 404, "not_found");
        Asserts.error(http.post("/lab/stats/reset", null, Map.of()), 404, "not_found");
        Asserts.error(http.send("DELETE", "/lab/anything", null, Map.of()), 404, "not_found");
        // and the 404 did not reset anything
        assertEquals(1, Json.num(tracking("PP-000001"), "eventCount"));
    }

    @Test
    void actuatorExposesOnlyHealthAndMetrics() {
        // Proves: health and metrics are served; env, beans, heapdump, shutdown and the other sensitive endpoints are 404.
        assertEquals(200, http.get("/actuator/health").status());
        assertEquals(200, http.get("/actuator/metrics").status());
        for (String endpoint : List.of("env", "beans", "heapdump", "threaddump", "mappings", "configprops", "loggers")) {
            Response response = http.get("/actuator/" + endpoint);
            assertEquals(404, response.status(), endpoint + " -> " + response.body());
        }
        Response shutdown = http.post("/actuator/shutdown", null, Map.of());
        assertTrue(shutdown.status() == 404 || shutdown.status() == 405, "shutdown must not exist: " + shutdown.status());
        // and the application is still serving
        assertEquals(200, http.get(trackingPath("PP-000001")).status());
    }

    @Test
    void healthShowsNoDetails() {
        // Proves: management.endpoint.health.show-details=never: the body is only the status.
        Response response = http.get("/actuator/health");
        assertEquals(200, response.status(), response.body());
        assertEquals("UP", Json.str(Json.tree(response.body()), "status"));
        assertFalse(response.bodyContains("components"), response.body());
        assertFalse(response.bodyContains("diskSpace"), response.body());
    }

    @Test
    void theServerIsBoundToTheLoopbackAddress() {
        // Proves: server.address is 127.0.0.1 in the running context (no external exposure of the lab and event surface).
        assertEquals("127.0.0.1", serverAddress);
        assertEquals("127.0.0.1", context.getEnvironment().getProperty("server.address"));
    }

    @Test
    void thePackagedDefaultIsLoopbackToo() {
        // Proves: the loopback binding is the default of application.properties, not only a test override: a second,
        // web-less context that does not override server.address reads 127.0.0.1 and has lab mode off and the TLS connector off.
        try (ConfigurableApplicationContext started = StandaloneApp.startWithPackagedDefaults(WebApplicationType.NONE,
                "parcelpath.courier-token=")) {
            assertEquals("127.0.0.1", started.getEnvironment().getProperty("server.address"));
            assertEquals("false", started.getEnvironment().getProperty("parcelpath.lab.enabled"));
            assertEquals("false", started.getEnvironment().getProperty("parcelpath.tls.enabled"));
            assertEquals("false", started.getEnvironment().getProperty("parcelpath.lab.unbounded-courier"));
        }
    }

    @Test
    void errorBodiesOfNineForcedErrorPathsLeakNothing() {
        // Proves: clients never see class names, packages, stack traces or SQL on nine forced error paths (not found, bad id,
        // bad limit, bad cursor, unknown path, wrong method, malformed JSON, missing token, bad deadline).
        Map<String, String> token = Map.of("X-Courier-Token", COURIER_TOKEN);
        List<Response> errors = List.of(
                http.get(trackingPath("PP-000101")),
                http.get(trackingPath("PP-1")),
                http.get(historyPath("PP-000050") + "?limit=abc"),
                http.get(historyPath("PP-000050") + "?cursor=garbage"),
                http.get("/no/such/path"),
                http.send("POST", trackingPath("PP-000001"), "{}", Map.of()),
                http.post(eventsPath("PP-000001"), "{\"eventId\":", token),
                http.post(eventsPath("PP-000001"), eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null), Map.of()),
                http.get(etaPath("PP-000050"), Map.of("X-Deadline-Ms", "abc")));
        assertEquals(9, errors.size());
        for (Response response : errors) {
            assertTrue(response.status() >= 400 && response.status() < 500, "a client error: " + response.status() + " " + response.body());
            Asserts.noInternals(response);
        }
    }

    @Test
    void anEmptyCourierTokenDisablesCourierUpdatesWith503() {
        // Proves: brief 3.1: with parcelpath.courier-token empty the endpoint answers 503 courier_updates_disabled instead of
        // accepting any token (secure default: no token, no updates). A second, full web context is started for it.
        try (ConfigurableApplicationContext other = StandaloneApp.start(WebApplicationType.SERVLET,
                "parcelpath.courier-token=", "parcelpath.lab.enabled=false")) {
            HttpSupport otherHttp = new HttpSupport(StandaloneApp.restPort(other));
            String body = eventJson(uniqueEventId(), "IN_TRANSIT", "Aster Hub", null);
            Asserts.error(otherHttp.post(eventsPath("PP-000001"), body, Map.of("X-Courier-Token", "anything-at-all")), 503,
                    "courier_updates_disabled");
            Asserts.error(otherHttp.post(eventsPath("PP-000001"), body, Map.of()), 503, "courier_updates_disabled");
            // reading still works
            assertEquals(200, otherHttp.get(trackingPath("PP-000001")).status());
        }
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/TlsTest.java`

`````java
package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.HttpSupport;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.TrustManagerFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * The local TLS connector (brief 3.6, ADR-011): a throw-away self-signed certificate is generated for this run by the JDK
 * {@code keytool} (PKCS12, RSA 2048, SAN {@code dns:localhost,ip:127.0.0.1}, valid 2 days) into a temporary directory; the
 * keystore password is random, goes to keytool through {@code -storepass:file} and to the application through the Spring
 * environment, and is never printed. The pinned client trusts only the exported PEM. The HTTPS URLs use 127.0.0.1 (covered by
 * the IP SAN) because "localhost" may resolve to ::1 first while the connector listens on IPv4 loopback only.
 *
 * <p>C-05 (ALPN h2 on the additional Tomcat connector) is PREDICTED and asserted in its own test so that a failure there does
 * not hide the other results. Own context, closed after the class.
 */
@SpringBootTest(
        classes = ParcelPathMvcApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractMvcTest.P_ADDRESS,
            AbstractMvcTest.P_LAB_ON,
            AbstractMvcTest.P_TOKEN,
            AbstractMvcTest.P_GRPC_PORT,
            AbstractMvcTest.P_VIRTUAL_OFF,
            "parcelpath.tls.enabled=true",
            "parcelpath.tls.port=0"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class TlsTest extends AbstractMvcTest {

    private static Path directory;
    private static Path keystore;
    private static Path certificate;
    private static String keystorePassword;

    /**
     * Generates keystore and certificate once. Called from {@code @BeforeAll} and, because the application context may be
     * created before or after that callback depending on the extension order, also from the property supplier.
     */
    private static synchronized void prepareKeystore() {
        if (directory != null) {
            return;
        }
        try {
            Path dir = Files.createTempDirectory("parcelpath-tls-");
            String password = "pw-" + UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
            Path passwordFile = dir.resolve("pw.txt");
            Files.writeString(passwordFile, password, StandardCharsets.UTF_8);
            Path store = dir.resolve("ks.p12");
            Path pem = dir.resolve("cert.pem");

            keytool("-genkeypair", "-alias", "parcelpath", "-keyalg", "RSA", "-keysize", "2048", "-validity", "2",
                    "-dname", "CN=localhost", "-ext", "SAN=dns:localhost,ip:127.0.0.1", "-storetype", "PKCS12",
                    "-keystore", store.toString(), "-storepass:file", passwordFile.toString());
            keytool("-exportcert", "-rfc", "-alias", "parcelpath", "-keystore", store.toString(),
                    "-storepass:file", passwordFile.toString(), "-file", pem.toString());

            directory = dir;
            keystore = store;
            certificate = pem;
            keystorePassword = password;
        } catch (IOException e) {
            throw new UncheckedIOException("the test keystore could not be generated: " + e, e);
        }
    }

    /** Runs the JDK's own keytool; its output is shown only when it fails (it never contains the password). */
    private static void keytool(String... args) throws IOException {
        Path binDir = Path.of(System.getProperty("java.home"), "bin");
        Path executable = Files.exists(binDir.resolve("keytool.exe")) ? binDir.resolve("keytool.exe") : binDir.resolve("keytool");
        List<String> command = new ArrayList<>();
        command.add(executable.toString());
        command.addAll(List.of(args));
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        process.getOutputStream().close();
        try {
            if (!process.waitFor(60, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IOException("keytool did not finish within 60 s");
            }
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (process.exitValue() != 0) {
                throw new IOException("keytool " + args[0] + " failed with exit code " + process.exitValue() + ": " + output);
            }
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IOException("interrupted while waiting for keytool", e);
        }
    }

    @BeforeAll
    static void generateKeystore() {
        prepareKeystore();
    }

    @AfterAll
    static void deleteKeystore() throws IOException {
        if (directory == null) {
            return;
        }
        Files.deleteIfExists(keystore);
        Files.deleteIfExists(certificate);
        Files.deleteIfExists(directory.resolve("pw.txt"));
        Files.deleteIfExists(directory);
    }

    @DynamicPropertySource
    static void tlsProperties(DynamicPropertyRegistry registry) {
        prepareKeystore();
        registry.add("parcelpath.tls.keystore-path", () -> keystore.toString());
        registry.add("parcelpath.tls.keystore-password", () -> keystorePassword);
    }

    /** An SSLContext that trusts exactly the generated certificate and nothing else. */
    private static SSLContext pinnedContext() throws Exception {
        X509Certificate cert;
        try (InputStream in = Files.newInputStream(certificate)) {
            cert = (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(in);
        }
        KeyStore trust = KeyStore.getInstance("PKCS12");
        trust.load(null, null);
        trust.setCertificateEntry("parcelpath", cert);
        TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        factory.init(trust);
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, factory.getTrustManagers(), null);
        return context;
    }

    private HttpClient pinnedClient(HttpClient.Version version) throws Exception {
        return HttpClient.newBuilder().sslContext(pinnedContext()).version(version).connectTimeout(Duration.ofSeconds(5)).build();
    }

    private String httpsUrl(String path) {
        assertTrue(runtimeInfo.tlsPort() > 0, "the TLS connector must be bound: " + runtimeInfo.tlsPort());
        return "https://127.0.0.1:" + runtimeInfo.tlsPort() + path;
    }

    private static boolean hasCause(Throwable failure, Class<? extends Throwable> type) {
        for (Throwable t = failure; t != null; t = t.getCause()) {
            if (type.isInstance(t)) {
                return true;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return false;
    }

    @Test
    void theRuntimeReportsTheBoundTlsPort() {
        // Proves: parcelpath.tls.port=0 binds an ephemeral port that RuntimeInfo reports, different from the cleartext port.
        assertTrue(runtimeInfo.tlsPort() > 0, "tlsPort " + runtimeInfo.tlsPort());
        assertNotEquals(runtimeInfo.restPort(), runtimeInfo.tlsPort());
    }

    @Test
    void httpsTrackingAnswers200WhenTheCertificateIsPinned() throws Exception {
        // Proves: HTTPS GET tracking answers 200 with the same contract body; the client asks for HTTP/2 (C-05 is the next test).
        Response response = HttpSupport.sendWith(pinnedClient(HttpClient.Version.HTTP_2), httpsUrl("/api/v1/parcels/PP-000050/tracking"));
        assertEquals(200, response.status(), response.body());
        assertTrue(response.bodyContains("\"parcelId\":\"PP-000050\""), response.body());
    }

    @Test
    void httpsNegotiatesHttp2ThroughAlpn() throws Exception {
        // Proves: C-05 PREDICTED: the additional connector offers ALPN h2, so a client that asks for HTTP/2 gets it.
        Response response = HttpSupport.sendWith(pinnedClient(HttpClient.Version.HTTP_2), httpsUrl("/api/v1/parcels/PP-000001/tracking"));
        assertEquals(200, response.status(), response.body());
        assertEquals(HttpClient.Version.HTTP_2, response.version(), "ALPN h2 (C-05 PREDICTED)");
    }

    @Test
    void anHttp11ClientAlsoWorksOverTls() throws Exception {
        // Proves: ALPN falls back to http/1.1 for a client that asks for it, with the same answer.
        Response response = HttpSupport.sendWith(pinnedClient(HttpClient.Version.HTTP_1_1), httpsUrl("/api/v1/parcels/PP-000001/tracking"));
        assertEquals(200, response.status(), response.body());
        assertEquals(HttpClient.Version.HTTP_1_1, response.version());
    }

    @Test
    void theTlsPortServesTheSameBodyAsTheCleartextPort() throws Exception {
        // Proves: brief 3.6: the TLS connector serves the same REST routes with identical content.
        Response secure = HttpSupport.sendWith(pinnedClient(HttpClient.Version.HTTP_1_1), httpsUrl("/api/v1/parcels/PP-000050/history?limit=5"));
        Response plain = http.get("/api/v1/parcels/PP-000050/history?limit=5");
        assertEquals(200, secure.status(), secure.body());
        assertEquals(plain.body(), secure.body());
    }

    @Test
    void aClientWithTheDefaultTrustStoreRejectsTheSelfSignedCertificate() {
        // Proves: known defect 6 / ADR-011: the certificate is trusted only when the PEM is passed explicitly; the JVM's
        // default trust store fails the handshake with an SSLException somewhere in the cause chain.
        HttpClient defaultClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        IOException failure = assertThrows(IOException.class,
                () -> HttpSupport.sendWith(defaultClient, httpsUrl("/api/v1/parcels/PP-000001/tracking")));
        assertTrue(hasCause(failure, SSLException.class), "an SSLException is expected in the cause chain: " + failure);
    }

    @Test
    void plainHttpToTheTlsPortDoesNotSucceed() throws Exception {
        // Proves: cleartext HTTP to the TLS port is not served: an IOException (connection closed) or a non-200 answer.
        HttpClient client = HttpSupport.newClient(HttpClient.Version.HTTP_1_1);
        String url = "http://127.0.0.1:" + runtimeInfo.tlsPort() + "/api/v1/parcels/PP-000001/tracking";
        try {
            Response response = HttpSupport.sendWith(client, url);
            assertNotEquals(200, response.status(), "cleartext must not be served on the TLS port: " + response.body());
        } catch (IOException expected) {
            // closed or reset by the TLS endpoint: the expected outcome
        }
    }

    @Test
    void aTls11ClientFailsTheHandshake() throws Exception {
        // Proves: the connector speaks TLS 1.3 and 1.2 only. A client restricted to TLSv1.1 cannot connect: it fails either
        // inside the JDK (TLS 1.1 is disabled in current JDKs: no appropriate protocol) or in the handshake with the server;
        // both are IOExceptions (SSLHandshakeException is one).
        SSLParameters parameters = new SSLParameters();
        parameters.setProtocols(new String[] {"TLSv1.1"});
        HttpClient client = HttpClient.newBuilder().sslContext(pinnedContext()).sslParameters(parameters)
                .connectTimeout(Duration.ofSeconds(5)).build();
        assertThrows(IOException.class, () -> HttpSupport.sendWith(client, httpsUrl("/api/v1/parcels/PP-000001/tracking")));
    }

    @Test
    void aTls12OnlyClientIsAccepted() throws Exception {
        // Proves: TLS 1.2 is still offered (brief 3.6: TLS 1.3 and 1.2).
        SSLParameters parameters = new SSLParameters();
        parameters.setProtocols(new String[] {"TLSv1.2"});
        HttpClient client = HttpClient.newBuilder().sslContext(pinnedContext()).sslParameters(parameters)
                .version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(5)).build();
        Response response = HttpSupport.sendWith(client, httpsUrl("/api/v1/parcels/PP-000001/tracking"));
        assertEquals(200, response.status(), response.body());
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/UnboundedBaselineTest.java`

`````java
package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import com.senior.parcelpath.mvc.support.StandaloneApp;
import com.senior.parcelpath.mvc.support.Waits;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.annotation.DirtiesContext;

/**
 * The flawed baseline of brief 3.4 (lab only): with {@code parcelpath.lab.unbounded-courier=true} the ETA call waits for the
 * courier without any timeout, so a 100 ms deadline is ignored (the contrast to EtaTimeoutTest), and the startup check refuses
 * the option when lab mode is off. Own context, closed after the class.
 */
@SpringBootTest(
        classes = ParcelPathMvcApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractMvcTest.P_ADDRESS,
            AbstractMvcTest.P_LAB_ON,
            AbstractMvcTest.P_TOKEN,
            AbstractMvcTest.P_GRPC_PORT,
            AbstractMvcTest.P_VIRTUAL_OFF,
            "parcelpath.lab.unbounded-courier=true"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class UnboundedBaselineTest extends AbstractMvcTest {

    /** The first IllegalStateException in the cause chain (Spring wraps the failure of a bean or runner). */
    private static IllegalStateException illegalState(Throwable failure) {
        for (Throwable t = failure; t != null; t = t.getCause()) {
            if (t instanceof IllegalStateException e && e.getMessage() != null) {
                String message = e.getMessage().toLowerCase(Locale.ROOT);
                if (message.contains("lab") || message.contains("unbounded")) {
                    return e;
                }
            }
            if (t.getCause() == t) {
                break;
            }
        }
        throw new AssertionError("no IllegalStateException about lab mode or the unbounded courier in the cause chain of "
                + failure, failure);
    }

    @Test
    void theUnboundedBaselineIgnoresTheDeadline() {
        // Proves: S04-05 baseline: courier delay 700 ms, X-Deadline-Ms 100: the answer is 200 and arrives only after the
        // courier did (at least 600 ms), where the bounded default gives 504 after about 100 ms.
        FAKE.delayMs(700);
        long start = System.nanoTime();
        Response response = eta("PP-000050", "100");
        long elapsed = Waits.elapsedMs(start);
        assertEquals(200, response.status(), response.body());
        assertTrue(elapsed >= 600, "the unbounded call must wait for the courier, took " + elapsed + " ms");
        assertEquals(35, Json.num(Json.tree(response.body()), "etaMinutes"));
    }

    @Test
    void theLabStatsReportTheUnboundedChoice() {
        // Proves: runtime.unboundedCourier is true in the effective runtime settings (so a lab run is never mistaken for a safe one).
        assertEquals(true, labStats().path("runtime").path("unboundedCourier").booleanValue());
        assertEquals("true", flatStats().get("runtime.unboundedCourier"));
    }

    @Test
    void theUnboundedBaselineIsRefusedWhileLabModeIsOff() {
        // Proves: brief 3.4: parcelpath.lab.unbounded-courier=true without parcelpath.lab.enabled=true stops the startup with
        // an IllegalStateException (StartupChecks). Plain JUnit test: a web-less second context, command-line arguments
        // (highest precedence; the builder's properties() would only be defaults and never reach the check).
        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> StandaloneApp.start(WebApplicationType.NONE, "parcelpath.lab.enabled=false",
                        "parcelpath.lab.unbounded-courier=true").close());
        assertTrue(illegalState(failure) != null);
    }

    @Test
    void theSameOptionStartsWhenLabModeIsOn() {
        // Proves: the refusal is about lab mode only: with parcelpath.lab.enabled=true the option is accepted and effective.
        try (ConfigurableApplicationContext started = StandaloneApp.start(WebApplicationType.NONE,
                "parcelpath.lab.enabled=true", "parcelpath.lab.unbounded-courier=true")) {
            assertTrue(started.isActive(), "the lab-mode context must start");
            assertEquals("true", started.getEnvironment().getProperty("parcelpath.lab.unbounded-courier"));
        }
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/ValidationTest.java`

`````java
package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.Asserts;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * Every invalid input of the read endpoints (brief 3.1): parcel id (including look-alikes a sloppy regular expression would
 * accept), limit, cursor, status filter and the deadline header. Every rejection is the uniform error body with the exact
 * status and code, and a rejected ETA request never reaches the courier. Shared application context.
 */
@Timeout(120)
class ValidationTest extends AbstractMvcTest {

    /** Ids that are plainly not {@code ^PP-[0-9]{6}$}. */
    private static final List<String> BAD_IDS = List.of("PP-00001", "PP-0000001", "pp-000001", "XX-000001", "PP-00000A",
            "PP_000001", "PP--00001", "P-000001", "PP-000001x", "xPP-000001");

    /** Look-alikes: trailing space, leading space, trailing newline (what '$' accepts), Arabic-Indic digits (what \d accepts). */
    private static final List<String> LOOK_ALIKE_IDS = List.of("PP-000001%20", "%20PP-000001", "PP-000001%0A",
            "PP-" + "%D9%A0".repeat(6));

    private static String base64Url(String text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void anInvalidParcelIdIs400OnEveryParcelEndpoint() {
        // Proves: invalid_parcel_id 400 (before any 404) for tracking, history and eta, for plain bad ids.
        for (String id : BAD_IDS) {
            for (String path : List.of(trackingPath(id), historyPath(id), etaPath(id))) {
                Asserts.error(http.get(path), 400, "invalid_parcel_id");
            }
        }
        assertEquals(0, FAKE.requests(), "an invalid id never reaches the courier");
    }

    @Test
    void lookAlikeParcelIdsAreRejectedToo() {
        // Proves: the id check is an exact match: trailing newline, spaces and non-ASCII digits are 400, never 200 or 404.
        for (String id : LOOK_ALIKE_IDS) {
            for (String path : List.of(trackingPath(id), historyPath(id), etaPath(id))) {
                Response response = http.get(path);
                assertEquals(400, response.status(), path + " -> " + response.body());
            }
        }
        assertEquals(0, FAKE.requests(), "an invalid id never reaches the courier");
    }

    @Test
    void aWellFormedUnknownParcelIs404() {
        // Proves: parcel_not_found 404 for ids of the right format outside the fixture, on every parcel endpoint.
        for (String id : List.of("PP-000101", "PP-000000", "PP-999999")) {
            for (String path : List.of(trackingPath(id), historyPath(id), etaPath(id))) {
                Asserts.error(http.get(path), 404, "parcel_not_found");
            }
        }
        assertEquals(0, FAKE.requests(), "an unknown parcel never reaches the courier");
    }

    @Test
    void anInvalidLimitIs400OnHistoryAndList() {
        // Proves: invalid_limit for 0, 101, text, negative, a fraction and a number beyond int.
        for (String limit : List.of("0", "101", "abc", "-1", "1.5", "2147483648")) {
            Asserts.error(http.get(historyPath("PP-000050") + "?limit=" + limit), 400, "invalid_limit");
            Asserts.error(http.get("/api/v1/parcels?limit=" + limit), 400, "invalid_limit");
        }
    }

    @Test
    void theLimitBoundariesOneAndOneHundredAreAccepted() {
        // Proves: limit 1 and limit 100 are the inclusive bounds; the effective limit is echoed.
        JsonNode one = Json.tree(http.get(historyPath("PP-000050") + "?limit=1").body());
        assertEquals(1, one.path("items").size());
        assertEquals(1, Json.num(one, "limit"));
        JsonNode hundred = Json.tree(http.get(historyPath("PP-000050") + "?limit=100").body());
        assertEquals(45, hundred.path("items").size());
        assertEquals(100, Json.num(hundred, "limit"));
        assertEquals(1, Json.tree(http.get("/api/v1/parcels?limit=1").body()).path("items").size());
        assertEquals(100, Json.tree(http.get("/api/v1/parcels?limit=100").body()).path("items").size());
    }

    @Test
    void anInvalidHistoryCursorIs400() {
        // Proves: invalid_cursor for garbage, a wrong prefix, a non-numeric, zero or negative seq, and a list cursor.
        String listCursor = Json.str(Json.tree(http.get("/api/v1/parcels?limit=5").body()), "nextCursor");
        for (String cursor : List.of("garbage", "!!!", base64Url("h1:abc"), base64Url("h1:0"), base64Url("h1:-3"),
                base64Url("h1:"), base64Url("x1:5"), base64Url("l1:PP-000001"), listCursor)) {
            Asserts.error(http.get(historyPath("PP-000050") + "?cursor=" + cursor), 400, "invalid_cursor");
        }
    }

    @Test
    void anInvalidListCursorIs400() {
        // Proves: invalid_cursor for garbage, a wrong prefix and a history cursor used on the list.
        String historyCursor = Json.str(Json.tree(http.get(historyPath("PP-000050") + "?limit=5").body()), "nextCursor");
        for (String cursor : List.of("garbage", "!!!", base64Url("h1:5"), base64Url("zz"), base64Url("l1"), historyCursor)) {
            Asserts.error(http.get("/api/v1/parcels?cursor=" + cursor), 400, "invalid_cursor");
        }
    }

    @Test
    void anInvalidStatusFilterIs400() {
        // Proves: invalid_status for unknown names, wrong case, a hyphen and a trailing space (exact upper-case names only).
        for (String status : List.of("LOST", "in_transit", "In_Transit", "IN-TRANSIT", "CREATED%20", "1")) {
            Asserts.error(http.get("/api/v1/parcels?status=" + status), 400, "invalid_status");
        }
    }

    @Test
    void anInvalidDeadlineHeaderIs400AndNeverCallsTheCourier() {
        // Proves: invalid_deadline for 0, above 5000, text, negative, a fraction, an exponent and a huge number.
        for (String value : List.of("0", "5001", "abc", "-1", "1.5", "1e3", "99999999999")) {
            Asserts.error(eta("PP-000050", value), 400, "invalid_deadline");
        }
        assertEquals(0, FAKE.requests(), "a rejected deadline never reaches the courier");
    }

    @Test
    void theDeadlineUpperBoundOf5000IsAccepted() {
        // Proves: 5000 is the inclusive maximum of X-Deadline-Ms (the courier answers at once, so the call is 200).
        Response response = eta("PP-000050", "5000");
        assertEquals(200, response.status(), response.body());
        assertEquals(1, FAKE.requests());
    }

    @Test
    void validationErrorsOfAllKindsUseTheSameBodyShape() {
        // Proves: brief 3.1 error body {status, error, message} with a request id, for one example of every read-side code.
        Asserts.error(http.get(trackingPath("PP-1")), 400, "invalid_parcel_id");
        Asserts.error(http.get(historyPath("PP-000001") + "?limit=0"), 400, "invalid_limit");
        Asserts.error(http.get(historyPath("PP-000001") + "?cursor=garbage"), 400, "invalid_cursor");
        Asserts.error(http.get("/api/v1/parcels?status=LOST"), 400, "invalid_status");
        Asserts.error(http.get(etaPath("PP-000001"), Map.of("X-Deadline-Ms", "0")), 400, "invalid_deadline");
        Asserts.error(http.get(trackingPath("PP-000101")), 404, "parcel_not_found");
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/VirtualThreadModeTest.java`

`````java
package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.Json;
import com.senior.parcelpath.mvc.support.Waits;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import tools.jackson.databind.JsonNode;

/**
 * Spring MVC on virtual threads ({@code spring.threads.virtual.enabled=true}, brief 1 runtime mode {@code mvc-virtual}). Whether
 * the property really switches the Tomcat executor to virtual threads is UNVERIFIED (check C-08); the tests that depend on it
 * say so. Own context, closed after the class.
 */
@SpringBootTest(
        classes = ParcelPathMvcApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractMvcTest.P_ADDRESS,
            AbstractMvcTest.P_LAB_ON,
            AbstractMvcTest.P_TOKEN,
            AbstractMvcTest.P_GRPC_PORT,
            "spring.threads.virtual.enabled=true"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class VirtualThreadModeTest extends AbstractMvcTest {

    @Test
    void theStatsReportTheVirtualMode() {
        // Proves: runtime.mode is mvc-virtual and runtime.virtualThreads is true; RuntimeInfo agrees.
        JsonNode runtime = labStats().path("runtime");
        assertEquals("mvc-virtual", Json.str(runtime, "mode"));
        assertEquals(true, runtime.path("virtualThreads").booleanValue());
        assertEquals("mvc-virtual", runtimeInfo.mode());
        assertTrue(runtimeInfo.virtualThreads());
        assertEquals("true", flatStats().get("runtime.virtualThreads"));
    }

    @Test
    void handlerThreadsAreVirtualAfterTwentyRequests() {
        // Proves: C-08 UNVERIFIED: after 20 requests at least one distinct handler thread was virtual.
        for (int i = 0; i < 20; i++) {
            assertEquals(200, http.get(trackingPath("PP-000050")).status(), "request " + i);
        }
        Waits.until(Duration.ofSeconds(3), () -> flatInt("threads.distinctHandlerThreads") >= 1, () -> flatStats().toString());
        int virtual = flatInt("threads.virtualHandlerThreads");
        assertTrue(virtual >= 1, "virtualHandlerThreads = " + virtual + " (C-08 UNVERIFIED): " + flatStats());
    }

    @Test
    void theEtaCallWorksOnVirtualThreads() {
        // Proves: the blocking courier call is unchanged in behaviour on virtual threads: 200 with the formula minutes.
        assertEquals(200, eta("PP-000050", null).status());
        assertEquals(35, Json.num(Json.tree(eta("PP-000050", null).body()), "etaMinutes"));
        // The counter is written by the thread that completes the courier future, just after the handler was released.
        Waits.until(Duration.ofSeconds(3), () -> flatInt("courier.ok") == 2, () -> flatStats().toString());
        assertEquals(2, flatInt("courier.ok"));
    }

    @Test
    void aSlowEtaStillHonoursTheDeadlineOnVirtualThreads() {
        // Proves: virtual threads change the cost of waiting, not the budget: delay 1500 ms, deadline 300 ms is 504 in time.
        FAKE.delayMs(1500);
        long start = System.nanoTime();
        assertEquals(504, eta("PP-000050", "300").status());
        long elapsed = Waits.elapsedMs(start);
        assertTrue(elapsed < 900, "the 504 must arrive within the budget, took " + elapsed + " ms");
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/support/AbstractMvcTest.java`

`````java
package com.senior.parcelpath.mvc.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.core.service.TrackingService;
import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc;
import com.senior.parcelpath.mvc.ParcelPathMvcApplication;
import com.senior.parcelpath.mvc.config.RuntimeInfo;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.StatusRuntimeException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;

/**
 * Common base of every Spring test of tracking-mvc.
 *
 * <p>The {@code @SpringBootTest} here (lab mode on, platform threads, gRPC on an ephemeral port, the courier token of the
 * tests) is the shared default: subclasses that do not declare their own annotation reuse ONE cached application context.
 * A class that needs other properties declares its own {@code @SpringBootTest} listing the {@code P_*} constants it keeps and
 * is marked {@code @DirtiesContext(AFTER_CLASS)}. The courier base URL is not a constant: it is the ephemeral port of the
 * {@link #FAKE} courier, published through {@code @DynamicPropertySource} (a dynamic property wins over the annotation
 * properties, so a class must not try to override {@code parcelpath.courier.base-url} that way; it starts a
 * {@link StandaloneApp} instead).
 *
 * <p>Each test starts from a known state: the {@code trackingService} bean is reset, the lab statistics are reset through
 * {@code POST /lab/stats/reset} (only when {@link #labEnabled()}), and the fake courier is idle with zeroed counters, delay 0
 * and mode OK. Classes run one after another (Surefire default, no parallel execution): the contexts share the fake courier.
 */
@SpringBootTest(
        classes = ParcelPathMvcApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractMvcTest.P_ADDRESS,
            AbstractMvcTest.P_LAB_ON,
            AbstractMvcTest.P_TOKEN,
            AbstractMvcTest.P_GRPC_PORT,
            AbstractMvcTest.P_VIRTUAL_OFF
        })
public abstract class AbstractMvcTest {

    /** The courier token of the tests. It is a test constant, not a secret of the project. */
    public static final String COURIER_TOKEN = "test-courier-token-0001";

    public static final String P_ADDRESS = "server.address=127.0.0.1";
    public static final String P_LAB_ON = "parcelpath.lab.enabled=true";
    public static final String P_LAB_OFF = "parcelpath.lab.enabled=false";
    public static final String P_TOKEN = "parcelpath.courier-token=" + COURIER_TOKEN;
    public static final String P_GRPC_PORT = "parcelpath.grpc.port=0";
    public static final String P_VIRTUAL_OFF = "spring.threads.virtual.enabled=false";

    /** Metadata key of the REST error code on a failed gRPC call (brief 3.2). */
    public static final Metadata.Key<String> ERROR_CODE =
            Metadata.Key.of("error-code", Metadata.ASCII_STRING_MARSHALLER);

    /** The courier of every context of this JVM, started once on an ephemeral port. */
    protected static final FakeCourier FAKE = FakeCourier.start();

    @Autowired
    protected RuntimeInfo runtimeInfo;

    @Autowired
    protected TrackingService trackingService;

    protected HttpSupport http;

    private final List<ManagedChannel> channels = new ArrayList<>();

    @DynamicPropertySource
    static void courier(DynamicPropertyRegistry registry) {
        registry.add("parcelpath.courier.base-url", FAKE::baseUrl);
    }

    @BeforeEach
    protected void resetSharedState() {
        http = new HttpSupport(runtimeInfo.restPort());
        // A call that the application cancelled keeps sleeping in the fake until its delay is over; wait for it so that its
        // late abort is not counted into the next test.
        FAKE.awaitIdle(Duration.ofSeconds(10));
        trackingService.reset();
        FAKE.reset();
        if (labEnabled()) {
            Response reset = http.post("/lab/stats/reset", null, Map.of());
            assertEquals(200, reset.status(), "the stats reset before each test must work: " + reset.body());
        }
    }

    @AfterEach
    protected void closeChannels() {
        for (ManagedChannel channel : channels) {
            channel.shutdownNow();
            try {
                channel.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        channels.clear();
    }

    /** False in a context without lab endpoints (then the statistics are not reset). */
    protected boolean labEnabled() {
        return true;
    }

    // ------------------------------------------------------------------ REST helpers

    protected static String trackingPath(String parcelId) {
        return "/api/v1/parcels/" + parcelId + "/tracking";
    }

    protected static String historyPath(String parcelId) {
        return "/api/v1/parcels/" + parcelId + "/history";
    }

    protected static String eventsPath(String parcelId) {
        return "/api/v1/parcels/" + parcelId + "/events";
    }

    protected static String etaPath(String parcelId) {
        return "/api/v1/parcels/" + parcelId + "/eta";
    }

    /** GET eta with an optional X-Deadline-Ms header. */
    protected final Response eta(String parcelId, String deadlineMsOrNull) {
        Map<String, String> headers = deadlineMsOrNull == null ? Map.of() : Map.of("X-Deadline-Ms", deadlineMsOrNull);
        return http.get(etaPath(parcelId), headers);
    }

    /** POST a courier event with the valid test token. */
    protected final Response postEvent(String parcelId, String jsonBody) {
        return http.post(eventsPath(parcelId), jsonBody, Map.of("X-Courier-Token", COURIER_TOKEN));
    }

    /** The JSON body of an event; a null {@code note} leaves the property out. Arguments must not need JSON escaping. */
    protected static String eventJson(String eventId, String status, String location, String note) {
        StringBuilder json = new StringBuilder("{\"eventId\":\"").append(eventId)
                .append("\",\"status\":\"").append(status)
                .append("\",\"location\":\"").append(location).append('"');
        if (note != null) {
            json.append(",\"note\":\"").append(note).append('"');
        }
        return json.append('}').toString();
    }

    /** A fresh valid event id (40 characters of [A-Za-z0-9-]). */
    protected static String uniqueEventId() {
        return "evt-" + UUID.randomUUID();
    }

    /** GET tracking, asserting 200, parsed. */
    protected final JsonNode tracking(String parcelId) {
        Response response = http.get(trackingPath(parcelId));
        assertEquals(200, response.status(), "GET " + trackingPath(parcelId) + " -> " + response.body());
        return Json.tree(response.body());
    }

    // ------------------------------------------------------------------ lab statistics helpers

    /** GET /lab/stats?format=flat as a path-to-value map (values as text, a null value is the empty string). */
    protected final Map<String, String> flatStats() {
        Response response = http.get("/lab/stats?format=flat");
        assertEquals(200, response.status(), "GET /lab/stats?format=flat -> " + response.body());
        Map<String, String> map = new LinkedHashMap<>();
        for (String line : response.body().split("\\R")) {
            if (line.isBlank()) {
                continue;
            }
            int eq = line.indexOf('=');
            assertTrue(eq > 0, "a flat line must be path=value: '" + line + "'");
            map.put(line.substring(0, eq), line.substring(eq + 1));
        }
        return map;
    }

    /** One integer of the flat statistics; 0 when the key is absent or empty (a counter that never occurred). */
    protected final int flatInt(String key) {
        String value = flatStats().get(key);
        return value == null || value.isBlank() ? 0 : Integer.parseInt(value.trim());
    }

    /** GET /lab/stats parsed. */
    protected final JsonNode labStats() {
        Response response = http.get("/lab/stats");
        assertEquals(200, response.status(), "GET /lab/stats -> " + response.body());
        return Json.tree(response.body());
    }

    // ------------------------------------------------------------------ gRPC helpers

    /** A new plaintext channel to the real gRPC port of the context; closed after the test. */
    protected final ManagedChannel channel() {
        int grpcPort = runtimeInfo.grpcPort();
        assertTrue(grpcPort > 0, "the gRPC server must be running (parcelpath.grpc.port=0 binds an ephemeral port): " + grpcPort);
        ManagedChannel channel = ManagedChannelBuilder.forAddress("127.0.0.1", grpcPort).usePlaintext().build();
        channels.add(channel);
        return channel;
    }

    protected final ParcelTrackingGrpc.ParcelTrackingBlockingStub blockingStub() {
        return ParcelTrackingGrpc.newBlockingStub(channel());
    }

    protected final ParcelTrackingGrpc.ParcelTrackingStub asyncStub() {
        return ParcelTrackingGrpc.newStub(channel());
    }

    /** The {@code error-code} trailer of a failed call, or null. */
    protected static String errorCode(StatusRuntimeException failure) {
        Metadata trailers = failure.getTrailers();
        return trailers == null ? null : trailers.get(ERROR_CODE);
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/support/Asserts.java`

`````java
package com.senior.parcelpath.mvc.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import java.util.List;
import tools.jackson.databind.JsonNode;

/** Assertions shared by the test classes. */
public final class Asserts {

    /** Text fragments that must never appear in an error body (class names, stack traces, SQL). */
    public static final List<String> INTERNALS = List.of("org.", "java.", "Exception", "\tat ", "SQL", "stackTrace");

    private Asserts() {
    }

    /**
     * Asserts the uniform error body of brief 3.1: HTTP status, JSON properties {@code status}, {@code error} and
     * {@code message} in this order, a request id header and no internals.
     */
    public static void error(Response response, int status, String code) {
        assertEquals(status, response.status(), "HTTP status, body: " + response.body());
        JsonNode body = Json.tree(response.body());
        assertEquals(status, Json.num(body, "status"), "body.status: " + response.body());
        assertEquals(code, Json.str(body, "error"), "body.error: " + response.body());
        String message = Json.str(body, "message");
        assertNotNull(message, "body.message missing: " + response.body());
        assertFalse(message.isBlank(), "body.message must not be blank: " + response.body());
        assertTrue(response.body().startsWith("{\"status\":" + status + ",\"error\":\"" + code + "\",\"message\":\""),
                "property order of the error body: " + response.body());
        assertNotNull(response.header("X-Request-Id"), "every response carries X-Request-Id");
        noInternals(response);
    }

    /** Asserts that none of {@link #INTERNALS} occurs in the body. */
    public static void noInternals(Response response) {
        for (String forbidden : INTERNALS) {
            assertFalse(response.body().contains(forbidden), "body leaks '" + forbidden + "': " + response.body());
        }
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/support/FakeCourier.java`

`````java
package com.senior.parcelpath.mvc.support;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The courier-planning service of the tests: a JDK {@link HttpServer} on 127.0.0.1 and an ephemeral port that answers
 * {@code GET /courier/{id}/eta?parcel=PP-000050} with the JSON of brief 3.3. The delay and the failure mode can be changed at
 * any time; the counters tell the tests what the application did to it.
 *
 * <p>{@code aborted} counts responses whose write raised an {@link IOException}, that is requests whose client had gone away
 * (check C-11). A kernel accepts the FIRST write to a socket whose peer has already closed it (the reset only comes back
 * afterwards), so the response is written in several small flushed chunks with a short pause in between: the second chunk
 * then fails reliably and an abort is not mistaken for a normal completion. The pause costs a normal request about 30 ms.
 *
 * <p>Every request runs on its own virtual thread, so a long delay never exhausts the fake.
 */
public final class FakeCourier {

    /** What the fake answers with. */
    public enum Mode {
        /** 200 and the JSON of brief 3.3. */
        OK,
        /** 500 with an error body (the application must answer 502 courier_unavailable). */
        HTTP_500,
        /** 200 with a body that is not JSON. */
        GARBAGE,
        /** 200 with valid JSON of the wrong shape (no etaMinutes). */
        WRONG_SHAPE
    }

    private final HttpServer server;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final int port;

    private volatile long delayMs;
    private volatile Mode mode = Mode.OK;
    private volatile String lastRequestId;
    private volatile long lastDeadlineHeaderMs = -1;

    private final AtomicInteger requests = new AtomicInteger();
    private final AtomicInteger completed = new AtomicInteger();
    private final AtomicInteger aborted = new AtomicInteger();
    private final AtomicInteger inFlight = new AtomicInteger();

    /** Starts a fake on an ephemeral loopback port; it is stopped by a JVM shutdown hook. */
    public static FakeCourier start() {
        try {
            FakeCourier fake = new FakeCourier();
            Runtime.getRuntime().addShutdownHook(new Thread(fake::stop, "fake-courier-shutdown"));
            return fake;
        } catch (IOException e) {
            throw new UncheckedIOException("the fake courier could not start: " + e, e);
        }
    }

    private FakeCourier() throws IOException {
        InetAddress loopback = InetAddress.getByAddress(new byte[] {127, 0, 0, 1});
        this.server = HttpServer.create(new InetSocketAddress(loopback, 0), 0);
        this.port = server.getAddress().getPort();
        server.createContext("/courier/", this::handle);
        server.setExecutor(executor);
        server.start();
    }

    /** {@code etaMinutes = 15 + (parcelIndex * 7) % 165} (brief 3.3) for a parcel id such as PP-000050. */
    public static int expectedEtaMinutes(String parcelId) {
        int index = Integer.parseInt(parcelId.substring(3));
        return 15 + (index * 7) % 165;
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    public int port() {
        return port;
    }

    public void delayMs(long value) {
        this.delayMs = value;
    }

    public void mode(Mode value) {
        this.mode = value;
    }

    public int requests() {
        return requests.get();
    }

    public int completed() {
        return completed.get();
    }

    public int aborted() {
        return aborted.get();
    }

    public int inFlight() {
        return inFlight.get();
    }

    /** The X-Request-Id header of the latest request, or null. */
    public String lastRequestId() {
        return lastRequestId;
    }

    /** The X-Deadline-Ms header of the latest request, or -1 when it was absent or not a number. */
    public long lastDeadlineHeaderMs() {
        return lastDeadlineHeaderMs;
    }

    /** Zeroes the counters and restores delay 0 and mode OK. Call it only when {@link #inFlight()} is 0. */
    public void reset() {
        delayMs = 0;
        mode = Mode.OK;
        lastRequestId = null;
        lastDeadlineHeaderMs = -1;
        requests.set(0);
        completed.set(0);
        aborted.set(0);
    }

    /**
     * Waits (bounded) until no request is being served. A request that the application cancelled keeps sleeping in the fake
     * until its delay is over; its abort is counted only then, so the counters must not be reset before that moment.
     */
    public void awaitIdle(Duration limit) {
        Waits.until(limit, () -> inFlight.get() == 0, () -> "the fake courier still serves " + inFlight.get() + " request(s)");
    }

    public void stop() {
        server.stop(0);
        executor.shutdownNow();
    }

    private void handle(HttpExchange exchange) throws IOException {
        requests.incrementAndGet();
        inFlight.incrementAndGet();
        try {
            lastRequestId = exchange.getRequestHeaders().getFirst("X-Request-Id");
            lastDeadlineHeaderMs = parseLong(exchange.getRequestHeaders().getFirst("X-Deadline-Ms"));

            String[] parts = exchange.getRequestURI().getPath().split("/");
            String parcel = queryParam(exchange.getRequestURI().getRawQuery(), "parcel");
            boolean wellFormed = "GET".equals(exchange.getRequestMethod())
                    && parts.length == 4
                    && "eta".equals(parts[3])
                    && parts[2].matches("CR-[0-9]{2}")
                    && parcel != null
                    && parcel.matches("PP-[0-9]{6}");
            if (!wellFormed) {
                write(exchange, 400, "{\"status\":400,\"error\":\"invalid_request\",\"message\":\"bad request\"}");
                return;
            }

            long wait = delayMs;
            if (wait > 0) {
                try {
                    // The delay IS the behaviour of a slow downstream; it is not a synchronisation sleep.
                    Thread.sleep(wait);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }

            switch (mode) {
                case HTTP_500 -> write(exchange, 500,
                        "{\"status\":500,\"error\":\"internal_error\",\"message\":\"simulated failure\"}");
                case GARBAGE -> write(exchange, 200, "<html>this is not json</html>");
                case WRONG_SHAPE -> write(exchange, 200, "{\"courierId\":\"" + parts[2] + "\",\"unexpected\":true}");
                case OK -> write(exchange, 200, "{\"courierId\":\"" + parts[2] + "\",\"parcelId\":\"" + parcel
                        + "\",\"etaMinutes\":" + expectedEtaMinutes(parcel) + "}");
                default -> throw new IllegalStateException("unknown mode " + mode);
            }
        } finally {
            inFlight.decrementAndGet();
            exchange.close();
        }
    }

    /** Writes the answer in four flushed chunks; an IOException means the client was gone (aborted), else completed. */
    private void write(HttpExchange exchange, int status, String body) {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        try {
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            OutputStream out = exchange.getResponseBody();
            int chunk = Math.max(1, bytes.length / 4);
            for (int offset = 0; offset < bytes.length; offset += chunk) {
                out.write(bytes, offset, Math.min(chunk, bytes.length - offset));
                out.flush();
                if (offset + chunk < bytes.length) {
                    // Gives the kernel time to deliver a reset from a vanished peer before the next chunk is written.
                    Thread.sleep(10);
                }
            }
            out.close();
            completed.incrementAndGet();
        } catch (IOException e) {
            aborted.incrementAndGet();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static long parseLong(String value) {
        if (value == null) {
            return -1;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String queryParam(String rawQuery, String name) {
        if (rawQuery == null) {
            return null;
        }
        for (String pair : rawQuery.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && pair.substring(0, eq).equals(name)) {
                return pair.substring(eq + 1);
            }
        }
        return null;
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/support/HttpSupport.java`

`````java
package com.senior.parcelpath.mvc.support;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Minimal blocking HTTP client for the tests (java.net.http, loopback only, every call has a timeout). The checked exceptions
 * of {@link HttpClient} are converted to unchecked ones so the helper can be used inside lambdas; the static
 * {@link #sendWith} keeps them for tests that assert on connection failures.
 */
public final class HttpSupport {

    /** Status, body, headers and negotiated protocol version of one response. */
    public record Response(int status, String body, Map<String, List<String>> headers, HttpClient.Version version) {

        /** First value of a header (case-insensitive name) or null. */
        public String header(String name) {
            for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(name) && !entry.getValue().isEmpty()) {
                    return entry.getValue().get(0);
                }
            }
            return null;
        }

        public boolean bodyContains(String fragment) {
            return body.contains(fragment);
        }
    }

    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient client;
    private final String base;
    private final Duration timeout;

    /** HTTP/1.1 client against {@code http://127.0.0.1:port}. */
    public HttpSupport(int port) {
        this("http://127.0.0.1:" + port, newClient(HttpClient.Version.HTTP_1_1), DEFAULT_TIMEOUT);
    }

    public HttpSupport(String baseUrl, HttpClient client, Duration timeout) {
        this.base = baseUrl;
        this.client = client;
        this.timeout = timeout;
    }

    /** A client with a connect timeout and the given preferred protocol version. */
    public static HttpClient newClient(HttpClient.Version version) {
        return HttpClient.newBuilder().version(version).connectTimeout(Duration.ofSeconds(5)).build();
    }

    public Response get(String path) {
        return send("GET", path, null, Map.of());
    }

    public Response get(String path, Map<String, String> headers) {
        return send("GET", path, null, headers);
    }

    public Response post(String path, String body, Map<String, String> headers) {
        return send("POST", path, body, headers);
    }

    /**
     * Sends any method; a non-null body is sent as {@code application/json} unless the caller passes its own
     * {@code Content-Type} (caller headers replace the default).
     */
    public Response send(String method, String path, String body, Map<String, String> headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(timeout);
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(body));
            builder.setHeader("Content-Type", "application/json");
        }
        headers.forEach(builder::setHeader);
        try {
            return toResponse(client.send(builder.build(), HttpResponse.BodyHandlers.ofString()));
        } catch (IOException e) {
            throw new UncheckedIOException(method + " " + path + " failed: " + e, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(method + " " + path + " was interrupted", e);
        }
    }

    /** One GET with an arbitrary client and absolute URL; connection and TLS failures stay checked exceptions. */
    public static Response sendWith(HttpClient client, String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(DEFAULT_TIMEOUT).GET().build();
        return toResponse(client.send(request, HttpResponse.BodyHandlers.ofString()));
    }

    private static Response toResponse(HttpResponse<String> response) {
        return new Response(response.statusCode(), response.body(), response.headers().map(), response.version());
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/support/Json.java`

`````java
package com.senior.parcelpath.mvc.support;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Jackson 3 helpers for the tests ({@code tools.jackson.*}; the mapper is immutable and thread safe). Text is read with
 * {@code convertValue(node, String.class)} so the tests do not depend on the accessor names that changed between Jackson 2
 * and 3 ({@code asText} / {@code asString}).
 */
public final class Json {

    public static final JsonMapper MAPPER = JsonMapper.builder().build();

    private Json() {
    }

    /** Parses a JSON document; a parse failure is an unchecked JacksonException. */
    public static JsonNode tree(String json) {
        return MAPPER.readTree(json);
    }

    /** The string value of a node, or null for a JSON null or a missing node. */
    public static String text(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        return MAPPER.convertValue(node, String.class);
    }

    /** The string value of a property of an object node, or null. */
    public static String str(JsonNode node, String property) {
        return text(node.path(property));
    }

    /** The int value of a property of an object node (0 when absent). */
    public static int num(JsonNode node, String property) {
        return node.path(property).intValue();
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/support/RawHttp.java`

`````java
package com.senior.parcelpath.mvc.support;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Raw {@link Socket} access for what {@code java.net.http} refuses to do: no Content-Length, chunked request bodies, the
 * restricted {@code Connection: close} header and closing a connection on purpose. Loopback only, every call is bounded.
 */
public final class RawHttp {

    private RawHttp() {
    }

    /** A GET request with {@code Connection: close} and the given extra header lines (each without CRLF). */
    public static String getRequest(int port, String path, String... extraHeaderLines) {
        StringBuilder request = new StringBuilder()
                .append("GET ").append(path).append(" HTTP/1.1\r\n")
                .append("Host: 127.0.0.1:").append(port).append("\r\n")
                .append("Connection: close\r\n");
        for (String line : extraHeaderLines) {
            request.append(line).append("\r\n");
        }
        return request.append("\r\n").toString();
    }

    /**
     * Sends {@code request} (ISO-8859-1) and reads until the server closes the connection or {@code readTimeout} passes
     * without data. A reset after some data was received returns the data that arrived.
     */
    public static String roundTrip(int port, String request, Duration readTimeout) throws IOException {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 3000);
            socket.setSoTimeout((int) readTimeout.toMillis());
            OutputStream out = socket.getOutputStream();
            out.write(request.getBytes(StandardCharsets.ISO_8859_1));
            out.flush();
            InputStream in = socket.getInputStream();
            ByteArrayOutputStream received = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            try {
                int n;
                while ((n = in.read(chunk)) != -1) {
                    received.write(chunk, 0, n);
                }
            } catch (IOException e) {
                if (received.size() == 0) {
                    throw e;
                }
            }
            return received.toString(StandardCharsets.UTF_8);
        }
    }

    /** The status code of the first line {@code HTTP/1.1 NNN ...}, or -1 when the text is not an HTTP response. */
    public static int status(String rawResponse) {
        if (!rawResponse.startsWith("HTTP/1.") || rawResponse.length() < 12) {
            return -1;
        }
        try {
            return Integer.parseInt(rawResponse.substring(9, 12));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Everything after the first blank line (the body as sent, chunk framing included when the response is chunked). */
    public static String body(String rawResponse) {
        int split = rawResponse.indexOf("\r\n\r\n");
        return split < 0 ? "" : rawResponse.substring(split + 4);
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/support/StandaloneApp.java`

`````java
package com.senior.parcelpath.mvc.support;

import com.senior.parcelpath.mvc.ParcelPathMvcApplication;
import com.senior.parcelpath.mvc.config.RuntimeInfo;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Starts an additional application context from a test, for the cases that need a different configuration than the shared
 * test context (empty courier token, refused startup, a courier on a closed port).
 *
 * <p>Every override is a {@code --key=value} command-line argument, which has the HIGHEST precedence:
 * {@code SpringApplicationBuilder.properties(...)} would only set DEFAULT properties (lowest precedence), so
 * {@code application.properties} would silently win and a flawed choice would never reach the check. Each key appears once
 * (two arguments with the same name are joined into one comma separated value), therefore the overrides are merged into a
 * map first. The caller must close the returned context.
 */
public final class StandaloneApp {

    private StandaloneApp() {
    }

    /**
     * Test defaults plus {@code overrides} ({@code "key=value"}): no banner, port 0, loopback, gRPC on an ephemeral port,
     * platform threads and the test courier token.
     */
    public static ConfigurableApplicationContext start(WebApplicationType type, String... overrides) {
        Map<String, String> args = new LinkedHashMap<>();
        args.put("spring.main.banner-mode", "off");
        args.put("server.port", "0");
        args.put("server.address", "127.0.0.1");
        args.put("parcelpath.grpc.port", "0");
        args.put("spring.threads.virtual.enabled", "false");
        args.put("parcelpath.courier-token", AbstractMvcTest.COURIER_TOKEN);
        return run(type, args, overrides);
    }

    /**
     * Like {@link #start} but WITHOUT the loopback and token overrides, so the values of the packaged
     * {@code application.properties} are what the context sees (only the port is made ephemeral).
     */
    public static ConfigurableApplicationContext startWithPackagedDefaults(WebApplicationType type, String... overrides) {
        Map<String, String> args = new LinkedHashMap<>();
        args.put("spring.main.banner-mode", "off");
        args.put("server.port", "0");
        args.put("parcelpath.grpc.port", "0");
        return run(type, args, overrides);
    }

    /** The REST port the started web context is bound to. */
    public static int restPort(ConfigurableApplicationContext context) {
        return context.getBean(RuntimeInfo.class).restPort();
    }

    private static ConfigurableApplicationContext run(WebApplicationType type, Map<String, String> args, String[] overrides) {
        for (String override : overrides) {
            int eq = override.indexOf('=');
            if (eq <= 0) {
                throw new IllegalArgumentException("override must be key=value: " + override);
            }
            args.put(override.substring(0, eq), override.substring(eq + 1));
        }
        String[] commandLine = new String[args.size()];
        int i = 0;
        for (Map.Entry<String, String> entry : args.entrySet()) {
            commandLine[i++] = "--" + entry.getKey() + "=" + entry.getValue();
        }
        return new SpringApplicationBuilder(ParcelPathMvcApplication.class).web(type).run(commandLine);
    }
}
`````

## `backend/tracking-mvc/src/test/java/com/senior/parcelpath/mvc/support/Waits.java`

`````java
package com.senior.parcelpath.mvc.support;

import java.time.Duration;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Bounded polling for ASYNCHRONOUS effects (a cancellation reaching a downstream, a counter updated by another thread). */
public final class Waits {

    private static final long POLL_MS = 50;

    private Waits() {
    }

    /**
     * Polls {@code condition} every 50 ms until it is true and fails with {@code failure} after {@code limit}. The sleep waits
     * for an asynchronous effect that has no completion signal the test could block on.
     */
    public static void until(Duration limit, BooleanSupplier condition, Supplier<String> failure) {
        long deadline = System.nanoTime() + limit.toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() >= deadline) {
                throw new AssertionError("condition not reached within " + limit.toMillis() + " ms: " + failure.get());
            }
            try {
                Thread.sleep(POLL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted while polling", e);
            }
        }
    }

    /** Milliseconds since {@code startNanos} (a {@link System#nanoTime()} reading). */
    public static long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
`````

## `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/ReactiveCancellationTest.java`

`````java
package com.senior.parcelpath.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.Socket;
import java.util.Map;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.senior.parcelpath.reactive.support.AbstractReactiveTest;
import com.senior.parcelpath.reactive.support.HttpSupport.Response;
import com.senior.parcelpath.reactive.support.RawHttp;

/**
 * C-12 (PREDICTED): on the WebFlux runtime a client that disconnects while the courier is still thinking cancels the
 * subscription, and with it the WebClient exchange to the courier. Observable in two places: the runtime counts
 * {@code courier.cancelled}, and the fake courier sees an abort when it finally writes to the closed connection. The MVC
 * runtime does not do this (known defect 7); that contrast is scenario S04-06.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {AbstractReactiveTest.LAB_ON, AbstractReactiveTest.TOKEN_PROPERTY})
class ReactiveCancellationTest extends AbstractReactiveTest {

    /** Polls a condition every 25 ms for at most the given time (the events under test happen on other threads). */
    private static boolean eventually(BooleanSupplier condition, long timeoutMs) throws InterruptedException {
        long deadline = System.nanoTime() + timeoutMs * 1_000_000;
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return true;
            }
            Thread.sleep(25);
        }
        return condition.getAsBoolean();
    }

    /**
     * Warms the runtime up, makes the courier slow (2000 ms), sends an ETA request over a raw socket, waits until the courier
     * really received the call, lets it think for 200 ms and then closes the socket (the client disconnects).
     */
    private void sendEtaAndDisconnect() throws IOException, InterruptedException {
        Response warm = http.get("/api/v1/parcels/" + PARCEL + "/eta", Map.of("X-Deadline-Ms", "5000"));
        assertEquals(200, warm.status(), "warm-up: " + warm.body());
        COURIER.reset();
        assertEquals(200, http.post("/lab/stats/reset", "", Map.of()).status());
        COURIER.setDelayMs(2000);

        try (Socket socket = RawHttp.connect(port, 2_000)) {
            RawHttp.send(socket, "GET /api/v1/parcels/" + PARCEL + "/eta HTTP/1.1\r\n"
                    + "Host: 127.0.0.1\r\n"
                    + "X-Deadline-Ms: 5000\r\n"
                    + "\r\n");
            assertTrue(eventually(() -> COURIER.requests() >= 1, 2_000), "the courier must receive the call");
            // The 200 ms is the scenario: the client leaves while the courier (delay 2000 ms) is still working.
            Thread.sleep(200);
        }
    }

    @Test
    void aClientDisconnectCancelsTheCourierCall() throws Exception {
        // Proves (PREDICTED, C-12): courier.cancelled reaches 1 within 3 s of the disconnect, and the fake courier sees an
        // abort (its write to the closed connection fails); the call is neither a timeout nor an unavailable courier.
        sendEtaAndDisconnect();
        assertTrue(eventually(() -> stat("courier.cancelled") >= 1, 3_000),
                "courier.cancelled must become >= 1, stats: " + flatStats());
        // The fake only notices when its delay ends (about 1.8 s after the disconnect) and it writes a second time.
        assertTrue(eventually(() -> COURIER.aborted() >= 1, 4_500),
                "the fake courier must see an aborted connection, aborted=" + COURIER.aborted());
        assertEquals(0, stat("courier.timeouts"));
        assertEquals(0, stat("courier.unavailable"));
    }

    @Test
    void aCancelledRequestIsCountedAndReleasesTheInFlightGauge() throws Exception {
        // Proves: the request that lost its client is recorded under the pseudo status 499 and the in-flight gauge returns
        // to 0 (no leak), and the runtime keeps serving.
        sendEtaAndDisconnect();
        assertTrue(eventually(() -> stat("requests.byStatus.499") >= 1, 3_000),
                "the cancelled request must be counted as 499, stats: " + flatStats());
        assertTrue(eventually(() -> stat("requests.inFlight") == 0, 3_000), "in-flight must return to 0: " + flatStats());
        Response tracking = http.get("/api/v1/parcels/" + PARCEL + "/tracking");
        assertEquals(200, tracking.status(), tracking.body());
    }
}
`````

## `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/ReactiveEtaTest.java`

`````java
package com.senior.parcelpath.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.senior.parcelpath.core.domain.ParcelId;
import com.senior.parcelpath.reactive.support.AbstractReactiveTest;
import com.senior.parcelpath.reactive.support.FakeCourier;
import com.senior.parcelpath.reactive.support.HttpSupport.Response;

/**
 * The ETA endpoint against the fake courier: the formula, the timeout budget (X-Deadline-Ms and the default), courier failure
 * and bad answers as 502, a delivered parcel as 409. The first request of each timed test is preceded by a warm-up call so
 * class loading and the first connection do not count against the budget.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {AbstractReactiveTest.LAB_ON, AbstractReactiveTest.TOKEN_PROPERTY})
class ReactiveEtaTest extends AbstractReactiveTest {

    private static final String ETA = "/api/v1/parcels/" + PARCEL + "/eta";

    /** One fast ETA call so the connection pool, codecs and JIT are warm; then the counters start from zero again. */
    private void warmUp() {
        Response response = http.get(ETA, Map.of("X-Deadline-Ms", "5000"));
        assertEquals(200, response.status(), "warm-up: " + response.body());
        COURIER.reset();
        assertEquals(200, http.post("/lab/stats/reset", "", Map.of()).status());
    }

    @Test
    void anImmediateCourierGivesTheFormulaEta() {
        // Proves: 200 EtaView with etaMinutes = 15 + (index * 7) % 165, the parcel's courier, source "courier"; the courier
        // call carries X-Request-Id and the remaining budget as X-Deadline-Ms; the courier counters add up.
        String courierId = http.get("/api/v1/parcels/" + PARCEL + "/tracking").json().get("courierId").asString();
        Response response = http.get(ETA, Map.of("X-Request-Id", "req-eta-0001", "X-Deadline-Ms", "2000"));
        assertEquals(200, response.status(), response.body());
        assertEquals(PARCEL, response.json().get("parcelId").asString());
        assertEquals(courierId, response.json().get("courierId").asString());
        assertEquals(15 + (ParcelId.index(PARCEL) * 7) % 165, response.json().get("etaMinutes").intValue(), response.body());
        assertEquals("courier", response.json().get("source").asString());
        assertEquals("req-eta-0001", COURIER.lastRequestId());
        assertNotNull(COURIER.lastDeadlineHeader());
        long forwarded = Long.parseLong(COURIER.lastDeadlineHeader());
        assertTrue(forwarded >= 1 && forwarded <= 2000, "the courier gets the remaining budget, was " + forwarded);
        assertEquals(1, stat("courier.calls"));
        assertEquals(1, stat("courier.ok"));
        assertEquals(0, stat("courier.timeouts") + stat("courier.unavailable") + stat("courier.cancelled"));
    }

    @Test
    void aSlowCourierWithinTheBudgetStillAnswers200() {
        // Proves: a courier that needs 400 ms is fine for a 2000 ms budget (the timeout is a bound, not a delay).
        warmUp();
        COURIER.setDelayMs(400);
        long start = System.nanoTime();
        Response response = http.get(ETA, Map.of("X-Deadline-Ms", "2000"));
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        assertEquals(200, response.status(), response.body());
        assertTrue(elapsedMs >= 350, "the courier delay is part of the latency: " + elapsedMs + " ms");
    }

    @Test
    void aShortDeadlineGives504WithinTheBudget() {
        // Proves: a courier needing 1500 ms with X-Deadline-Ms 300 gives 504 deadline_exceeded well before the courier
        // answers (PREDICTED about 300 ms, asserted below 900 ms, check C-20); the call counts as a timeout, not as a
        // cancellation (the cancel that the timeout operator sends upstream is not a client disconnect).
        warmUp();
        COURIER.setDelayMs(1500);
        long start = System.nanoTime();
        Response response = http.get(ETA, Map.of("X-Deadline-Ms", "300"));
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        assertEquals(504, response.status(), response.body());
        assertEquals("deadline_exceeded", response.errorCode(), response.body());
        assertTrue(elapsedMs < 900, "504 must arrive within the budget, took " + elapsedMs + " ms");
        assertEquals(1, stat("courier.timeouts"));
        assertEquals(0, stat("courier.unavailable"));
        assertEquals(0, stat("courier.cancelled"));
    }

    @Test
    void theDefaultBudgetBoundsAThreeSecondCourier() {
        // Proves: without X-Deadline-Ms the default budget of 1000 ms applies: 504 after about 950 ms (budget minus the
        // 50 ms reserve), far below the 3000 ms the courier needs.
        warmUp();
        COURIER.setDelayMs(3000);
        long start = System.nanoTime();
        Response response = http.get(ETA);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        assertEquals(504, response.status(), response.body());
        assertEquals("deadline_exceeded", response.errorCode(), response.body());
        assertTrue(elapsedMs >= 700, "the timeout must not fire early, took " + elapsedMs + " ms");
        assertTrue(elapsedMs < 2500, "the default budget must bound the call, took " + elapsedMs + " ms");
    }

    @Test
    void aFailingCourierGives502WithoutInternals() {
        // Proves: a non-2xx answer of the courier is 502 courier_unavailable and its body is not passed on.
        COURIER.setMode(FakeCourier.Mode.FAIL_500);
        Response response = http.get(ETA, Map.of("X-Deadline-Ms", "2000"));
        assertEquals(502, response.status(), response.body());
        assertEquals("courier_unavailable", response.errorCode(), response.body());
        assertFalse(response.bodyContains("fake failure"), response.body());
        assertEquals(1, stat("courier.unavailable"));
        assertEquals(0, stat("courier.timeouts"));
    }

    @Test
    void aCourierAnswerOfTheWrongShapeGives502() {
        // Proves: a 200 answer that lacks etaMinutes is not trusted: 502 courier_unavailable.
        COURIER.setMode(FakeCourier.Mode.BAD_SHAPE);
        Response response = http.get(ETA, Map.of("X-Deadline-Ms", "2000"));
        assertEquals(502, response.status(), response.body());
        assertEquals("courier_unavailable", response.errorCode(), response.body());
        assertEquals(1, stat("courier.unavailable"));
    }

    @Test
    void aDeliveredParcelIs409AndNeverCallsTheCourier() {
        // Proves: PP-000075 is DELIVERED: 409 already_delivered from TrackingService.courierFor, no courier call at all.
        Response response = http.get("/api/v1/parcels/PP-000075/eta", Map.of("X-Deadline-Ms", "2000"));
        assertEquals(409, response.status(), response.body());
        assertEquals("already_delivered", response.errorCode(), response.body());
        assertEquals(0, COURIER.requests());
        assertEquals(0, stat("courier.calls"));
    }
}
`````

## `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/ReactiveNonBlockingTest.java`

`````java
package com.senior.parcelpath.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.senior.parcelpath.reactive.support.AbstractReactiveTest;
import com.senior.parcelpath.reactive.support.HttpSupport.Response;

/**
 * The point of the WebFlux runtime: 60 concurrent ETA requests against a courier that needs 500 ms each are all answered
 * together, on a handful of event loop threads. A thread-per-request runtime with 20 threads would need three waves (that is
 * scenario S04-10); here the wall time stays near one courier delay and the number of distinct handler threads is small.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {AbstractReactiveTest.LAB_ON, AbstractReactiveTest.TOKEN_PROPERTY})
class ReactiveNonBlockingTest extends AbstractReactiveTest {

    private static final int REQUESTS = 60;

    @Test
    void sixtyConcurrentSlowEtaRequestsShareFewThreads() throws Exception {
        // Proves: all 60 requests are 200 and the whole batch takes less than 3000 ms (one courier delay is 500 ms);
        // distinctHandlerThreads <= max(4, cores) (event loops, not one thread per request); maxInFlight >= 30 shows the requests
        // really overlapped (PREDICTED, check C-13/C-20: depends on the machine, 60 requests were sent at the same instant).
        // Warm-up first so class loading and the first connection are not part of the timed window.
        Response warm = http.get("/api/v1/parcels/" + PARCEL + "/eta", Map.of("X-Deadline-Ms", "5000"));
        assertEquals(200, warm.status(), "warm-up: " + warm.body());
        COURIER.reset();
        COURIER.setDelayMs(500);
        assertEquals(200, http.post("/lab/stats/reset", "", Map.of()).status());

        ExecutorService pool = Executors.newFixedThreadPool(REQUESTS);
        try {
            CountDownLatch ready = new CountDownLatch(REQUESTS);
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < REQUESTS; i++) {
                results.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return http.get("/api/v1/parcels/" + PARCEL + "/eta", Map.of("X-Deadline-Ms", "5000")).status();
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "all client threads must be ready");
            long begin = System.nanoTime();
            start.countDown();
            for (Future<Integer> result : results) {
                assertEquals(200, result.get(20, TimeUnit.SECONDS));
            }
            long elapsedMs = (System.nanoTime() - begin) / 1_000_000;
            assertTrue(elapsedMs < 3_000, "60 concurrent 500 ms calls must finish in one wave, took " + elapsedMs + " ms");
        } finally {
            pool.shutdownNow();
        }

        Map<String, String> stats = flatStats();
        long threads = Long.parseLong(stats.get("threads.distinctHandlerThreads"));
        long maxInFlight = Long.parseLong(stats.get("requests.maxInFlight"));
        // The structural bound: Reactor Netty runs max(4, availableProcessors) event loop threads (reactor.netty.ioWorkerCount),
        // so the handlers can never use more distinct threads than that, however many requests are in flight. A fixed "16"
        // would fail on a machine with more than 16 cores although nothing blocks.
        int eventLoops = Math.max(4, Runtime.getRuntime().availableProcessors());
        assertTrue(threads >= 1 && threads <= eventLoops, "distinct handler threads: " + threads + ", event loops: " + eventLoops);
        assertEquals("0", stats.get("threads.virtualHandlerThreads"));
        assertTrue(maxInFlight >= 30, "requests must overlap, maxInFlight was " + maxInFlight);
        assertEquals(REQUESTS, Long.parseLong(stats.get("requests.total")));
        assertEquals(REQUESTS, Long.parseLong(stats.get("courier.ok")));
        assertEquals(REQUESTS, Long.parseLong(stats.get("requests.byStatus.200")));
    }
}
`````

## `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/ReactiveRestApiTest.java`

`````java
package com.senior.parcelpath.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.senior.parcelpath.core.contract.ContractChecker;
import com.senior.parcelpath.core.contract.HttpContractSuite;
import com.senior.parcelpath.reactive.support.AbstractReactiveTest;
import com.senior.parcelpath.reactive.support.HttpSupport.Response;

import tools.jackson.databind.JsonNode;

/**
 * The happy paths and the framework-level answers of the REST contract on the WebFlux runtime: tracking, history and list,
 * the request id rules, 404 {@code not_found} and 405 {@code method_not_allowed} bodies, the shared core
 * {@link HttpContractSuite} and the consumer-driven v1 contract files.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {AbstractReactiveTest.LAB_ON, AbstractReactiveTest.TOKEN_PROPERTY})
class ReactiveRestApiTest extends AbstractReactiveTest {

    @Test
    void trackingReturnsTheParcelWithLastEventAndNoStore() {
        // Proves: GET tracking answers 200 JSON with the TrackingView fields, Cache-Control no-store and a request id.
        Response response = http.get("/api/v1/parcels/" + PARCEL + "/tracking");
        assertEquals(200, response.status(), response.body());
        assertTrue(response.header("Content-Type").startsWith("application/json"), response.header("Content-Type"));
        assertEquals("no-store", response.header("Cache-Control"));
        assertNotNull(response.header("X-Request-Id"));
        JsonNode json = response.json();
        assertEquals(PARCEL, json.get("parcelId").asString());
        assertEquals("IN_TRANSIT", json.get("status").asString());
        assertEquals(45, json.get("eventCount").intValue());
        assertTrue(json.get("courierId").asString().startsWith("CR-"), response.body());
        JsonNode last = json.get("lastEvent");
        assertNotNull(last, response.body());
        assertTrue(last.isObject(), response.body());
        assertEquals(45, last.get("seq").intValue());
        assertEquals("IN_TRANSIT", last.get("status").asString());
    }

    @Test
    void aDeliveredParcelKeepsItsNullEstimateInTheBody() {
        // Proves: nulls are written as null (the property stays in the JSON), brief 3.1.
        Response response = http.get("/api/v1/parcels/PP-000075/tracking");
        assertEquals(200, response.status(), response.body());
        assertEquals("DELIVERED", response.json().get("status").asString());
        JsonNode estimate = response.json().get("estimatedDelivery");
        assertNotNull(estimate, "estimatedDelivery must be present: " + response.body());
        assertTrue(estimate.isNull(), response.body());
    }

    @Test
    void historyWalksThreePagesOfTwentyTwentyAndFive() {
        // Proves: keyset pagination over the 45-event parcel: 20 + 20 + 5 events, seq 1..45 without gaps or duplicates,
        // the last page has a null nextCursor and limit echoes the effective limit; history carries no-store.
        List<Integer> sizes = new ArrayList<>();
        List<Integer> seqs = new ArrayList<>();
        String cursor = null;
        int pages = 0;
        do {
            String path = "/api/v1/parcels/" + PARCEL + "/history?limit=20" + (cursor == null ? "" : "&cursor=" + cursor);
            Response response = http.get(path);
            assertEquals(200, response.status(), response.body());
            assertEquals("no-store", response.header("Cache-Control"));
            JsonNode json = response.json();
            assertEquals(20, json.get("limit").intValue());
            JsonNode items = json.get("items");
            sizes.add(items.size());
            for (int i = 0; i < items.size(); i++) {
                seqs.add(items.get(i).get("seq").intValue());
            }
            JsonNode next = json.get("nextCursor");
            assertNotNull(next, "nextCursor must always be present: " + response.body());
            cursor = next.isNull() ? null : next.asString();
            pages++;
        } while (cursor != null && pages < 10);
        assertEquals(List.of(20, 20, 5), sizes);
        List<Integer> expected = new ArrayList<>();
        for (int seq = 1; seq <= 45; seq++) {
            expected.add(seq);
        }
        assertEquals(expected, seqs);
    }

    @Test
    void listReturnsAllParcelsInOnePageAndFiltersByStatus() {
        // Proves: limit=100 returns all 100 parcels in ascending id order with a null nextCursor; limit=20 gives five pages;
        // status=IN_TRANSIT filters to the 40 fixture parcels.
        Response all = http.get("/api/v1/parcels?limit=100");
        assertEquals(200, all.status(), all.body());
        JsonNode items = all.json().get("items");
        assertEquals(100, items.size());
        assertEquals("PP-000001", items.get(0).get("parcelId").asString());
        assertEquals("PP-000100", items.get(99).get("parcelId").asString());
        assertTrue(all.json().get("nextCursor").isNull(), all.body());

        int pages = 0;
        int total = 0;
        String cursor = null;
        do {
            Response page = http.get("/api/v1/parcels?limit=20" + (cursor == null ? "" : "&cursor=" + cursor));
            assertEquals(200, page.status(), page.body());
            total += page.json().get("items").size();
            JsonNode next = page.json().get("nextCursor");
            cursor = next.isNull() ? null : next.asString();
            pages++;
        } while (cursor != null && pages < 10);
        assertEquals(5, pages);
        assertEquals(100, total);

        Response inTransit = http.get("/api/v1/parcels?status=IN_TRANSIT&limit=100");
        assertEquals(200, inTransit.status(), inTransit.body());
        JsonNode filtered = inTransit.json().get("items");
        assertEquals(40, filtered.size());
        for (int i = 0; i < filtered.size(); i++) {
            assertEquals("IN_TRANSIT", filtered.get(i).get("status").asString());
        }
    }

    @Test
    void requestIdsAreEchoedOnlyWhenTheyMatchTheRule() {
        // Proves: X-Request-Id of 1-64 characters [A-Za-z0-9_-] is echoed; anything else (too long, other characters)
        // or no header gives a fresh UUID; error responses carry the header too.
        String path = "/api/v1/parcels/" + PARCEL + "/tracking";
        assertEquals("req-abc_123", http.get(path, Map.of("X-Request-Id", "req-abc_123")).header("X-Request-Id"));
        String longest = "a".repeat(64);
        assertEquals(longest, http.get(path, Map.of("X-Request-Id", longest)).header("X-Request-Id"));
        String tooLong = "a".repeat(65);
        String uuidPattern = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
        String replaced = http.get(path, Map.of("X-Request-Id", tooLong)).header("X-Request-Id");
        assertTrue(replaced.matches(uuidPattern), "a 65 character id must be replaced by a UUID: " + replaced);
        String badChars = http.get(path, Map.of("X-Request-Id", "bad id;x")).header("X-Request-Id");
        assertTrue(badChars.matches(uuidPattern), "an id with other characters must be replaced by a UUID: " + badChars);
        String first = http.get(path).header("X-Request-Id");
        String second = http.get(path).header("X-Request-Id");
        assertTrue(first.matches(uuidPattern), first);
        assertNotEquals(first, second, "generated ids are unique");
        Response notFound = http.get("/api/v1/parcels/PP-999999/tracking", Map.of("X-Request-Id", "err-id-1"));
        assertEquals(404, notFound.status(), notFound.body());
        assertEquals("err-id-1", notFound.header("X-Request-Id"));
    }

    @Test
    void unknownPathsAnswerTheContractNotFoundBody() {
        // Proves: an unknown path is 404 not_found in the contract error shape for GET and for POST (no 405 from a
        // static resource handler), never a framework error page.
        for (String path : List.of("/no/such/path", "/api/v1/unknown", "/api/v1/parcels/PP-000001/nothing")) {
            Response get = http.get(path);
            assertEquals(404, get.status(), path + " -> " + get.body());
            assertEquals("not_found", get.errorCode(), get.body());
            assertEquals(404, get.json().get("status").intValue());
            assertNotNull(get.json().get("message"), get.body());
            assertNotNull(get.header("X-Request-Id"));
        }
        Response post = http.post("/no/such/path", "{}", Map.of());
        assertEquals(404, post.status(), post.body());
        assertEquals("not_found", post.errorCode(), post.body());
    }

    @Test
    void aWrongMethodAnswersMethodNotAllowed() {
        // Proves: a known path with the wrong method is 405 method_not_allowed in the contract error shape.
        Response delete = http.send("DELETE", "/api/v1/parcels/PP-000001/tracking", null, Map.of());
        assertEquals(405, delete.status(), delete.body());
        assertEquals("method_not_allowed", delete.errorCode(), delete.body());
        Response put = http.send("PUT", "/api/v1/parcels/PP-000001/history", "{}", Map.of());
        assertEquals(405, put.status(), put.body());
        assertEquals("method_not_allowed", put.errorCode(), put.body());
        Response post = http.post("/api/v1/parcels", "{}", Map.of());
        assertEquals(405, post.status(), post.body());
        assertEquals("method_not_allowed", post.errorCode(), post.body());
    }

    @Test
    void healthIsUpAndNotCounted() {
        // Proves: /actuator/health answers {"status":"UP"} and, like /lab/**, is not part of the request statistics.
        Response health = http.get("/actuator/health");
        assertEquals(200, health.status(), health.body());
        assertTrue(health.bodyContains("\"status\":\"UP\""), health.body());
        assertNotNull(health.header("X-Request-Id"));
        assertEquals(0, stat("requests.total"), "health and lab calls are not counted");
        http.get("/api/v1/parcels/" + PARCEL + "/tracking");
        assertEquals(1, stat("requests.total"));
    }

    @Test
    void theSharedHttpContractSuitePasses() {
        // Proves: every REST behaviour of brief section 3, as written once in the core suite, holds on WebFlux too.
        List<String> failures = HttpContractSuite.run(http.baseUrl(), TOKEN);
        assertTrue(failures.isEmpty(), "contract failures: " + failures);
    }

    @Test
    void theConsumerV1ContractsHoldForTrackingAndHistory() throws Exception {
        // Proves: the consumer-driven v1 contract files are satisfied by PP-000050 tracking and history (tolerant reader:
        // extra v1.1 fields are fine).
        String dir = System.getProperty("parcelpath.contracts.dir");
        assertNotNull(dir, "surefire must pass -Dparcelpath.contracts.dir (system property)");
        String trackingContract = Files.readString(Path.of(dir).resolve("consumer-v1-tracking.json"));
        String historyContract = Files.readString(Path.of(dir).resolve("consumer-v1-history.json"));
        Response tracking = http.get("/api/v1/parcels/" + PARCEL + "/tracking");
        Response history = http.get("/api/v1/parcels/" + PARCEL + "/history");
        assertEquals(200, tracking.status(), tracking.body());
        assertEquals(200, history.status(), history.body());
        List<String> trackingFailures = ContractChecker.check(trackingContract, tracking.body());
        List<String> historyFailures = ContractChecker.check(historyContract, history.body());
        assertTrue(trackingFailures.isEmpty(), "tracking contract: " + trackingFailures);
        assertTrue(historyFailures.isEmpty(), "history contract: " + historyFailures);
        assertFalse(tracking.body().isEmpty());
    }
}
`````

## `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/ReactiveSecureDefaultsTest.java`

`````java
package com.senior.parcelpath.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.parcelpath.reactive.api.LabController;
import com.senior.parcelpath.reactive.api.LabDisabledController;
import com.senior.parcelpath.reactive.support.HttpSupport;
import com.senior.parcelpath.reactive.support.HttpSupport.Response;

/**
 * The secure defaults, on a context with lab mode OFF and NO courier token: lab endpoints do not exist, only {@code health}
 * and {@code metrics} are exposed by the actuator, the server is bound to loopback, error bodies leak nothing internal and the
 * courier update endpoint is disabled (503). The startup checks start extra web-less application contexts through
 * {@link SpringApplicationBuilder} and expect the flawed choices to be refused with an {@link IllegalStateException}. Own
 * context, closed after the class.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"parcelpath.lab.enabled=false", "parcelpath.courier-token="})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class ReactiveSecureDefaultsTest {

    private static final String VALID_EVENT =
            "{\"eventId\":\"evt-sec-0001\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\"}";

    @LocalServerPort
    private int port;

    @Value("${server.address}")
    private String serverAddress;

    @Autowired
    private ApplicationContext context;

    private HttpSupport http() {
        return new HttpSupport(port);
    }

    /**
     * Command-line arguments of a second, web-less application context. Every override is a {@code --key=value} argument,
     * which has the HIGHEST precedence: {@code SpringApplicationBuilder.properties(...)} would only set default properties
     * (lowest precedence) and {@code application.properties} would silently win, and so would its
     * {@code spring.main.web-application-type=reactive} over the builder's {@code web(NONE)}. Each key appears once.
     */
    private static String[] standaloneArguments(String... extra) {
        List<String> all = new ArrayList<>(List.of(
                "spring.main.banner-mode=off",
                "spring.main.web-application-type=none",
                "parcelpath.courier-token="));
        all.addAll(List.of(extra));
        String[] arguments = new String[all.size()];
        for (int i = 0; i < arguments.length; i++) {
            arguments[i] = "--" + all.get(i);
        }
        return arguments;
    }

    private static ConfigurableApplicationContext start(String... extra) {
        return new SpringApplicationBuilder(ParcelPathReactiveApplication.class)
                .web(WebApplicationType.NONE)
                .run(standaloneArguments(extra));
    }

    /** The IllegalStateException in the cause chain of a startup failure whose message contains the fragment. */
    private static IllegalStateException illegalState(Throwable failure, String fragment) {
        int depth = 0;
        for (Throwable t = failure; t != null && depth < 32; t = t.getCause(), depth++) {
            if (t instanceof IllegalStateException e && e.getMessage() != null
                    && e.getMessage().toLowerCase(Locale.ROOT).contains(fragment)) {
                return e;
            }
        }
        throw new AssertionError("no IllegalStateException mentioning '" + fragment + "' in the cause chain of " + failure, failure);
    }

    @Test
    void labEndpointsAre404ForEveryMethodWhenLabModeIsOff() {
        // Proves: with parcelpath.lab.enabled=false the whole /lab/** family is 404 not_found for GET, POST, PUT and DELETE
        // (LabDisabledController), exactly like any other unknown path.
        HttpSupport http = http();
        for (String path : List.of("/lab/stats", "/lab/stats?format=flat", "/lab/config", "/lab/nothing", "/lab")) {
            Response response = http.get(path);
            assertEquals(404, response.status(), "GET " + path + " -> " + response.body());
            assertEquals("not_found", response.errorCode(), response.body());
        }
        for (String path : List.of("/lab/reset", "/lab/stats/reset")) {
            Response response = http.post(path, "", Map.of());
            assertEquals(404, response.status(), "POST " + path + " -> " + response.body());
            assertEquals("not_found", response.errorCode(), response.body());
        }
        assertEquals(404, http.send("PUT", "/lab/config", "{}", Map.of()).status());
        assertEquals(404, http.send("DELETE", "/lab/stats", null, Map.of()).status());
    }

    @Test
    void theLabBeansDoNotExistWhenLabModeIsOff() {
        // Proves: the real LabController is absent and the 404 controller is present in this context.
        assertEquals(0, context.getBeansOfType(LabController.class).size());
        assertEquals(1, context.getBeansOfType(LabDisabledController.class).size());
    }

    @Test
    void actuatorExposesOnlyHealthAndMetrics() {
        // Proves: health and metrics are served; env, beans, heapdump and the other sensitive endpoints are 404.
        HttpSupport http = http();
        assertEquals(200, http.get("/actuator/health").status());
        assertEquals(200, http.get("/actuator/metrics").status());
        for (String endpoint : List.of("env", "beans", "heapdump", "threaddump", "mappings", "configprops", "loggers", "shutdown")) {
            Response response = http.get("/actuator/" + endpoint);
            assertEquals(404, response.status(), endpoint + " -> " + response.body());
        }
    }

    @Test
    void errorBodiesNeverContainJavaOrFrameworkInternals() {
        // Proves: eight forced failures answer the 3-key contract body without class names, packages or stack traces.
        HttpSupport http = http();
        List<Response> errors = List.of(
                http.get("/api/v1/parcels/PP-00000A/tracking"),
                http.get("/api/v1/parcels/PP-999999/tracking"),
                http.get("/api/v1/parcels/PP-000001/history?limit=abc"),
                http.get("/api/v1/parcels/PP-000001/history?cursor=zzz"),
                http.get("/no/such/path"),
                http.send("DELETE", "/api/v1/parcels/PP-000001/tracking", null, Map.of()),
                http.get("/api/v1/parcels/PP-000050/eta", Map.of("X-Deadline-Ms", "abc")),
                http.post("/api/v1/parcels/PP-000001/events", "{\"eventId\":", Map.of("X-Courier-Token", "irrelevant")));
        assertEquals(8, errors.size());
        for (Response response : errors) {
            assertTrue(response.status() >= 400, "an error status: " + response.status() + " " + response.body());
            assertEquals(3, response.json().size(), "exactly status, error and message: " + response.body());
            for (String forbidden : List.of("Exception", "java.", "javax.", "jakarta.", "org.springframework", "reactor", "netty",
                    "com.senior", "\tat ", "at com.", "stackTrace", "trace", "Caused by")) {
                assertFalse(response.bodyContains(forbidden), "error body leaks '" + forbidden + "': " + response.body());
            }
        }
    }

    @Test
    void anEmptyCourierTokenDisablesCourierUpdates() {
        // Proves: with no token configured POST .../events is 503 courier_updates_disabled for everyone, with or without a
        // token header (even a non-empty one), and even for an invalid id (the authorisation check is first).
        HttpSupport http = http();
        for (Map<String, String> headers : List.<Map<String, String>>of(Map.of(), Map.of("X-Courier-Token", "anything-at-all"))) {
            Response response = http.post("/api/v1/parcels/PP-000001/events", VALID_EVENT, headers);
            assertEquals(503, response.status(), response.body());
            assertEquals("courier_updates_disabled", response.errorCode(), response.body());
        }
        Response badId = http.post("/api/v1/parcels/BAD-ID/events", VALID_EVENT, Map.of("X-Courier-Token", "anything-at-all"));
        assertEquals(503, badId.status(), badId.body());
        assertEquals("courier_updates_disabled", badId.errorCode(), badId.body());
    }

    @Test
    void theServerIsBoundToTheLoopbackAddress() {
        // Proves: server.address is 127.0.0.1 (no external exposure of the API and of the lab surface).
        assertEquals("127.0.0.1", serverAddress);
        assertEquals("127.0.0.1", context.getEnvironment().getProperty("server.address"));
    }

    @Test
    void unboundedCourierWithoutLabModeFailsStartup() {
        // Proves: parcelpath.lab.unbounded-courier=true (the flawed baseline without a courier timeout) is refused while
        // lab mode is off.
        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> start("parcelpath.lab.enabled=false", "parcelpath.lab.unbounded-courier=true").close());
        assertNotNull(illegalState(failure, "lab"));
    }

    @Test
    void theSameFlawedBaselineStartsWhenLabModeIsOn() {
        // Proves: the refusal is about lab mode only; with lab on the same property is accepted and really reaches the
        // application (the effective values are read back from the environment of the extra context).
        ConfigurableApplicationContext started = start("parcelpath.lab.enabled=true", "parcelpath.lab.unbounded-courier=true");
        try {
            assertTrue(started.isActive(), "the lab-mode context must start");
            assertEquals("true", started.getEnvironment().getProperty("parcelpath.lab.enabled"));
            assertEquals("true", started.getEnvironment().getProperty("parcelpath.lab.unbounded-courier"));
            assertEquals(1, started.getBeansOfType(LabController.class).size());
        } finally {
            started.close();
        }
    }

    @Test
    void anOutOfRangeDeadlineSettingFailsStartup() {
        // Proves: the ranges are validated at startup: a default budget above the maximum is refused.
        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> start("parcelpath.lab.enabled=false", "parcelpath.deadline.default-ms=6000").close());
        assertNotNull(illegalState(failure, "deadline"));
    }
}
`````

## `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/ReactiveStatsTest.java`

`````java
package com.senior.parcelpath.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.senior.parcelpath.reactive.support.AbstractReactiveTest;
import com.senior.parcelpath.reactive.support.HttpSupport.Response;

import tools.jackson.databind.JsonNode;

/**
 * The lab statistics of the WebFlux runtime (brief 3.7): the JSON shape, the flat {@code path=value} format, the reset, the
 * fixture reset, the effective configuration, and the rule that lab and actuator calls are not counted.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {AbstractReactiveTest.LAB_ON, AbstractReactiveTest.TOKEN_PROPERTY})
class ReactiveStatsTest extends AbstractReactiveTest {

    private static final String TRACKING = "/api/v1/parcels/" + PARCEL + "/tracking";

    @Test
    void theJsonShapeMatchesTheBrief() {
        // Proves: /lab/stats has the sections and keys of brief 3.7 with the reactive values (mode reactive, no virtual
        // threads, tomcatMaxThreads null, grpc.calls 0 and an empty grpc.byCode) and counts two 200 and one 404.
        assertEquals(200, http.get(TRACKING).status());
        assertEquals(200, http.get(TRACKING).status());
        assertEquals(404, http.get("/api/v1/parcels/PP-999999/tracking").status());

        Response response = http.get("/lab/stats");
        assertEquals(200, response.status(), response.body());
        assertTrue(response.header("Content-Type").startsWith("application/json"), response.header("Content-Type"));
        JsonNode json = response.json();

        JsonNode runtime = json.get("runtime");
        assertEquals("reactive", runtime.get("mode").asString());
        assertTrue(runtime.get("virtualThreads").isBoolean() && !runtime.get("virtualThreads").booleanValue(), response.body());
        assertNotNull(runtime.get("tomcatMaxThreads"), "tomcatMaxThreads must be present as null: " + response.body());
        assertTrue(runtime.get("tomcatMaxThreads").isNull(), response.body());
        assertEquals(1000, runtime.get("deadlineDefaultMs").intValue());
        assertFalse(runtime.get("unboundedCourier").booleanValue());

        JsonNode requests = json.get("requests");
        assertEquals(3, requests.get("total").intValue(), response.body());
        assertTrue(requests.get("maxInFlight").intValue() >= 1, response.body());
        assertEquals(2, requests.get("byStatus").get("200").intValue(), response.body());
        assertEquals(1, requests.get("byStatus").get("404").intValue(), response.body());
        assertTrue(requests.has("inFlight"), response.body());

        assertTrue(json.get("connections").get("distinctRemotePorts").intValue() >= 1, response.body());
        assertTrue(json.get("threads").get("distinctHandlerThreads").intValue() >= 1, response.body());
        assertEquals(0, json.get("threads").get("virtualHandlerThreads").intValue());

        JsonNode courier = json.get("courier");
        for (String key : new String[] {"calls", "ok", "timeouts", "unavailable", "cancelled"}) {
            assertNotNull(courier.get(key), "courier." + key + " must be present: " + response.body());
            assertEquals(0, courier.get(key).intValue(), "courier." + key);
        }
        JsonNode grpc = json.get("grpc");
        assertEquals(0, grpc.get("calls").intValue());
        assertTrue(grpc.get("byCode").isObject(), response.body());
        assertEquals(0, grpc.get("byCode").get("OK").intValue(), "same keys as tracking-mvc: " + response.body());
    }

    @Test
    void theFlatFormatIsOnePathValueLinePerNumberOrString() {
        // Proves: ?format=flat is text/plain with path=value lines (null written as empty, empty objects write no line);
        // an unknown format value is a 400 invalid_request.
        assertEquals(200, http.get(TRACKING).status());
        Response flat = http.get("/lab/stats?format=flat");
        assertEquals(200, flat.status(), flat.body());
        assertTrue(flat.header("Content-Type").startsWith("text/plain"), flat.header("Content-Type"));
        for (String line : flat.body().split("\n")) {
            assertTrue(line.matches("[A-Za-z0-9.]+=.*"), "not a path=value line: '" + line + "'");
        }
        Map<String, String> values = flatStats();
        assertEquals("reactive", values.get("runtime.mode"));
        assertEquals("false", values.get("runtime.virtualThreads"));
        assertEquals("", values.get("runtime.tomcatMaxThreads"));
        assertEquals("false", values.get("runtime.unboundedCourier"));
        assertEquals("1", values.get("requests.total"));
        assertEquals("1", values.get("requests.byStatus.200"));
        assertEquals("0", values.get("courier.cancelled"));
        assertEquals("0", values.get("grpc.calls"));
        assertEquals("0", values.get("threads.virtualHandlerThreads"));
        assertEquals("0", values.get("grpc.byCode.OK"), "the same keys as tracking-mvc: " + values);
        // sorted by path, exactly like tracking-mvc
        String[] lines = flat.body().split("\n");
        for (int i = 1; i < lines.length; i++) {
            String previous = lines[i - 1].substring(0, lines[i - 1].indexOf('='));
            String current = lines[i].substring(0, lines[i].indexOf('='));
            assertTrue(previous.compareTo(current) < 0, "flat lines must be sorted by path: " + previous + " before " + current);
        }

        Response unknown = http.get("/lab/stats?format=xml");
        assertEquals(400, unknown.status(), unknown.body());
        assertEquals("invalid_request", unknown.errorCode(), unknown.body());
    }

    @Test
    void labAndActuatorCallsAreNotCounted() {
        // Proves: calls to /lab/** and /actuator/** change neither the total nor the ports or threads.
        http.get("/lab/stats");
        http.get("/lab/stats?format=flat");
        http.get("/lab/config");
        http.get("/actuator/health");
        Map<String, String> values = flatStats();
        assertEquals("0", values.get("requests.total"));
        assertEquals("0", values.get("connections.distinctRemotePorts"));
        assertEquals("0", values.get("threads.distinctHandlerThreads"));
    }

    @Test
    void resetClearsCountersPortsAndThreads() {
        // Proves: POST /lab/stats/reset answers {"status":"reset"} and zeroes total, status histogram, ports and threads.
        assertEquals(200, http.get(TRACKING).status());
        assertEquals(404, http.get("/api/v1/parcels/PP-999999/tracking").status());
        assertEquals("2", flatStats().get("requests.total"));
        Response reset = http.post("/lab/stats/reset", "", Map.of());
        assertEquals(200, reset.status(), reset.body());
        assertEquals("reset", reset.json().get("status").asString());
        Map<String, String> values = flatStats();
        assertEquals("0", values.get("requests.total"));
        assertEquals("0", values.get("requests.byStatus.200"));
        assertEquals("0", values.get("connections.distinctRemotePorts"));
        assertEquals("0", values.get("threads.distinctHandlerThreads"));
        assertFalse(values.containsKey("requests.byStatus.404"), "the histogram is cleared: " + values);
    }

    @Test
    void frameworkErrorsAreCountedUnderTheirStatus() {
        // Proves: statuses written by the global error handler (404 unknown path under /api/v1, 405 wrong method), which runs after the
        // filter chain, still reach the histogram (the status is recorded just before the response is committed).
        assertEquals(404, http.get("/api/v1/no/such/path").status());
        assertEquals(405, http.post("/api/v1/parcels", "{}", Map.of()).status());
        // Outside /api/v1/ nothing is counted (same rule as tracking-mvc).
        assertEquals(404, http.get("/no/such/path").status());
        Map<String, String> values = flatStats();
        assertEquals("2", values.get("requests.total"));
        assertEquals("1", values.get("requests.byStatus.404"));
        assertEquals("1", values.get("requests.byStatus.405"));
    }

    @Test
    void theFixtureResetAndTheConfigAreAvailableInLabMode() {
        // Proves: POST /lab/reset forgets courier events and answers the fixture totals; GET /lab/config shows the
        // effective settings and never the courier token.
        Response added = postEvent("PP-000001", eventBody("evt-stat-0001", "IN_TRANSIT", "Aster Hub", null));
        assertEquals(201, added.status(), added.body());
        assertEquals(384, trackingService.eventCount());
        Response reset = http.post("/lab/reset", "", Map.of());
        assertEquals(200, reset.status(), reset.body());
        assertEquals("{\"status\":\"reset\",\"parcels\":100,\"events\":383}", reset.body());
        assertEquals(383, trackingService.eventCount());

        Response config = http.get("/lab/config");
        assertEquals(200, config.status(), config.body());
        assertTrue(config.bodyContains("\"mode\":\"reactive\""), config.body());
        assertTrue(config.bodyContains("\"labEnabled\":true"), config.body());
        assertTrue(config.bodyContains("\"courierTokenConfigured\":true"), config.body());
        assertTrue(config.bodyContains(COURIER.baseUrl()), config.body());
        assertFalse(config.bodyContains(TOKEN), "the token must never be shown");
    }
}
`````

## `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/ReactiveValidationTest.java`

`````java
package com.senior.parcelpath.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.senior.parcelpath.reactive.support.AbstractReactiveTest;
import com.senior.parcelpath.reactive.support.HttpSupport.Response;
import com.senior.parcelpath.reactive.support.RawHttp;

/**
 * Every {@code invalid_*} answer of brief 3.1 and the courier event validation matrix: authorisation first (401/503), then id,
 * media type, body parsing, field rules and transitions, plus the body-size checks (411 with a raw chunked request, 413).
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {AbstractReactiveTest.LAB_ON, AbstractReactiveTest.TOKEN_PROPERTY})
class ReactiveValidationTest extends AbstractReactiveTest {

    private static final String CREATED_PARCEL = "PP-000001";
    private static final String DELIVERED_PARCEL = "PP-000075";
    private static final String VALID_EVENT = eventBody("evt-test-0001", "IN_TRANSIT", "Aster Hub", "Scanned");

    private static void expect(Response response, int status, String code, String label) {
        assertEquals(status, response.status(), label + " -> " + response.body());
        assertEquals(code, response.errorCode(), label + " -> " + response.body());
        assertEquals(status, response.json().get("status").intValue(), label + " body status: " + response.body());
        assertNotNullMessage(response, label);
    }

    private static void assertNotNullMessage(Response response, String label) {
        assertTrue(response.json().get("message") != null && response.json().get("message").isString(),
                label + ": the error body needs a message: " + response.body());
    }

    private static String cursor(String text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private void expectInvalidRequest(String body, String label) {
        expect(postEvent(CREATED_PARCEL, body), 400, "invalid_request", label);
    }

    @Test
    void malformedParcelIdsAreRejectedOnEveryEndpoint() {
        // Proves: 400 invalid_parcel_id for tracking, history, eta and events, before any 404.
        for (String id : List.of("PP-00000A", "pp-000001", "PP-12345", "PP-1234567", "XX-000001")) {
            expect(http.get("/api/v1/parcels/" + id + "/tracking"), 400, "invalid_parcel_id", "tracking " + id);
            expect(http.get("/api/v1/parcels/" + id + "/history"), 400, "invalid_parcel_id", "history " + id);
            expect(http.get("/api/v1/parcels/" + id + "/eta"), 400, "invalid_parcel_id", "eta " + id);
            expect(postEvent(id, VALID_EVENT), 400, "invalid_parcel_id", "events " + id);
        }
    }

    @Test
    void unknownParcelsAre404ParcelNotFound() {
        // Proves: well-formed ids outside the fixture give 404 parcel_not_found on every endpoint.
        for (String id : List.of("PP-000101", "PP-999999", "PP-000000")) {
            expect(http.get("/api/v1/parcels/" + id + "/tracking"), 404, "parcel_not_found", "tracking " + id);
            expect(http.get("/api/v1/parcels/" + id + "/history"), 404, "parcel_not_found", "history " + id);
            expect(http.get("/api/v1/parcels/" + id + "/eta"), 404, "parcel_not_found", "eta " + id);
            expect(postEvent(id, VALID_EVENT), 404, "parcel_not_found", "events " + id);
        }
        assertEquals(0, COURIER.requests(), "an unknown parcel never reaches the courier");
    }

    @Test
    void limitMustBeBetweenOneAndOneHundred() {
        // Proves: invalid_limit for history and list (0, 101, negative, not a number, not an integer); 1 and 100 are accepted;
        // an empty limit means "absent" in the shared core rule (RequestValidation.limit treats blank as the default 20).
        for (String limit : List.of("0", "101", "-1", "abc", "1.5")) {
            expect(http.get("/api/v1/parcels/" + PARCEL + "/history?limit=" + limit), 400, "invalid_limit", "history limit=" + limit);
            expect(http.get("/api/v1/parcels?limit=" + limit), 400, "invalid_limit", "list limit=" + limit);
        }
        assertEquals(200, http.get("/api/v1/parcels/" + PARCEL + "/history?limit=1").status());
        assertEquals(200, http.get("/api/v1/parcels?limit=100").status());
        Response emptyLimit = http.get("/api/v1/parcels?limit=");
        assertEquals(200, emptyLimit.status(), emptyLimit.body());
        assertEquals(20, emptyLimit.json().get("limit").intValue(), emptyLimit.body());
    }

    @Test
    void cursorsMustBeWellFormedAndOfTheRightKind() {
        // Proves: invalid_cursor for garbage, a cursor of the other kind, a non-positive or non-numeric sequence number.
        for (String cursor : List.of("not-a-cursor", cursor("l1:PP-000001"), cursor("h1:0"), cursor("h1:-4"),
                cursor("h1:abc"), cursor("x1:5"))) {
            expect(http.get("/api/v1/parcels/" + PARCEL + "/history?cursor=" + cursor), 400, "invalid_cursor", "history cursor=" + cursor);
        }
        for (String cursor : List.of("not-a-cursor", cursor("h1:3"), cursor("x1:PP-000001"))) {
            expect(http.get("/api/v1/parcels?cursor=" + cursor), 400, "invalid_cursor", "list cursor=" + cursor);
        }
    }

    @Test
    void statusFilterMustBeAnExactUpperCaseName() {
        // Proves: invalid_status for an unknown or lower-case name; an empty status means no filter.
        expect(http.get("/api/v1/parcels?status=SHIPPED"), 400, "invalid_status", "status=SHIPPED");
        expect(http.get("/api/v1/parcels?status=in_transit"), 400, "invalid_status", "status=in_transit");
        assertEquals(200, http.get("/api/v1/parcels?status=").status());
        assertEquals(200, http.get("/api/v1/parcels?status=DELIVERED").status());
    }

    @Test
    void deadlineHeaderMustBeBetweenOneAndFiveThousand() {
        // Proves: invalid_deadline for 0, 5001, negative and non-numeric X-Deadline-Ms (checked before any courier call).
        for (String value : List.of("0", "5001", "-1", "abc", "1.5")) {
            expect(http.get("/api/v1/parcels/" + PARCEL + "/eta", Map.of("X-Deadline-Ms", value)), 400, "invalid_deadline",
                    "X-Deadline-Ms: " + value);
        }
        assertEquals(0, COURIER.requests(), "an invalid deadline never reaches the courier");
    }

    @Test
    void theCourierTokenIsCheckedBeforeEverythingElse() {
        // Proves: a missing or wrong token is 401 unauthorized even with an invalid id or an invalid body; with the right
        // token the id is checked next.
        String path = "/api/v1/parcels/BAD-ID/events";
        expect(http.post(path, VALID_EVENT, Map.of()), 401, "unauthorized", "no token");
        expect(http.post(path, VALID_EVENT, Map.of("X-Courier-Token", "wrong-token-value-0000")), 401, "unauthorized", "wrong token");
        expect(http.post(path, VALID_EVENT, Map.of("X-Courier-Token", "x")), 401, "unauthorized", "short wrong token");
        expect(http.post("/api/v1/parcels/" + CREATED_PARCEL + "/events", "{not json", Map.of()), 401, "unauthorized",
                "no token, malformed body");
        expect(postEvent("BAD-ID", VALID_EVENT), 400, "invalid_parcel_id", "right token, bad id");
        assertEquals(383, trackingService.eventCount(), "no rejected request appended an event");
    }

    @Test
    void aValidEventIsCreatedThenReplayedWithoutAppending() {
        // Proves: 201 replayed false and the count grows by one; the same eventId with the same content is 200 replayed
        // true and appends nothing; the same eventId with other content is 409 event_id_reused.
        int before = http.get("/api/v1/parcels/" + CREATED_PARCEL + "/tracking").json().get("eventCount").intValue();
        Response created = postEvent(CREATED_PARCEL, VALID_EVENT);
        assertEquals(201, created.status(), created.body());
        assertFalse(created.json().get("replayed").booleanValue(), created.body());
        assertEquals("evt-test-0001", created.json().get("eventId").asString());
        assertEquals(before + 1, created.json().get("event").get("seq").intValue(), created.body());
        assertEquals(before + 1, http.get("/api/v1/parcels/" + CREATED_PARCEL + "/tracking").json().get("eventCount").intValue());

        Response replay = postEvent(CREATED_PARCEL, VALID_EVENT);
        assertEquals(200, replay.status(), replay.body());
        assertTrue(replay.json().get("replayed").booleanValue(), replay.body());
        assertEquals(before + 1, http.get("/api/v1/parcels/" + CREATED_PARCEL + "/tracking").json().get("eventCount").intValue());

        Response reused = postEvent(CREATED_PARCEL, eventBody("evt-test-0001", "IN_TRANSIT", "Birch Depot", "Scanned"));
        expect(reused, 409, "event_id_reused", "same eventId, different content");
    }

    @Test
    void fieldRuleViolationsAreInvalidRequest() {
        // Proves: missing, malformed, over-long and wrongly typed fields and unknown properties are 400 invalid_request.
        expectInvalidRequest("{\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\"}", "missing eventId");
        expectInvalidRequest("{\"eventId\":\"evt-test-0002\",\"location\":\"Aster Hub\"}", "missing status");
        expectInvalidRequest("{\"eventId\":\"evt-test-0002\",\"status\":\"IN_TRANSIT\"}", "missing location");
        expectInvalidRequest(eventBody("abc", "IN_TRANSIT", "Aster Hub", null), "eventId too short");
        expectInvalidRequest(eventBody("bad id!!!!", "IN_TRANSIT", "Aster Hub", null), "eventId with other characters");
        expectInvalidRequest(eventBody("e".repeat(65), "IN_TRANSIT", "Aster Hub", null), "eventId too long");
        expectInvalidRequest(eventBody("evt-test-0002", "IN_TRANSIT", "", null), "empty location");
        expectInvalidRequest(eventBody("evt-test-0002", "IN_TRANSIT", "Hub<script>", null), "location with markup characters");
        expectInvalidRequest(eventBody("evt-test-0002", "IN_TRANSIT", "L".repeat(61), null), "location too long");
        expectInvalidRequest(eventBody("evt-test-0002", "IN_TRANSIT", "Aster Hub", "n".repeat(201)), "note too long");
        expectInvalidRequest(eventBody("evt-test-0002", "IN_TRANSIT", "Aster Hub", "bell\\u0007"), "note with a control character");
        expectInvalidRequest(eventBody("evt-test-0002", "IN_TRANSIT", "Aster Hub", "line\\nbreak"), "note with a line break");
        expectInvalidRequest("{\"eventId\":12345678,\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\"}", "eventId is a number");
        expectInvalidRequest("{\"eventId\":\"evt-test-0002\",\"status\":7,\"location\":\"Aster Hub\"}", "status is a number");
        expectInvalidRequest("{\"eventId\":\"evt-test-0002\",\"status\":{\"a\":1},\"location\":\"Aster Hub\"}", "status is an object");
        expectInvalidRequest("{\"eventId\":\"evt-test-0002\",\"status\":\"IN_TRANSIT\",\"location\":null}", "location is null");
        expectInvalidRequest("{\"eventId\":\"evt-test-0002\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":5}",
                "note is a number");
        expectInvalidRequest("{\"eventId\":\"evt-test-0002\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"extra\":\"x\"}",
                "unknown property");
        expectInvalidRequest("[]", "body is an array");
        expectInvalidRequest("\"text\"", "body is a string");
        expectInvalidRequest("42", "body is a number");
        expectInvalidRequest("null", "body is null");
        assertEquals(0, trackingService.eventCount() - 383, "no rejected request appended an event");
    }

    @Test
    void statusNamesAndTransitionsAreChecked() {
        // Proves: an unknown or lower-case status name is 400 invalid_status; a valid name that may not follow is 409
        // invalid_transition (CREATED to DELIVERED, anything after DELIVERED).
        expect(postEvent(CREATED_PARCEL, eventBody("evt-test-0003", "TELEPORTED", "Aster Hub", null)), 400, "invalid_status",
                "unknown status");
        expect(postEvent(CREATED_PARCEL, eventBody("evt-test-0003", "in_transit", "Aster Hub", null)), 400, "invalid_status",
                "lower-case status");
        expect(postEvent(CREATED_PARCEL, eventBody("evt-test-0004", "DELIVERED", "Aster Hub", null)), 409, "invalid_transition",
                "CREATED to DELIVERED");
        expect(postEvent(DELIVERED_PARCEL, eventBody("evt-test-0005", "IN_TRANSIT", "Aster Hub", null)), 409, "invalid_transition",
                "after DELIVERED");
    }

    @Test
    void malformedJsonIsRejected() {
        // Proves: syntax errors and trailing garbage are 400 malformed_json (not invalid_request).
        expect(postEvent(CREATED_PARCEL, "{\"eventId\":"), 400, "malformed_json", "truncated");
        expect(postEvent(CREATED_PARCEL, "{not json}"), 400, "malformed_json", "not json");
        expect(postEvent(CREATED_PARCEL, VALID_EVENT + " trailing"), 400, "malformed_json", "trailing garbage");
        expect(postEvent(CREATED_PARCEL, VALID_EVENT + VALID_EVENT), 400, "malformed_json", "two documents");
        expect(postEvent(CREATED_PARCEL, "{\"eventId\":\"evt-test-0001\",\"eventId\":\"evt-test-0002\",\"status\":\"IN_TRANSIT\","
                + "\"location\":\"Aster Hub\"}"), 400, "malformed_json", "duplicate key (as in the MVC runtime)");
        expect(postEvent(CREATED_PARCEL, ""), 400, "malformed_json", "empty body");
    }

    @Test
    void onlyApplicationJsonIsAccepted() {
        // Proves: other media types are 415 unsupported_media_type (after the token and id checks); application/json with
        // a charset parameter is accepted.
        String path = "/api/v1/parcels/" + CREATED_PARCEL + "/events";
        expect(http.post(path, VALID_EVENT, Map.of("X-Courier-Token", TOKEN, "Content-Type", "text/plain")), 415,
                "unsupported_media_type", "text/plain");
        expect(http.post(path, VALID_EVENT, Map.of("X-Courier-Token", TOKEN, "Content-Type", "application/xml")), 415,
                "unsupported_media_type", "application/xml");
        expect(http.post(path, VALID_EVENT, Map.of("Content-Type", "text/plain")), 401, "unauthorized", "415 comes after 401");
        expect(http.post("/api/v1/parcels/BAD-ID/events", VALID_EVENT, Map.of("X-Courier-Token", TOKEN, "Content-Type", "text/plain")),
                400, "invalid_parcel_id", "415 comes after the id check");
        expect(http.post(path, VALID_EVENT, Map.of("X-Courier-Token", TOKEN, "Content-Type", "application/json; charset=ISO-8859-1")),
                415, "unsupported_media_type", "a charset other than UTF-8");
        Response accepted = http.post(path, VALID_EVENT, Map.of("X-Courier-Token", TOKEN, "Content-Type", "application/json; charset=UTF-8"));
        assertEquals(201, accepted.status(), accepted.body());
    }

    @Test
    void aChunkedBodyWithoutContentLengthIs411() throws IOException {
        // Proves: a POST under /api/v1/ without Content-Length (chunked transfer, raw socket) is 411 length_required.
        String request = "POST /api/v1/parcels/" + CREATED_PARCEL + "/events HTTP/1.1\r\n"
                + "Host: 127.0.0.1\r\n"
                + "X-Courier-Token: " + TOKEN + "\r\n"
                + "Content-Type: application/json\r\n"
                + "Transfer-Encoding: chunked\r\n"
                + "\r\n"
                + "5\r\nhello\r\n0\r\n\r\n";
        String response = RawHttp.roundTrip(port, request, 5_000);
        assertEquals(411, RawHttp.statusOf(response), response);
        assertTrue(response.contains("length_required"), response);
        assertTrue(response.toLowerCase().contains("x-request-id:"), response);
    }

    @Test
    void theBodyLimitIsExactlySixteenKilobytes() {
        // Proves: a declared length of 16385 bytes is 413 payload_too_large (even without a token: the limit is checked
        // first); a body of exactly 16384 bytes passes the limit and is then judged on content (note too long: 400).
        String prefix = "{\"eventId\":\"evt-test-0006\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":\"";
        String exact = prefix + "a".repeat(16384 - prefix.length() - 2) + "\"}";
        assertEquals(16384, exact.length());
        String over = prefix + "a".repeat(16385 - prefix.length() - 2) + "\"}";
        assertEquals(16385, over.length());

        expect(postEvent(CREATED_PARCEL, over), 413, "payload_too_large", "16385 bytes");
        expect(http.post("/api/v1/parcels/" + CREATED_PARCEL + "/events", over, Map.of()), 413, "payload_too_large",
                "16385 bytes without token");
        expect(postEvent(CREATED_PARCEL, exact), 400, "invalid_request", "16384 bytes pass the limit");
    }
}
`````

## `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/support/AbstractReactiveTest.java`

`````java
package com.senior.parcelpath.reactive.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.senior.parcelpath.core.service.TrackingService;

/**
 * Shared base of the lab-mode tests of tracking-reactive. The concrete classes declare {@code @SpringBootTest} themselves
 * (same property set, so Spring caches one context for all of them): lab mode on, the test courier token, and the courier base
 * URL pointed at the one {@link FakeCourier} of this JVM (a static, started before any context). Before every test the fixture,
 * the lab statistics and the fake courier are reset, so tests do not depend on each other or on their order.
 */
public abstract class AbstractReactiveTest {

    /** Test constant (not a secret): the courier token of the test contexts. */
    public static final String TOKEN = "test-courier-token-0001";
    /** Property switching lab mode on. */
    public static final String LAB_ON = "parcelpath.lab.enabled=true";
    /** Property that configures {@link #TOKEN}. */
    public static final String TOKEN_PROPERTY = "parcelpath.courier-token=" + TOKEN;
    /** The special parcel with 45 events, IN_TRANSIT, courier CR-01. */
    public static final String PARCEL = "PP-000050";

    /** One fake courier for the whole test JVM; contexts that point at it are shared. */
    protected static final FakeCourier COURIER = FakeCourier.start();

    @DynamicPropertySource
    static void courierProperties(DynamicPropertyRegistry registry) {
        registry.add("parcelpath.courier.base-url", COURIER::baseUrl);
    }

    @LocalServerPort
    protected int port;

    @Autowired
    protected TrackingService trackingService;

    protected HttpSupport http;

    @BeforeEach
    protected void resetState() {
        http = new HttpSupport(port);
        trackingService.reset();
        COURIER.reset();
        assertEquals(200, http.post("/lab/stats/reset", "", Map.of()).status(), "lab stats reset must work in lab mode");
    }

    /** {@code GET /lab/stats?format=flat} parsed into a path to value map. */
    protected Map<String, String> flatStats() {
        HttpSupport.Response response = http.get("/lab/stats?format=flat");
        assertEquals(200, response.status(), response.body());
        Map<String, String> values = new HashMap<>();
        for (String line : response.body().split("\n")) {
            int eq = line.indexOf('=');
            if (eq > 0) {
                values.put(line.substring(0, eq), line.substring(eq + 1));
            }
        }
        return values;
    }

    /** A numeric statistic of the flat format (0 when absent). */
    protected long stat(String key) {
        String value = flatStats().get(key);
        return value == null || value.isEmpty() ? 0 : Long.parseLong(value);
    }

    /** Event body with every field; a null note is left out. */
    protected static String eventBody(String eventId, String status, String location, String note) {
        StringBuilder body = new StringBuilder("{\"eventId\":\"").append(eventId).append("\",\"status\":\"").append(status)
                .append("\",\"location\":\"").append(location).append('"');
        if (note != null) {
            body.append(",\"note\":\"").append(note).append('"');
        }
        return body.append('}').toString();
    }

    /** POST an event with the test token. */
    protected HttpSupport.Response postEvent(String parcelId, String body) {
        return http.post("/api/v1/parcels/" + parcelId + "/events", body, Map.of("X-Courier-Token", TOKEN));
    }
}
`````

## `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/support/FakeCourier.java`

`````java
package com.senior.parcelpath.reactive.support;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import com.senior.parcelpath.core.domain.ParcelId;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * A fake courier-planning service for the tests: a JDK {@link HttpServer} on an ephemeral loopback port with a settable delay,
 * a failure mode and an abort counter. Its own copy for this module (the real simulator is a separate module).
 *
 * <p>Answer: {@code GET /courier/{courierId}/eta?parcel=PP-000050} gives
 * {@code {"courierId":"CR-01","parcelId":"PP-000050","etaMinutes":N}} with {@code N = 15 + (parcelIndex * 7) % 165}, after
 * sleeping {@code delayMs}. The body is written in two halves with a short pause between them: a client that disconnected
 * while the courier was still thinking makes the second write fail with an {@link IOException} (a first write to a closed
 * socket can still succeed locally), which is counted as {@code aborted} (check C-11 on the JDK server).
 */
public final class FakeCourier implements AutoCloseable {

    /** What the next answers look like. */
    public enum Mode {
        /** Valid ETA JSON. */
        OK,
        /** HTTP 500 with a JSON error body. */
        FAIL_500,
        /** HTTP 200 whose body is not the expected shape (no etaMinutes). */
        BAD_SHAPE
    }

    private final HttpServer server;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final AtomicLong requests = new AtomicLong();
    private final AtomicLong completed = new AtomicLong();
    private final AtomicLong aborted = new AtomicLong();
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicInteger generation = new AtomicInteger();
    private volatile long delayMs;
    private volatile Mode mode = Mode.OK;
    private volatile String lastRequestId;
    private volatile String lastDeadlineHeader;

    private FakeCourier() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByAddress(new byte[] {127, 0, 0, 1}), 0), 0);
        server.createContext("/courier/", this::handle);
        server.setExecutor(executor);
        server.start();
    }

    /** Starts a fake courier on an ephemeral port. */
    public static FakeCourier start() {
        try {
            return new FakeCourier();
        } catch (IOException e) {
            throw new UncheckedIOException("cannot start the fake courier", e);
        }
    }

    public int port() {
        return server.getAddress().getPort();
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + port();
    }

    public void setDelayMs(long delayMs) {
        this.delayMs = delayMs;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public long requests() {
        return requests.get();
    }

    public long completed() {
        return completed.get();
    }

    public long aborted() {
        return aborted.get();
    }

    public String lastRequestId() {
        return lastRequestId;
    }

    public String lastDeadlineHeader() {
        return lastDeadlineHeader;
    }

    /** Back to delay 0, mode OK, counters zero. */
    public void reset() {
        generation.incrementAndGet();
        delayMs = 0;
        mode = Mode.OK;
        requests.set(0);
        completed.set(0);
        aborted.set(0);
        lastRequestId = null;
        lastDeadlineHeader = null;
    }

    private void handle(HttpExchange exchange) throws IOException {
        requests.incrementAndGet();
        inFlight.incrementAndGet();
        // A handler that outlives a reset() (a call abandoned by the runtime that is still sleeping) must not touch the
        // counters of the next test: it only counts while the generation it started in is still the current one.
        int generationAtStart = generation.get();
        try (exchange) {
            lastRequestId = exchange.getRequestHeaders().getFirst("X-Request-Id");
            lastDeadlineHeader = exchange.getRequestHeaders().getFirst("X-Deadline-Ms");
            String[] segments = exchange.getRequestURI().getPath().split("/");
            String courierId = segments.length > 2 ? segments[2] : "CR-00";
            String parcelId = queryParcel(exchange.getRequestURI().getRawQuery());
            long delay = delayMs;
            if (delay > 0) {
                try {
                    // The delay IS the slow dependency under test; it runs on a virtual thread of this fake.
                    Thread.sleep(delay);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
            Mode current = mode;
            if (current == Mode.FAIL_500) {
                respond(exchange, generationAtStart, 500,
                        "{\"status\":500,\"error\":\"internal_error\",\"message\":\"fake failure\"}");
            } else if (current == Mode.BAD_SHAPE) {
                respond(exchange, generationAtStart, 200,
                        "{\"courierId\":\"" + courierId + "\",\"parcelId\":\"" + parcelId + "\"}");
            } else {
                int eta = 15 + (ParcelId.index(parcelId) * 7) % 165;
                respond(exchange, generationAtStart, 200,
                        "{\"courierId\":\"" + courierId + "\",\"parcelId\":\"" + parcelId + "\",\"etaMinutes\":" + eta + "}");
            }
        } finally {
            inFlight.decrementAndGet();
        }
    }

    private void respond(HttpExchange exchange, int generationAtStart, int status, String body) {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        int half = bytes.length / 2;
        try {
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, 0);
            OutputStream out = exchange.getResponseBody();
            out.write(bytes, 0, half);
            out.flush();
            try {
                // Gives a disconnected client's RST time to arrive so that the second write fails (see class comment).
                Thread.sleep(80);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            out.write(bytes, half, bytes.length - half);
            out.flush();
            if (generationAtStart == generation.get()) {
                completed.incrementAndGet();
            }
        } catch (IOException e) {
            if (generationAtStart == generation.get()) {
                aborted.incrementAndGet();
            }
        }
    }

    private static String queryParcel(String rawQuery) {
        if (rawQuery != null) {
            for (String pair : rawQuery.split("&")) {
                if (pair.startsWith("parcel=")) {
                    return pair.substring("parcel=".length());
                }
            }
        }
        return "PP-000001";
    }

    @Override
    public void close() {
        server.stop(0);
        executor.shutdownNow();
    }
}
`````

## `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/support/HttpSupport.java`

`````java
package com.senior.parcelpath.reactive.support;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Minimal blocking HTTP client for the tests (java.net.http, HTTP/1.1, loopback only, every call has a timeout). The checked
 * exceptions of {@link HttpClient} are converted to unchecked ones so helpers can be used inside lambdas. One instance can be
 * shared by many threads.
 */
public final class HttpSupport {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    /** Status, body and headers of one response. */
    public record Response(int status, String body, Map<String, List<String>> headers) {

        /** First value of a header (case-insensitive name) or null. */
        public String header(String name) {
            for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(name) && !entry.getValue().isEmpty()) {
                    return entry.getValue().get(0);
                }
            }
            return null;
        }

        public boolean bodyContains(String fragment) {
            return body.contains(fragment);
        }

        /** The body parsed as a JSON tree (fails the test with an exception when it is not JSON). */
        public JsonNode json() {
            return MAPPER.readTree(body);
        }

        /** The {@code error} code of a contract error body. */
        public String errorCode() {
            return json().get("error").asString();
        }
    }

    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final String base;

    public HttpSupport(int port) {
        this.base = "http://127.0.0.1:" + port;
    }

    public String baseUrl() {
        return base;
    }

    public Response get(String path) {
        return send("GET", path, null, Map.of());
    }

    public Response get(String path, Map<String, String> headers) {
        return send("GET", path, null, headers);
    }

    public Response post(String path, String body, Map<String, String> headers) {
        return send("POST", path, body, headers);
    }

    /**
     * Sends any method; a non-null body is sent as {@code application/json} unless the caller passes its own
     * {@code Content-Type} (caller headers replace the default).
     */
    public Response send(String method, String path, String body, Map<String, String> headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(DEFAULT_TIMEOUT);
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(body));
            builder.setHeader("Content-Type", "application/json");
        }
        headers.forEach(builder::setHeader);
        try {
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return new Response(response.statusCode(), response.body(), response.headers().map());
        } catch (IOException e) {
            throw new UncheckedIOException(method + " " + path + " failed: " + e, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(method + " " + path + " was interrupted", e);
        }
    }
}
`````

## `backend/tracking-reactive/src/test/java/com/senior/parcelpath/reactive/support/RawHttp.java`

`````java
package com.senior.parcelpath.reactive.support;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Raw socket helpers for the cases the JDK HttpClient cannot produce (a chunked request without Content-Length) or must not
 * hide (closing a connection while the server is still working). Loopback only; every read has a timeout.
 */
public final class RawHttp {

    private static final Pattern CONTENT_LENGTH = Pattern.compile("(?im)^content-length:\\s*(\\d+)\\s*$");

    private RawHttp() {
    }

    /** Opens a connection to 127.0.0.1:port with a read timeout. */
    public static Socket connect(int port, int readTimeoutMs) throws IOException {
        Socket socket = new Socket();
        socket.connect(new InetSocketAddress("127.0.0.1", port), 3_000);
        socket.setSoTimeout(readTimeoutMs);
        return socket;
    }

    /** Writes the text (ISO-8859-1) and flushes. */
    public static void send(Socket socket, String text) throws IOException {
        OutputStream out = socket.getOutputStream();
        out.write(text.getBytes(StandardCharsets.ISO_8859_1));
        out.flush();
    }

    /**
     * Sends one request and reads one response: until the header block is complete and Content-Length bytes of body arrived
     * (the error and JSON bodies of this API always carry a Content-Length), or until EOF or the read timeout.
     */
    public static String roundTrip(int port, String request, int readTimeoutMs) throws IOException {
        try (Socket socket = connect(port, readTimeoutMs)) {
            send(socket, request);
            InputStream in = socket.getInputStream();
            ByteArrayOutputStream collected = new ByteArrayOutputStream();
            byte[] chunk = new byte[2048];
            try {
                while (true) {
                    int read = in.read(chunk);
                    if (read < 0) {
                        break;
                    }
                    collected.write(chunk, 0, read);
                    if (complete(collected.toString(StandardCharsets.ISO_8859_1))) {
                        break;
                    }
                }
            } catch (SocketTimeoutException e) {
                // return whatever arrived
            }
            return collected.toString(StandardCharsets.ISO_8859_1);
        }
    }

    private static boolean complete(String text) {
        int headerEnd = text.indexOf("\r\n\r\n");
        if (headerEnd < 0) {
            return false;
        }
        Matcher matcher = CONTENT_LENGTH.matcher(text.substring(0, headerEnd + 2));
        if (!matcher.find()) {
            return false;
        }
        return text.length() - (headerEnd + 4) >= Integer.parseInt(matcher.group(1));
    }

    /** The status code of the first line of a raw response, or -1 when there is none. */
    public static int statusOf(String response) {
        if (response == null || !response.startsWith("HTTP/")) {
            return -1;
        }
        String[] parts = response.split(" ", 3);
        if (parts.length < 2) {
            return -1;
        }
        try {
            return Integer.parseInt(parts[1].trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
`````

