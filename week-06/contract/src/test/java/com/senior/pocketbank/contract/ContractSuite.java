package com.senior.pocketbank.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.pocketbank.contract.ContractClient.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * Shared black-box contract suite of the PocketBank Architecture Lab (role: the one executable definition of the HTTP
 * contract of brief section 3, run once per variant).
 *
 * <p>The suite talks to a running server only through HTTP ({@link ContractClient}); it never starts Spring and has no
 * Spring import. A variant provides the server through two methods: {@link #baseUrl()} and {@link #expectedVariant()}.
 * Every test starts from the fixture (two accounts with 100000 minor units each, no transfers) because
 * {@code @BeforeEach} calls {@code POST /lab/reset}; the lab endpoints therefore must be enabled
 * ({@code pocketbank.lab.enabled=true}). {@code @AfterEach} disarms the injected failure.
 *
 * <p>Only status and the {@code error} code are compared for failures; message texts are variant-specific by design
 * (brief section 3). Field ORDER is asserted on the raw text because the contract fixes it. GENERATED / NOT EXECUTED.
 */
public abstract class ContractSuite {

    private static final String API = "/api/v1";
    private static final String TRANSFERS = API + "/transfers";
    private static final String ACC_A = "ACC-A";
    private static final String ACC_B = "ACC-B";
    /** An account id of valid format that is not in the fixture. */
    private static final String ACC_Z = "ACC-Z";
    private static final long FIXTURE_BALANCE = 100000L;
    private static final long FIXTURE_TOTAL = 200000L;
    private static final String VALID_KEY = "contract-key-0001";

    private static final Pattern TRANSFER_ID = Pattern.compile("^TRF-[0-9]{6}$");
    private static final Pattern TIMESTAMP =
            Pattern.compile("^[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z$");

    private static final List<String> ERROR_FIELDS = List.of("status", "error", "message");
    private static final List<String> ACCOUNT_FIELDS = List.of("id", "holder", "currency", "balanceMinor");
    private static final List<String> ENTRY_FIELDS = List.of("transferId", "direction", "amountMinor", "balanceAfterMinor");
    private static final List<String> TRANSFER_FIELDS = List.of("transferId", "fromAccount", "toAccount", "amountMinor",
            "status", "fromBalanceMinor", "toBalanceMinor", "createdAt");
    private static final List<String> AUDIT_FIELDS = List.of("accounts", "totalMinor", "openingTotalMinor", "balanced",
            "transfers", "ledgerEntries");
    private static final List<String> LAB_INFO_FIELDS = List.of("variant", "persistence", "transactionPlacement",
            "failureAt", "labEnabled");

    /** The transactionPlacement texts fixed by the shared names of the project. */
    private static final Map<String, String> PLACEMENT = Map.of(
            "layered", "declarative @Transactional on the service layer",
            "clean", "use case calls the TransactionBoundary port (owned by the use-case ring)",
            "hexagonal", "decorator on the input port, applied in the composition root",
            "onion", "application service uses the UnitOfWork interface owned by the domain ring");

    private ContractClient http;

    /** Base URL of the server under test, for example {@code http://127.0.0.1:20602}. */
    protected abstract String baseUrl();

    /** The variant name the server must report in {@code /lab/info}: layered, clean, hexagonal or onion. */
    protected abstract String expectedVariant();

    @BeforeEach
    protected void resetToFixture() {
        http = new ContractClient(baseUrl());
        Response reset = http.post("/lab/reset", null, Map.of());
        assertEquals(200, reset.status(), "POST /lab/reset must answer 200 (is lab mode enabled?): " + reset.body());
        assertEquals("NONE", setFailure("NONE"), "the failure point must be NONE at the start of a test");
    }

    @AfterEach
    protected void disarmFailure() {
        if (http != null) {
            http.post("/lab/failure?at=NONE", null, Map.of());
        }
    }

    // ------------------------------------------------------------------------------------------------ reads

    @Test
    void initialFixtureHasTwoAccountsInIdOrder() {
        Response r = http.get(API + "/accounts");
        assertEquals(200, r.status(), r.body());
        JsonNode root = Json.tree(r.body());
        assertEquals(List.of("accounts"), Json.names(root), "accounts list body fields");
        JsonNode accounts = root.path("accounts");
        assertTrue(accounts.isArray(), "accounts must be an array");
        assertEquals(2, accounts.size(), "the fixture has exactly two accounts");
        assertAccount(accounts.path(0), ACC_A, "Asha Rao", FIXTURE_BALANCE);
        assertAccount(accounts.path(1), ACC_B, "Bala Iyer", FIXTURE_BALANCE);
        assertRawOrder(r.body(), List.of("id", "holder", "currency", "balanceMinor"), "account fields in the raw text");
    }

    @Test
    void accountByIdReturnsOneAccountObject() {
        Response a = http.get(API + "/accounts/ACC-A");
        assertEquals(200, a.status(), a.body());
        assertAccount(Json.tree(a.body()), ACC_A, "Asha Rao", FIXTURE_BALANCE);
        assertRawOrder(a.body(), ACCOUNT_FIELDS, "single account fields in the raw text");
        Response b = http.get(API + "/accounts/ACC-B");
        assertEquals(200, b.status(), b.body());
        assertAccount(Json.tree(b.body()), ACC_B, "Bala Iyer", FIXTURE_BALANCE);
    }

    @Test
    void invalidAccountIdAnswers400() {
        String tooLong = "A".repeat(33);
        for (String id : List.of("bad_id", tooLong)) {
            assertError(http.get(API + "/accounts/" + id), 400, "invalid_account_id", "GET account " + id);
            assertError(http.get(API + "/accounts/" + id + "/ledger"), 400, "invalid_account_id", "GET ledger " + id);
        }
    }

    @Test
    void unknownAccountAnswers404() {
        assertError(http.get(API + "/accounts/ACC-Z"), 404, "account_not_found", "GET unknown account");
        assertError(http.get(API + "/accounts/ACC-Z/ledger"), 404, "account_not_found", "GET unknown ledger");
    }

    @Test
    void ledgerIsEmptyBeforeAnyTransfer() {
        for (String id : List.of(ACC_A, ACC_B)) {
            Response r = http.get(API + "/accounts/" + id + "/ledger");
            assertEquals(200, r.status(), r.body());
            JsonNode root = Json.tree(r.body());
            assertEquals(List.of("accountId", "entries"), Json.names(root), "ledger body fields");
            assertEquals(id, Json.str(root, "accountId"), "ledger accountId");
            assertTrue(root.path("entries").isArray(), "entries must be an array");
            assertEquals(0, root.path("entries").size(), "no entries before a transfer for " + id);
        }
    }

    @Test
    void ledgerHoldsDebitAndCreditWithBalanceAfterOldestFirst() {
        String firstId = Json.str(Json.tree(transfer(key("ledger1"), ACC_A, ACC_B, 10000).body()), "transferId");
        String secondId = Json.str(Json.tree(transfer(key("ledger2"), ACC_B, ACC_A, 2500).body()), "transferId");

        Response ra = http.get(API + "/accounts/ACC-A/ledger");
        assertEquals(200, ra.status(), ra.body());
        assertRawOrder(ra.body(), List.of("accountId", "entries", "transferId", "direction", "amountMinor",
                "balanceAfterMinor"), "ledger fields in the raw text");
        JsonNode entriesA = Json.tree(ra.body()).path("entries");
        assertEquals(2, entriesA.size(), "ACC-A has two entries");
        assertEntry(entriesA.path(0), firstId, "DEBIT", 10000L, 90000L);
        assertEntry(entriesA.path(1), secondId, "CREDIT", 2500L, 92500L);

        JsonNode entriesB = Json.tree(http.get(API + "/accounts/ACC-B/ledger").body()).path("entries");
        assertEquals(2, entriesB.size(), "ACC-B has two entries");
        assertEntry(entriesB.path(0), firstId, "CREDIT", 10000L, 110000L);
        assertEntry(entriesB.path(1), secondId, "DEBIT", 2500L, 107500L);
    }

    // ------------------------------------------------------------------------------------------ transfers

    @Test
    void standardTransferCreatesWithExactBodyAndMovesMoney() {
        Response r = transfer(key("standard"), ACC_A, ACC_B, 10000);
        assertEquals(201, r.status(), r.body());
        assertNotEquals("true", r.header("Idempotent-Replay"), "a first execution is not a replay");
        JsonNode body = Json.tree(r.body());
        assertEquals(TRANSFER_FIELDS, Json.names(body), "transfer body fields and their order");
        assertRawOrder(r.body(), TRANSFER_FIELDS, "transfer fields in the raw text");
        assertEquals(ACC_A, Json.str(body, "fromAccount"));
        assertEquals(ACC_B, Json.str(body, "toAccount"));
        assertEquals(10000L, Json.num(body, "amountMinor"));
        assertEquals("COMPLETED", Json.str(body, "status"));
        assertEquals(90000L, Json.num(body, "fromBalanceMinor"));
        assertEquals(110000L, Json.num(body, "toBalanceMinor"));
        assertBalances(90000L, 110000L, "after the standard transfer");
    }

    @Test
    void transferIdsFollowTheSequenceAndCreatedAtIsUtcSeconds() {
        JsonNode first = Json.tree(transfer(key("seq1"), ACC_A, ACC_B, 100).body());
        JsonNode second = Json.tree(transfer(key("seq2"), ACC_A, ACC_B, 100).body());
        String firstId = Json.str(first, "transferId");
        assertNotNull(firstId, "transferId present");
        assertTrue(TRANSFER_ID.matcher(firstId).matches(), "transferId must match ^TRF-[0-9]{6}$ but was " + firstId);
        assertEquals("TRF-000001", firstId, "the first transfer after a reset is TRF-000001");
        assertEquals("TRF-000002", Json.str(second, "transferId"), "the second transfer is TRF-000002");
        String createdAt = Json.str(first, "createdAt");
        assertNotNull(createdAt, "createdAt present");
        assertTrue(TIMESTAMP.matcher(createdAt).matches(),
                "createdAt must be UTC ISO-8601 with seconds and Z but was " + createdAt);
    }

    @Test
    void transferCanBeReadBackById() {
        Response created = transfer(key("readback"), ACC_A, ACC_B, 10000);
        String id = Json.str(Json.tree(created.body()), "transferId");
        Response r = http.get(TRANSFERS + "/" + id);
        assertEquals(200, r.status(), r.body());
        assertEquals(Json.tree(created.body()), Json.tree(r.body()), "GET /transfers/{id} returns the 201 object");
        assertRawOrder(r.body(), TRANSFER_FIELDS, "stored transfer fields in the raw text");
    }

    @Test
    void unknownTransferIdAnswers404() {
        assertError(http.get(TRANSFERS + "/TRF-999999"), 404, "transfer_not_found", "unknown transfer id");
    }

    @Test
    void illFormedTransferIdAnswers404() {
        transfer(key("illformed"), ACC_A, ACC_B, 100);
        for (String id : List.of("abc", "TRF-12345", "TRF-1234567", "trf-000001", "TRF-00000a")) {
            assertError(http.get(TRANSFERS + "/" + id), 404, "transfer_not_found", "ill-formed transfer id " + id);
        }
    }

    // ---------------------------------------------------------------------------------------- idempotency

    @Test
    void replayAnswers200WithTheStoredBodyAndMovesNoMoney() {
        String key = key("replay");
        Response first = transfer(key, ACC_A, ACC_B, 10000);
        assertEquals(201, first.status(), first.body());
        Response replay = transfer(key, ACC_A, ACC_B, 10000);
        assertEquals(200, replay.status(), replay.body());
        assertEquals("true", replay.header("Idempotent-Replay"), "replay header");
        assertEquals(first.body(), replay.body(), "a replay returns the SAME stored body");
        assertBalances(90000L, 110000L, "a replay moves no money");
        assertAudit(1, "after one transfer and one replay");
        assertEquals(1, ledgerSize(ACC_A), "a replay writes no second ledger entry");
    }

    @Test
    void replayIsDecidedByTheRequestNotByItsText() {
        String key = key("fingerprint");
        Response first = transfer(key, ACC_A, ACC_B, 10000);
        assertEquals(201, first.status(), first.body());
        String reordered = "{ \"amountMinor\" : 10000, \"toAccount\":\"ACC-B\",\n \"fromAccount\":\"ACC-A\" }";
        Response replay = http.post(TRANSFERS, reordered, Map.of("Idempotency-Key", key));
        assertEquals(200, replay.status(), replay.body());
        assertEquals("true", replay.header("Idempotent-Replay"), "replay header");
        assertEquals(first.body(), replay.body(), "same request, different text: still the stored body");
        assertBalances(90000L, 110000L, "reordered replay moves no money");
    }

    @Test
    void replayWinsOverInsufficientFundsOfTheLaterState() {
        String key = key("replayfunds");
        Response first = transfer(key, ACC_A, ACC_B, 100000);
        assertEquals(201, first.status(), first.body());
        assertBalances(0L, 200000L, "ACC-A emptied");
        Response replay = transfer(key, ACC_A, ACC_B, 100000);
        assertEquals(200, replay.status(), "the idempotency lookup comes before the funds check: " + replay.body());
        assertEquals(first.body(), replay.body(), "stored body returned");
        assertBalances(0L, 200000L, "replay moves no money");
    }

    @Test
    void keyReusedWithAnotherRequestAnswers422() {
        String key = key("reuse");
        assertEquals(201, transfer(key, ACC_A, ACC_B, 10000).status(), "first use of the key");
        assertError(transfer(key, ACC_A, ACC_B, 5000), 422, "idempotency_key_reused", "other amount");
        assertError(transfer(key, ACC_B, ACC_A, 10000), 422, "idempotency_key_reused", "other direction");
        assertBalances(90000L, 110000L, "reuse moves no money");
        assertAudit(1, "after rejected key reuse");
    }

    @Test
    void missingIdempotencyKeyAnswers400() {
        Response r = http.post(TRANSFERS, transferBody(ACC_A, ACC_B, 10000), Map.of());
        assertError(r, 400, "idempotency_key_required", "no Idempotency-Key header");
        assertBalances(FIXTURE_BALANCE, FIXTURE_BALANCE, "a request without a key moves no money");
    }

    @Test
    void invalidIdempotencyKeyAnswers400() {
        List<String> badKeys = List.of("short77", "k".repeat(65), "has space key", "bad/slash/key1", "semi;colon;key1");
        for (String badKey : badKeys) {
            Response r = http.post(TRANSFERS, transferBody(ACC_A, ACC_B, 10000), Map.of("Idempotency-Key", badKey));
            assertError(r, 400, "invalid_idempotency_key", "key '" + badKey + "'");
        }
        assertBalances(FIXTURE_BALANCE, FIXTURE_BALANCE, "invalid keys move no money");
    }

    @Test
    void idempotencyKeyOfEightAndSixtyFourCharactersIsValid() {
        assertEquals(201, transfer("exactly8", ACC_A, ACC_B, 1000).status(), "8-character key");
        assertEquals(201, transfer("A.b_c-1".repeat(9) + "x", ACC_A, ACC_B, 1000).status(), "64-character key");
        assertBalances(98000L, 102000L, "two small transfers");
    }

    // ---------------------------------------------------------------------------------- request validation

    @Test
    void malformedJsonAnswers400InvalidRequest() {
        assertInvalidRequest("truncated object", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000");
        assertInvalidRequest("unquoted names", "{fromAccount:\"ACC-A\"}");
        assertInvalidRequest("not json", "not json");
        assertInvalidRequest("trailing comma", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,}");
        assertUntouched("malformed JSON");
    }

    @Test
    void trailingTokenAnswers400InvalidRequest() {
        String valid = transferBody(ACC_A, ACC_B, 10000);
        assertInvalidRequest("second object after the first", valid + " {}");
        assertInvalidRequest("garbage after the object", valid + " x");
        assertInvalidRequest("object written twice", valid + valid);
        assertUntouched("trailing token");
    }

    @Test
    void unknownPropertyAnswers400InvalidRequest() {
        assertInvalidRequest("extra string property",
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"note\":\"hi\"}");
        assertInvalidRequest("misspelled property",
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"amount\":1}");
        assertUntouched("unknown property");
    }

    @Test
    void duplicatePropertyAnswers400InvalidRequest() {
        assertInvalidRequest("duplicate fromAccount",
                "{\"fromAccount\":\"ACC-A\",\"fromAccount\":\"ACC-B\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
        assertInvalidRequest("duplicate amountMinor",
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,\"amountMinor\":10000}");
        assertUntouched("duplicate property");
    }

    @Test
    void wrongTypedValuesAnswer400InvalidRequest() {
        assertInvalidRequest("string amount", rawBody("\"ACC-A\"", "\"ACC-B\"", "\"10000\""));
        assertInvalidRequest("fractional amount", rawBody("\"ACC-A\"", "\"ACC-B\"", "100.5"));
        assertInvalidRequest("exponent amount", rawBody("\"ACC-A\"", "\"ACC-B\"", "1e3"));
        assertInvalidRequest("amount beyond long (20 digits)", rawBody("\"ACC-A\"", "\"ACC-B\"", "99999999999999999999"));
        assertInvalidRequest("amount just beyond long", rawBody("\"ACC-A\"", "\"ACC-B\"", "9223372036854775808"));
        assertInvalidRequest("boolean amount", rawBody("\"ACC-A\"", "\"ACC-B\"", "true"));
        assertInvalidRequest("null amount", rawBody("\"ACC-A\"", "\"ACC-B\"", "null"));
        assertInvalidRequest("array amount", rawBody("\"ACC-A\"", "\"ACC-B\"", "[10000]"));
        assertInvalidRequest("numeric fromAccount", rawBody("5", "\"ACC-B\"", "10000"));
        assertInvalidRequest("null toAccount", rawBody("\"ACC-A\"", "null", "10000"));
        assertInvalidRequest("object fromAccount", rawBody("{}", "\"ACC-B\"", "10000"));
        assertUntouched("wrong typed values");
    }

    @Test
    void missingFieldAnswers400InvalidRequest() {
        assertInvalidRequest("no fromAccount", "{\"toAccount\":\"ACC-B\",\"amountMinor\":10000}");
        assertInvalidRequest("no toAccount", "{\"fromAccount\":\"ACC-A\",\"amountMinor\":10000}");
        assertInvalidRequest("no amountMinor", "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\"}");
        assertInvalidRequest("empty object", "{}");
        assertUntouched("missing field");
    }

    @Test
    void emptyAndNonObjectBodiesAnswer400InvalidRequest() {
        assertInvalidRequest("empty body", "");
        assertInvalidRequest("whitespace only body", "   ");
        assertInvalidRequest("array body", "[]");
        assertInvalidRequest("number body", "12");
        assertInvalidRequest("null body", "null");
        assertInvalidRequest("string body", "\"text\"");
        assertUntouched("empty or non-object body");
    }

    @Test
    void malformedBodyIsJudgedBeforeTheIdempotencyKey() {
        Response badKey = http.post(TRANSFERS, "{bad", Map.of("Idempotency-Key", "x"));
        assertError(badKey, 400, "invalid_request", "bad body and invalid key");
        Response noKey = http.post(TRANSFERS, "{bad", Map.of());
        assertError(noKey, 400, "invalid_request", "bad body and missing key");
    }

    @Test
    void amountOutsideOneToHundredMillionAnswers422InvalidAmount() {
        for (long amount : new long[] {0L, -1L, 100000001L, Long.MIN_VALUE}) {
            assertError(transfer(key("amount"), ACC_A, ACC_B, amount), 422, "invalid_amount", "amount " + amount);
        }
        assertUntouched("invalid amounts");
    }

    @Test
    void amountBoundariesAreInclusive() {
        assertEquals(201, transfer(key("minimum"), ACC_A, ACC_B, 1).status(), "amount 1 is valid");
        Response max = transfer(key("maximum"), ACC_A, ACC_B, 100000000L);
        assertError(max, 422, "insufficient_funds", "amount 100000000 passes the range check and fails on funds");
        assertBalances(99999L, 100001L, "only the minimum transfer happened");
    }

    @Test
    void sameAccountAnswers422() {
        assertError(transfer(key("same1"), ACC_A, ACC_A, 100), 422, "same_account", "ACC-A to ACC-A");
        assertError(transfer(key("same2"), ACC_B, ACC_B, 100), 422, "same_account", "ACC-B to ACC-B");
        assertUntouched("same account");
    }

    @Test
    void checksRunInTheDocumentedOrder() {
        assertError(http.post(TRANSFERS, transferBody(ACC_A, ACC_B, 0), Map.of("Idempotency-Key", "x")),
                400, "invalid_idempotency_key", "key is judged before the amount");
        assertError(http.post(TRANSFERS, transferBody(ACC_A, ACC_B, 0), Map.of()),
                400, "idempotency_key_required", "a missing key is judged before the amount");
        assertError(transfer(key("order1"), ACC_A, ACC_A, 0), 422, "invalid_amount", "amount before same account");
        assertError(transfer(key("order2"), ACC_Z, ACC_B, 0), 422, "invalid_amount", "amount before existence");
        assertError(transfer(key("order3"), ACC_Z, ACC_Z, 100), 422, "same_account", "same account before existence");
        assertError(transfer(key("order4"), ACC_A, ACC_Z, 100000000L), 404, "account_not_found",
                "existence before funds");
        assertUntouched("order of checks");
    }

    // -------------------------------------------------------------------------------- business failures

    @Test
    void unknownFromAccountAnswers404() {
        assertError(transfer(key("from1"), ACC_Z, ACC_B, 100), 404, "account_not_found", "unknown from");
        assertError(transfer(key("from2"), "bad_id", ACC_B, 100), 404, "account_not_found",
                "from id that does not match the account regex");
        assertUntouched("unknown from account");
    }

    @Test
    void unknownToAccountAnswers404() {
        assertError(transfer(key("to1"), ACC_A, ACC_Z, 100), 404, "account_not_found", "unknown to");
        assertError(transfer(key("to2"), ACC_A, "bad_id", 100), 404, "account_not_found",
                "to id that does not match the account regex");
        assertUntouched("unknown to account");
    }

    @Test
    void insufficientFundsAnswers422AndLeavesEverythingUntouched() {
        String key = key("funds");
        assertError(transfer(key, ACC_A, ACC_B, 100001), 422, "insufficient_funds", "one unit too much");
        assertUntouched("insufficient funds");
        assertEquals(201, transfer(key, ACC_A, ACC_B, 100).status(),
                "a failed transfer stores no key: the same key may be used for another request");
    }

    @Test
    void transferOfExactlyTheBalanceSucceeds() {
        Response all = transfer(key("exact1"), ACC_A, ACC_B, 100000);
        assertEquals(201, all.status(), all.body());
        assertBalances(0L, 200000L, "ACC-A emptied");
        Response back = transfer(key("exact2"), ACC_B, ACC_A, 200000);
        assertEquals(201, back.status(), back.body());
        assertBalances(200000L, 0L, "ACC-B emptied");
        assertAudit(2, "after two exact-balance transfers");
    }

    // ------------------------------------------------------------------------ http level and error shape

    @Test
    void everyErrorBodyHasExactlyStatusErrorMessageInOrder() {
        List<Response> errors = new ArrayList<>();
        errors.add(http.get(API + "/accounts/bad_id"));
        errors.add(http.get(API + "/accounts/ACC-Z"));
        errors.add(http.get(TRANSFERS + "/TRF-999999"));
        errors.add(transfer(key("shape1"), ACC_A, ACC_B, 100001));
        errors.add(http.post(TRANSFERS, transferBody(ACC_A, ACC_B, 1), Map.of()));
        errors.add(http.post(TRANSFERS, "{bad", Map.of("Idempotency-Key", VALID_KEY)));
        errors.add(http.get(API + "/no-such-path"));
        errors.add(http.send("DELETE", API + "/accounts", null, Map.of()));
        errors.add(http.post(TRANSFERS, transferBody(ACC_A, ACC_B, 1),
                Map.of("Idempotency-Key", VALID_KEY, "Content-Type", "text/plain")));
        setFailure("AFTER_DEBIT");
        errors.add(transfer(key("shape2"), ACC_A, ACC_B, 100));
        for (Response r : errors) {
            assertTrue(r.status() >= 400, "expected an error status but got " + r.status() + " " + r.body());
            JsonNode body = Json.tree(r.body());
            assertEquals(ERROR_FIELDS, Json.names(body), "error body fields for status " + r.status() + ": " + r.body());
            assertRawOrder(r.body(), ERROR_FIELDS, "error fields in the raw text for status " + r.status());
            assertEquals((long) r.status(), Json.num(body, "status"), "body status equals the HTTP status: " + r.body());
            String message = Json.str(body, "message");
            assertNotNull(message, "message present: " + r.body());
            assertFalse(message.isBlank(), "message not blank: " + r.body());
        }
    }

    @Test
    void nonJsonMediaTypeAnswers415() {
        String body = transferBody(ACC_A, ACC_B, 100);
        assertError(http.post(TRANSFERS, body, Map.of("Idempotency-Key", VALID_KEY, "Content-Type", "text/plain")),
                415, "unsupported_media_type", "text/plain");
        assertError(http.post(TRANSFERS, body, Map.of("Idempotency-Key", VALID_KEY, "Content-Type", "application/xml")),
                415, "unsupported_media_type", "application/xml");
        assertError(http.post(TRANSFERS, body,
                        Map.of("Idempotency-Key", VALID_KEY, "Content-Type", "application/json; charset=ISO-8859-1")),
                415, "unsupported_media_type", "charset other than UTF-8");
        assertError(http.post(TRANSFERS, body, Map.of("Content-Type", "text/plain")),
                415, "unsupported_media_type", "the media type is judged before the header");
        assertUntouched("unsupported media type");
    }

    @Test
    void unknownPathAnswers404NotFound() {
        assertError(http.get(API + "/no-such-path"), 404, "not_found", "unknown path under the API");
        assertError(http.get("/no-such-root"), 404, "not_found", "unknown root path");
        assertError(http.get(API + "/accounts/ACC-A/ledger/extra"), 404, "not_found", "unknown deeper path");
    }

    @Test
    void wrongMethodAnswers405MethodNotAllowed() {
        assertError(http.send("DELETE", API + "/accounts", null, Map.of()), 405, "method_not_allowed", "DELETE accounts");
        assertError(http.send("PUT", TRANSFERS, "{}", Map.of()), 405, "method_not_allowed", "PUT transfers");
        assertError(http.post(API + "/accounts/ACC-A", "{}", Map.of()), 405, "method_not_allowed", "POST one account");
        assertError(http.post(API + "/audit/summary", "{}", Map.of()), 405, "method_not_allowed", "POST audit");
    }

    @Test
    void healthAnswersUp() {
        Response r = http.get("/actuator/health");
        assertEquals(200, r.status(), r.body());
        assertEquals("UP", Json.str(Json.tree(r.body()), "status"), "health status");
    }

    // ------------------------------------------------------------------------------------------- audit

    @Test
    void initialAuditSummaryIsBalancedAndEmpty() {
        Response r = http.get(API + "/audit/summary");
        assertEquals(200, r.status(), r.body());
        JsonNode audit = Json.tree(r.body());
        assertEquals(AUDIT_FIELDS, Json.names(audit), "audit body fields and their order");
        assertRawOrder(r.body(), AUDIT_FIELDS, "audit fields in the raw text");
        assertEquals(2L, Json.num(audit, "accounts"));
        assertEquals(FIXTURE_TOTAL, Json.num(audit, "totalMinor"));
        assertEquals(FIXTURE_TOTAL, Json.num(audit, "openingTotalMinor"));
        assertTrue(Json.bool(audit, "balanced"), "balanced");
        assertEquals(0L, Json.num(audit, "transfers"));
        assertEquals(0L, Json.num(audit, "ledgerEntries"));
    }

    @Test
    void auditSummaryStaysBalancedAfterSeveralTransfers() {
        assertEquals(201, transfer(key("audit1"), ACC_A, ACC_B, 10000).status());
        assertEquals(201, transfer(key("audit2"), ACC_B, ACC_A, 2500).status());
        assertEquals(201, transfer(key("audit3"), ACC_A, ACC_B, 99).status());
        assertError(transfer(key("audit4"), ACC_A, ACC_B, 100000000L), 422, "insufficient_funds", "rejected transfer");
        assertEquals(200, transfer(key("audit1"), ACC_A, ACC_B, 10000).status(), "replay");
        assertAudit(3, "three transfers, one rejection and one replay");
    }

    // ----------------------------------------------------------------------------- rollback (lab only)

    @Test
    void failureAfterDebitRollsEverythingBack() {
        assertRollbackAt("AFTER_DEBIT");
    }

    @Test
    void failureAfterCreditRollsEverythingBack() {
        assertRollbackAt("AFTER_CREDIT");
    }

    @Test
    void armedFailureDoesNotMaskValidationErrors() {
        setFailure("AFTER_DEBIT");
        assertError(transfer(key("armed1"), ACC_A, ACC_B, 0), 422, "invalid_amount", "invalid amount while armed");
        assertError(transfer(key("armed2"), ACC_A, ACC_A, 100), 422, "same_account", "same account while armed");
        assertError(transfer(key("armed3"), ACC_A, ACC_B, 100001), 422, "insufficient_funds", "funds while armed");
        assertError(transfer(key("armed4"), ACC_Z, ACC_B, 100), 404, "account_not_found", "unknown account while armed");
        assertError(http.post(TRANSFERS, transferBody(ACC_A, ACC_B, 100), Map.of()), 400, "idempotency_key_required",
                "missing key while armed");
        setFailure("NONE");
        assertUntouched("validation errors while armed");
    }

    @Test
    void failureEndpointRejectsAnUnknownValue() {
        assertError(http.post("/lab/failure?at=BOGUS", null, Map.of()), 400, "invalid_request", "at=BOGUS");
        assertError(http.post("/lab/failure?at=AFTER_", null, Map.of()), 400, "invalid_request", "at=AFTER_");
        assertEquals("NONE", Json.str(labInfo(), "failureAt"), "an invalid value leaves the failure point alone");
    }

    // ------------------------------------------------------------------------------------- lab endpoints

    @Test
    void labInfoDescribesTheVariantAndFollowsTheFailureSetting() {
        Response r = http.get("/lab/info");
        assertEquals(200, r.status(), r.body());
        JsonNode info = Json.tree(r.body());
        assertEquals(LAB_INFO_FIELDS, Json.names(info), "lab info fields and their order");
        assertEquals(expectedVariant(), Json.str(info, "variant"), "variant");
        String persistence = Json.str(info, "persistence");
        assertTrue("jdbc".equals(persistence) || "memory".equals(persistence), "persistence is jdbc or memory: " + persistence);
        assertTrue(info.has("persistence"), "persistence field present");
        String placement = Json.str(info, "transactionPlacement");
        assertNotNull(placement, "transactionPlacement present");
        assertFalse(placement.isBlank(), "transactionPlacement not empty");
        assertEquals(PLACEMENT.get(expectedVariant()), placement, "transactionPlacement text of " + expectedVariant());
        assertEquals("NONE", Json.str(info, "failureAt"), "failureAt after reset");
        assertTrue(Json.bool(info, "labEnabled"), "labEnabled");

        assertEquals("AFTER_DEBIT", setFailure("AFTER_DEBIT"));
        assertEquals("AFTER_DEBIT", Json.str(labInfo(), "failureAt"), "info reflects AFTER_DEBIT");
        assertEquals("AFTER_CREDIT", setFailure("AFTER_CREDIT"));
        assertEquals("AFTER_CREDIT", Json.str(labInfo(), "failureAt"), "info reflects AFTER_CREDIT");
        assertEquals("NONE", setFailure("NONE"));
        assertEquals("NONE", Json.str(labInfo(), "failureAt"), "info reflects NONE");
    }

    @Test
    void labResetRestoresFixtureAndRestartsTheSequence() {
        String key = key("reset");
        Response first = transfer(key, ACC_A, ACC_B, 10000);
        assertEquals("TRF-000001", Json.str(Json.tree(first.body()), "transferId"));
        setFailure("AFTER_CREDIT");

        Response reset = http.post("/lab/reset", null, Map.of());
        assertEquals(200, reset.status(), reset.body());
        JsonNode body = Json.tree(reset.body());
        assertEquals(List.of("status", "accounts"), Json.names(body), "reset body fields");
        assertEquals("reset", Json.str(body, "status"));
        assertEquals(2L, Json.num(body, "accounts"));
        assertBalances(FIXTURE_BALANCE, FIXTURE_BALANCE, "after reset");
        assertAudit(0, "after reset");
        assertEquals(0, ledgerSize(ACC_A), "ledger emptied");
        assertEquals("NONE", Json.str(labInfo(), "failureAt"), "reset disarms the failure");
        assertError(http.get(TRANSFERS + "/TRF-000001"), 404, "transfer_not_found", "reset deletes the transfers");

        Response again = transfer(key, ACC_A, ACC_B, 10000);
        assertEquals(201, again.status(), "reset deletes stored keys, so the key is new again: " + again.body());
        assertEquals("TRF-000001", Json.str(Json.tree(again.body()), "transferId"), "the sequence restarts at 1");
    }

    // ------------------------------------------------------------------------------------ concurrency

    @Test
    @Timeout(90)
    void twentyParallelOppositeTransfersKeepTheTotalAndBalance() throws Exception {
        int tasks = 20;
        ExecutorService pool = Executors.newFixedThreadPool(tasks);
        CountDownLatch ready = new CountDownLatch(tasks);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<Response>> futures = new ArrayList<>();
            for (int i = 0; i < tasks; i++) {
                final boolean forward = i < tasks / 2;
                final String key = String.format("par-%s-%02d", forward ? "ab" : "ba", i);
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return forward ? transfer(key, ACC_A, ACC_B, 1000) : transfer(key, ACC_B, ACC_A, 1000);
                }));
            }
            assertTrue(ready.await(20, TimeUnit.SECONDS), "all workers must be ready");
            go.countDown();
            for (Future<Response> future : futures) {
                Response r = future.get(60, TimeUnit.SECONDS);
                assertEquals(201, r.status(), "every parallel transfer succeeds: " + r.body());
            }
        } finally {
            pool.shutdownNow();
        }
        assertBalances(FIXTURE_BALANCE, FIXTURE_BALANCE, "ten opposite pairs of equal amounts cancel out");
        assertAudit(tasks, "after 20 parallel transfers");
    }

    // ------------------------------------------------------------------------------------------ helpers

    /** A key of 8..64 allowed characters, unique per name within one test (the reset deletes keys between tests). */
    private static String key(String name) {
        return "k-" + name + "-0001";
    }

    private static String transferBody(String from, String to, long amount) {
        return "{\"fromAccount\":\"" + from + "\",\"toAccount\":\"" + to + "\",\"amountMinor\":" + amount + "}";
    }

    /** A body with raw JSON values (the caller quotes strings), used to build wrongly typed requests. */
    private static String rawBody(String fromJson, String toJson, String amountJson) {
        return "{\"fromAccount\":" + fromJson + ",\"toAccount\":" + toJson + ",\"amountMinor\":" + amountJson + "}";
    }

    private Response transfer(String key, String from, String to, long amount) {
        return http.post(TRANSFERS, transferBody(from, to, amount), Map.of("Idempotency-Key", key));
    }

    private String setFailure(String at) {
        Response r = http.post("/lab/failure?at=" + at, null, Map.of());
        assertEquals(200, r.status(), "POST /lab/failure?at=" + at + ": " + r.body());
        JsonNode body = Json.tree(r.body());
        assertEquals(List.of("failureAt"), Json.names(body), "failure body fields");
        return Json.str(body, "failureAt");
    }

    private JsonNode labInfo() {
        Response r = http.get("/lab/info");
        assertEquals(200, r.status(), r.body());
        return Json.tree(r.body());
    }

    private long balance(String id) {
        Response r = http.get(API + "/accounts/" + id);
        assertEquals(200, r.status(), r.body());
        return Json.num(Json.tree(r.body()), "balanceMinor");
    }

    private int ledgerSize(String id) {
        Response r = http.get(API + "/accounts/" + id + "/ledger");
        assertEquals(200, r.status(), r.body());
        return Json.tree(r.body()).path("entries").size();
    }

    private void assertBalances(long a, long b, String context) {
        assertEquals(a, balance(ACC_A), context + ": ACC-A balance");
        assertEquals(b, balance(ACC_B), context + ": ACC-B balance");
    }

    private void assertAudit(long transfers, String context) {
        Response r = http.get(API + "/audit/summary");
        assertEquals(200, r.status(), r.body());
        JsonNode audit = Json.tree(r.body());
        assertTrue(Json.bool(audit, "balanced"), context + ": audit must be balanced: " + r.body());
        assertEquals(2L, Json.num(audit, "accounts"), context + ": accounts");
        assertEquals(FIXTURE_TOTAL, Json.num(audit, "totalMinor"), context + ": totalMinor");
        assertEquals(FIXTURE_TOTAL, Json.num(audit, "openingTotalMinor"), context + ": openingTotalMinor");
        assertEquals(transfers, Json.num(audit, "transfers"), context + ": transfers");
        assertEquals(2 * transfers, Json.num(audit, "ledgerEntries"), context + ": ledgerEntries");
    }

    /** Nothing happened: fixture balances, no transfer, no ledger entry, balanced audit. */
    private void assertUntouched(String context) {
        assertBalances(FIXTURE_BALANCE, FIXTURE_BALANCE, context);
        assertAudit(0, context);
    }

    private void assertInvalidRequest(String label, String body) {
        Response r = http.post(TRANSFERS, body, Map.of("Idempotency-Key", VALID_KEY));
        assertError(r, 400, "invalid_request", label);
    }

    private static void assertAccount(JsonNode account, String id, String holder, long balance) {
        assertEquals(ACCOUNT_FIELDS, Json.names(account), "account fields and their order");
        assertEquals(id, Json.str(account, "id"));
        assertEquals(holder, Json.str(account, "holder"), "holder of " + id);
        assertEquals("INR", Json.str(account, "currency"), "currency of " + id);
        assertEquals(balance, Json.num(account, "balanceMinor"), "balance of " + id);
    }

    private static void assertEntry(JsonNode entry, String transferId, String direction, long amount, long balanceAfter) {
        assertEquals(ENTRY_FIELDS, Json.names(entry), "ledger entry fields and their order");
        assertEquals(transferId, Json.str(entry, "transferId"), "entry transferId");
        assertEquals(direction, Json.str(entry, "direction"), "entry direction");
        assertEquals(amount, Json.num(entry, "amountMinor"), "entry amount");
        assertEquals(balanceAfter, Json.num(entry, "balanceAfterMinor"), "entry balanceAfter");
    }

    /** Asserts HTTP status and error code, and that the body has exactly status, error, message in that order. */
    private static void assertError(Response r, int status, String code, String context) {
        assertEquals(status, r.status(), context + ": HTTP status (body " + r.body() + ")");
        JsonNode body = Json.tree(r.body());
        assertEquals(ERROR_FIELDS, Json.names(body), context + ": error body fields (body " + r.body() + ")");
        assertEquals((long) status, Json.num(body, "status"), context + ": status field equals the HTTP status");
        assertEquals(code, Json.str(body, "error"), context + ": error code (body " + r.body() + ")");
        String message = Json.str(body, "message");
        assertNotNull(message, context + ": message present");
        assertFalse(message.isBlank(), context + ": message not blank");
    }

    /** The keys must appear in the raw text in the given order (the contract fixes the field order). */
    private static void assertRawOrder(String raw, List<String> keys, String context) {
        int last = -1;
        for (String key : keys) {
            int index = raw.indexOf("\"" + key + "\"", last + 1);
            assertTrue(index > last, context + ": key '" + key + "' missing or out of order in " + raw);
            last = index;
        }
    }

    private void assertRollbackAt(String failurePoint) {
        String key = key("rollback");
        assertEquals(failurePoint, setFailure(failurePoint), "failure armed");
        Response failed = transfer(key, ACC_A, ACC_B, 10000);
        assertError(failed, 500, "transfer_failed", failurePoint + " transfer");
        assertFalse(failed.body().contains("Exception"), "the body must not show an exception class: " + failed.body());
        assertFalse(failed.body().contains("at com."), "the body must not show a stack trace: " + failed.body());
        assertBalances(FIXTURE_BALANCE, FIXTURE_BALANCE, failurePoint + " rollback");
        assertEquals(0, ledgerSize(ACC_A), failurePoint + ": ACC-A ledger stays empty");
        assertEquals(0, ledgerSize(ACC_B), failurePoint + ": ACC-B ledger stays empty");
        assertError(http.get(TRANSFERS + "/TRF-000001"), 404, "transfer_not_found", failurePoint + ": no transfer 1");
        assertError(http.get(TRANSFERS + "/TRF-000002"), 404, "transfer_not_found", failurePoint + ": no transfer 2");
        assertAudit(0, failurePoint + " rollback");

        assertEquals("NONE", setFailure("NONE"), "failure disarmed");
        Response retry = transfer(key, ACC_A, ACC_B, 10000);
        assertEquals(201, retry.status(), "the same key succeeds after the rollback (no key was stored): " + retry.body());
        assertNotEquals("true", retry.header("Idempotent-Replay"), "the retry is a first execution");
        assertBalances(90000L, 110000L, "retry after " + failurePoint);
        assertAudit(1, "retry after " + failurePoint);
    }
}
