package com.senior.pocketbank.infrastructure.web;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.application.AccountView;
import com.senior.pocketbank.application.AuditSummary;
import com.senior.pocketbank.application.InvalidInputException;
import com.senior.pocketbank.application.LabInfo;
import com.senior.pocketbank.application.LedgerEntryView;
import com.senior.pocketbank.application.LedgerView;
import com.senior.pocketbank.application.NotFoundException;
import com.senior.pocketbank.application.ResetResult;
import com.senior.pocketbank.application.RuleViolationException;
import com.senior.pocketbank.application.TransferFailedException;
import com.senior.pocketbank.application.TransferView;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Plain test (no Spring context) of the web adapter's mapping helpers: the exact JSON text of every response shape (field
 * order is part of the contract), the status mapping of the application errors and the strict request reading.
 */
class WebJsonPlainTest {

    private static final Set<String> FIELDS = Set.of("fromAccount", "toAccount", "amountMinor");

    private final JsonMapper mapper = WebMapperConfig.create();
    private final BodyReader reader = new BodyReader(mapper);

    private JsonNode parse(String json) {
        return reader.readObject(json.getBytes(StandardCharsets.UTF_8), FIELDS);
    }

    private static String body(String amountJson) {
        return "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":" + amountJson + "}";
    }

    @Test
    void errorBodyListsStatusErrorMessageInThatOrder() {
        String json = ApiError.notFound().toJson(mapper);
        assertEquals("{\"status\":404,\"error\":\"not_found\",\"message\":\"no such resource\"}", json);
    }

    @Test
    void transferViewKeepsTheContractFieldOrder() {
        String json = mapper.writeValueAsString(new TransferView("TRF-000001", "ACC-A", "ACC-B", 10_000, "COMPLETED",
                90_000, 110_000, "2026-01-02T03:04:05Z"));
        assertEquals("{\"transferId\":\"TRF-000001\",\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\","
                + "\"amountMinor\":10000,\"status\":\"COMPLETED\",\"fromBalanceMinor\":90000,"
                + "\"toBalanceMinor\":110000,\"createdAt\":\"2026-01-02T03:04:05Z\"}", json);
    }

    @Test
    void accountListAndLedgerKeepTheContractFieldOrder() {
        String accounts = mapper.writeValueAsString(
                new Responses.AccountsBody(List.of(new AccountView("ACC-A", "Asha Rao", "INR", 100_000))));
        assertEquals("{\"accounts\":[{\"id\":\"ACC-A\",\"holder\":\"Asha Rao\",\"currency\":\"INR\","
                + "\"balanceMinor\":100000}]}", accounts);
        String ledger = mapper.writeValueAsString(new LedgerView("ACC-A",
                List.of(new LedgerEntryView("TRF-000001", "DEBIT", 10_000, 90_000))));
        assertEquals("{\"accountId\":\"ACC-A\",\"entries\":[{\"transferId\":\"TRF-000001\",\"direction\":\"DEBIT\","
                + "\"amountMinor\":10000,\"balanceAfterMinor\":90000}]}", ledger);
    }

    @Test
    void auditResetAndLabInfoKeepTheContractFieldOrder() {
        assertEquals("{\"accounts\":2,\"totalMinor\":200000,\"openingTotalMinor\":200000,\"balanced\":true,"
                + "\"transfers\":0,\"ledgerEntries\":0}",
                mapper.writeValueAsString(new AuditSummary(2, 200_000, 200_000, true, 0, 0)));
        assertEquals("{\"status\":\"reset\",\"accounts\":2}", mapper.writeValueAsString(new ResetResult("reset", 2)));
        assertEquals("{\"variant\":\"onion\",\"persistence\":\"memory\",\"transactionPlacement\":\"x\","
                + "\"failureAt\":\"NONE\",\"labEnabled\":true}",
                mapper.writeValueAsString(new LabInfo("onion", "memory", "x", "NONE", true)));
    }

    @Test
    void applicationErrorsMapToTheContractStatuses() {
        assertEquals(400, ApiExceptionHandler.statusOf(InvalidInputException.invalidRequest()));
        assertEquals(400, ApiExceptionHandler.statusOf(InvalidInputException.idempotencyKeyRequired()));
        assertEquals(404, ApiExceptionHandler.statusOf(NotFoundException.account()));
        assertEquals(404, ApiExceptionHandler.statusOf(NotFoundException.transfer()));
        assertEquals(422, ApiExceptionHandler.statusOf(RuleViolationException.insufficientFunds()));
        assertEquals(422, ApiExceptionHandler.statusOf(RuleViolationException.idempotencyKeyReused()));
        assertEquals(500, ApiExceptionHandler.statusOf(new TransferFailedException(new RuntimeException("x"))));
    }

    @Test
    void aWellFormedBodyIsReadAsATree() {
        JsonNode root = parse(" { \"amountMinor\" : 10000, \"toAccount\":\"ACC-B\",\n \"fromAccount\":\"ACC-A\" } ");
        assertEquals("ACC-A", BodyReader.requiredString(root, "fromAccount"));
        assertEquals("ACC-B", BodyReader.requiredString(root, "toAccount"));
        assertEquals(10_000L, BodyReader.requiredInteger(root, "amountMinor"));
    }

    @Test
    void everyMalformedBodyIsInvalidRequest() {
        List<String> bad = List.of(
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000",
                "{fromAccount:\"ACC-A\"}",
                "not json",
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,}",
                body("10000") + " {}",
                body("10000") + " x",
                body("10000") + body("10000"),
                "{\"fromAccount\":\"ACC-A\",\"fromAccount\":\"ACC-B\",\"toAccount\":\"ACC-B\",\"amountMinor\":1}",
                "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":1,\"note\":\"hi\"}",
                "[]",
                "12",
                "null",
                "\"text\"",
                "",
                "   ");
        for (String text : bad) {
            InvalidInputException e = assertThrows(InvalidInputException.class, () -> parse(text), text);
            assertEquals("invalid_request", e.code(), text);
        }
    }

    @Test
    void invalidUtf8IsInvalidRequest() {
        byte[] bytes = new byte[] {'{', (byte) 0xC3, (byte) 0x28, '}'};
        assertThrows(InvalidInputException.class, () -> reader.readObject(bytes, FIELDS));
    }

    @Test
    void amountMustBeAnIntegralNumberThatFitsALong() {
        assertEquals(1L, BodyReader.requiredInteger(parse(body("1")), "amountMinor"));
        assertEquals(Long.MIN_VALUE, BodyReader.requiredInteger(parse(body("-9223372036854775808")), "amountMinor"));
        assertEquals(Long.MAX_VALUE, BodyReader.requiredInteger(parse(body("9223372036854775807")), "amountMinor"));
        for (String amount : List.of("\"10000\"", "100.5", "1e3", "100.0", "99999999999999999999",
                "9223372036854775808", "true", "null", "[10000]", "{}")) {
            assertThrows(InvalidInputException.class,
                    () -> BodyReader.requiredInteger(parse(body(amount)), "amountMinor"), amount);
        }
        JsonNode withoutAmount = parse("{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\"}");
        assertThrows(InvalidInputException.class, () -> BodyReader.requiredInteger(withoutAmount, "amountMinor"));
    }

    @Test
    void accountFieldsMustBeJsonStrings() {
        for (String value : List.of("5", "null", "{}", "[\"ACC-A\"]", "true")) {
            JsonNode root = parse("{\"fromAccount\":" + value + ",\"toAccount\":\"ACC-B\",\"amountMinor\":1}");
            assertThrows(InvalidInputException.class, () -> BodyReader.requiredString(root, "fromAccount"), value);
        }
        JsonNode missing = parse("{\"toAccount\":\"ACC-B\",\"amountMinor\":1}");
        assertThrows(InvalidInputException.class, () -> BodyReader.requiredString(missing, "fromAccount"));
    }

    @Test
    void onlyApplicationJsonInUtf8IsAccepted() {
        assertDoesNotThrow(() -> BodyReader.checkContentType("application/json"));
        assertDoesNotThrow(() -> BodyReader.checkContentType("application/json; charset=UTF-8"));
        assertDoesNotThrow(() -> BodyReader.checkContentType("application/json;charset=utf-8"));
        for (String bad : new String[] {null, "text/plain", "application/xml", "application/json; charset=ISO-8859-1",
                "garbage", ""}) {
            ApiException e = assertThrows(ApiException.class, () -> BodyReader.checkContentType(bad), String.valueOf(bad));
            assertEquals(415, e.error().status());
            assertEquals("unsupported_media_type", e.error().error());
        }
        assertTrue(ApiError.unsupportedMediaType().message().length() > 0);
    }
}
