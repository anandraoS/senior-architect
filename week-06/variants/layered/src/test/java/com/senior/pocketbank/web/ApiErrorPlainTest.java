package com.senior.pocketbank.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.config.AppConfig;
import com.senior.pocketbank.model.Account;
import com.senior.pocketbank.model.AuditSummary;
import com.senior.pocketbank.model.Direction;
import com.senior.pocketbank.model.LedgerEntry;
import com.senior.pocketbank.model.TransferRecord;

import tools.jackson.databind.json.JsonMapper;

/**
 * Plain tests of the response shapes (no Spring context, no HTTP server, no framework import in this file). Jackson 3
 * sorts properties alphabetically by default; the application's mapper switches that off, so these tests pin the
 * contract's field order on the raw text.
 */
class ApiErrorPlainTest {

    private final JsonMapper mapper = AppConfig.newStrictMapper();

    @Test
    void errorBodyHasExactlyStatusErrorMessageInThatOrder() {
        String json = new ApiError(422, "insufficient_funds", "not enough money").toJson(mapper);
        assertEquals("{\"status\":422,\"error\":\"insufficient_funds\",\"message\":\"not enough money\"}", json);
    }

    @Test
    void errorMessageIsEscapedAsJson() {
        String json = new ApiError(400, "invalid_request", "say \"hi\"").toJson(mapper);
        assertEquals("{\"status\":400,\"error\":\"invalid_request\",\"message\":\"say \\\"hi\\\"\"}", json);
    }

    @Test
    void webExceptionsCarryTheContractStatusAndCode() {
        assertEquals(400, ApiException.invalidRequest("x").error().status());
        assertEquals("invalid_request", ApiException.invalidRequest("x").error().error());
        assertEquals("idempotency_key_required", ApiException.idempotencyKeyRequired().error().error());
        assertEquals(400, ApiException.idempotencyKeyRequired().error().status());
        assertEquals("invalid_idempotency_key", ApiException.invalidIdempotencyKey().error().error());
        assertEquals("invalid_account_id", ApiException.invalidAccountId().error().error());
        assertEquals(415, ApiException.unsupportedMediaType().error().status());
        assertEquals("unsupported_media_type", ApiException.unsupportedMediaType().error().error());
        assertEquals(404, ApiException.notFound().error().status());
        assertEquals("not_found", ApiException.notFound().error().error());
    }

    @Test
    void accountListFieldOrder() {
        Responses.AccountList list = new Responses.AccountList(List.of(
                Responses.AccountView.from(new Account("ACC-A", "Asha Rao", 100000L, 100000L))));
        assertEquals("{\"accounts\":[{\"id\":\"ACC-A\",\"holder\":\"Asha Rao\",\"currency\":\"INR\",\"balanceMinor\":100000}]}",
                mapper.writeValueAsString(list));
    }

    @Test
    void ledgerFieldOrder() {
        Responses.LedgerView view = new Responses.LedgerView("ACC-A", List.of(
                Responses.LedgerEntryView.from(new LedgerEntry("TRF-000001", Direction.DEBIT, 10000L, 90000L))));
        assertEquals("{\"accountId\":\"ACC-A\",\"entries\":[{\"transferId\":\"TRF-000001\",\"direction\":\"DEBIT\","
                + "\"amountMinor\":10000,\"balanceAfterMinor\":90000}]}", mapper.writeValueAsString(view));
    }

    @Test
    void transferFieldOrderAndTimestampFormat() {
        TransferRecord record = new TransferRecord("TRF-000001", "key-00000001", "hash", "ACC-A", "ACC-B", 10000L,
                90000L, 110000L, Instant.parse("2026-01-02T03:04:05Z"));
        assertEquals("{\"transferId\":\"TRF-000001\",\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\","
                + "\"amountMinor\":10000,\"status\":\"COMPLETED\",\"fromBalanceMinor\":90000,\"toBalanceMinor\":110000,"
                + "\"createdAt\":\"2026-01-02T03:04:05Z\"}", mapper.writeValueAsString(Responses.TransferView.from(record)));
    }

    @Test
    void auditFieldOrder() {
        AuditSummary summary = new AuditSummary(2, 200000L, 200000L, true, 1L, 2L);
        assertEquals("{\"accounts\":2,\"totalMinor\":200000,\"openingTotalMinor\":200000,\"balanced\":true,"
                + "\"transfers\":1,\"ledgerEntries\":2}", mapper.writeValueAsString(Responses.AuditView.from(summary)));
    }

    @Test
    void labBodiesFieldOrder() {
        assertEquals("{\"status\":\"reset\",\"accounts\":2}", mapper.writeValueAsString(new Responses.LabReset("reset", 2)));
        assertEquals("{\"failureAt\":\"NONE\"}", mapper.writeValueAsString(new Responses.LabFailure("NONE")));
        assertEquals("{\"variant\":\"layered\",\"persistence\":\"jdbc\",\"transactionPlacement\":\"p\","
                + "\"failureAt\":\"NONE\",\"labEnabled\":true}",
                mapper.writeValueAsString(new Responses.LabInfo("layered", "jdbc", "p", "NONE", true)));
    }
}
