package com.senior.pocketbank.adapter.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.pocketbank.usecase.FailureKind;
import com.senior.pocketbank.usecase.TransferFailure;
import com.senior.pocketbank.usecase.TransferResponse;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Plain test (no Spring) of the web presenter, the implementation of the use-case ring's output boundary: what the client
 * sees for success, replay and every failure kind, including the exact field order of the contract.
 */
class TransferPresenterPlainTest {

    private static final TransferResponse RESPONSE = new TransferResponse("TRF-000001", "ACC-A", "ACC-B", 10_000L,
            90_000L, 110_000L, Instant.parse("2026-01-01T00:00:00Z"));

    private final JsonMapper mapper = WebJson.newMapper();

    @Test
    void successIs201WithTheExactContractBody() {
        TransferPresenter presenter = new TransferPresenter(mapper);
        presenter.presentSuccess(RESPONSE);
        WebReply reply = presenter.reply();
        assertEquals(201, reply.status());
        assertFalse(reply.replay());
        assertEquals("{\"transferId\":\"TRF-000001\",\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":10000,"
                + "\"status\":\"COMPLETED\",\"fromBalanceMinor\":90000,\"toBalanceMinor\":110000,"
                + "\"createdAt\":\"2026-01-01T00:00:00Z\"}", reply.body());
    }

    @Test
    void replayIs200WithTheSameBodyAndTheReplayFlag() {
        TransferPresenter success = new TransferPresenter(mapper);
        success.presentSuccess(RESPONSE);
        TransferPresenter replay = new TransferPresenter(mapper);
        replay.presentReplay(RESPONSE);
        assertEquals(200, replay.reply().status());
        assertTrue(replay.reply().replay());
        assertEquals(success.reply().body(), replay.reply().body());
    }

    @Test
    void everyFailureKindIsTranslatedToTheContractStatusAndCode() {
        Object[][] table = {
            {FailureKind.INVALID_IDEMPOTENCY_KEY, 400, "invalid_idempotency_key"},
            {FailureKind.INVALID_AMOUNT, 422, "invalid_amount"},
            {FailureKind.SAME_ACCOUNT, 422, "same_account"},
            {FailureKind.ACCOUNT_NOT_FOUND, 404, "account_not_found"},
            {FailureKind.INSUFFICIENT_FUNDS, 422, "insufficient_funds"},
            {FailureKind.IDEMPOTENCY_KEY_REUSED, 422, "idempotency_key_reused"},
            {FailureKind.INVALID_ACCOUNT_ID, 400, "invalid_account_id"},
            {FailureKind.TRANSFER_NOT_FOUND, 404, "transfer_not_found"},
            {FailureKind.TRANSFER_FAILED, 500, "transfer_failed"},
        };
        assertEquals(FailureKind.values().length, table.length, "the table must cover every kind");
        for (Object[] row : table) {
            TransferPresenter presenter = new TransferPresenter(mapper);
            presenter.presentFailure(new TransferFailure((FailureKind) row[0], new IllegalStateException("cause")));
            WebReply reply = presenter.reply();
            assertEquals((int) (Integer) row[1], reply.status(), "status of " + row[0]);
            assertFalse(reply.replay());
            JsonNode body = mapper.readTree(reply.body());
            assertEquals(row[2], body.get("error").stringValue(), "code of " + row[0]);
            assertEquals((int) (Integer) row[1], body.get("status").intValue(), "status field of " + row[0]);
        }
    }

    @Test
    void errorBodyHasExactlyStatusErrorMessageInThatOrder() {
        for (FailureKind kind : FailureKind.values()) {
            TransferPresenter presenter = new TransferPresenter(mapper);
            presenter.presentFailure(new TransferFailure(kind, new IllegalStateException("cause")));
            JsonNode body = mapper.readTree(presenter.reply().body());
            List<String> names = new ArrayList<>(body.propertyNames());
            assertEquals(List.of("status", "error", "message"), names, "fields of " + kind);
            assertFalse(body.get("message").stringValue().isBlank(), "message of " + kind);
        }
    }

    @Test
    void transferFailedNeverRevealsTheCause() {
        TransferPresenter presenter = new TransferPresenter(mapper);
        presenter.presentFailure(new TransferFailure(FailureKind.TRANSFER_FAILED,
                new IllegalStateException("secret-sql-detail at com.senior.pocketbank.Internal")));
        String body = presenter.reply().body();
        assertFalse(body.contains("secret-sql-detail"));
        assertFalse(body.contains("IllegalStateException"));
        assertFalse(body.contains("Exception"));
        assertFalse(body.contains("at com."));
    }

    @Test
    void everyKindHasAMappingWithAnErrorStatus() {
        for (FailureKind kind : FailureKind.values()) {
            ApiError error = ApiErrors.forKind(kind);
            assertNotNull(error, kind.name());
            assertTrue(error.status() >= 400, kind.name());
            assertFalse(error.error().isBlank(), kind.name());
        }
    }

    @Test
    void askingForTheReplyBeforeTheUseCaseDeliveredIsAnError() {
        TransferPresenter presenter = new TransferPresenter(mapper);
        assertThrows(IllegalStateException.class, presenter::reply);
    }

    @Test
    void timeIsWrittenAsUtcSecondsWithZ() {
        assertEquals("2026-01-01T00:00:00Z", Views.time(Instant.parse("2026-01-01T00:00:00.999Z")));
        assertEquals("2026-12-31T23:59:59Z", Views.time(Instant.parse("2026-12-31T23:59:59Z")));
    }
}
