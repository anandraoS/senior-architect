package com.senior.coinledger.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.coinledger.application.CommandConflictException;
import com.senior.coinledger.application.MemberNotFoundException;
import com.senior.coinledger.application.UnknownEventException;
import com.senior.coinledger.application.VersionConflictException;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.domain.InsufficientPointsException;
import com.senior.coinledger.domain.InvalidPointsException;

import tools.jackson.databind.JsonNode;

/**
 * Plain test (no Spring context, no servlet) of the failure mapping of {@link ApiExceptionHandler}: it exercises the static
 * mapping methods that the Spring advice delegates to, so every status and code of brief section 3 is pinned without a web
 * server. GENERATED / NOT EXECUTED.
 */
class ApiExceptionHandlerPlainTest {

    private static void assertProblem(ApiExceptionHandler.Problem problem, int status, String code) {
        assertEquals(status, problem.status());
        assertEquals(code, problem.code());
    }

    @Test
    void businessExceptionsMapToTheirContractStatusAndCode() {
        assertProblem(ApiExceptionHandler.problemOf(new InvalidPointsException(0)), 422, "invalid_points");
        assertProblem(ApiExceptionHandler.problemOf(new InsufficientPointsException(10, 30)), 422, "insufficient_points");
        assertProblem(ApiExceptionHandler.problemOf(new MemberNotFoundException("M1")), 404, "member_not_found");
        assertProblem(ApiExceptionHandler.problemOf(new CommandConflictException("M1", "c-1")), 409, "command_conflict");
        assertProblem(ApiExceptionHandler.problemOf(new VersionConflictException(2)), 409, "version_conflict");
    }

    @Test
    void versionConflictMessageNamesTheCurrentVersion() {
        ApiExceptionHandler.Problem problem = ApiExceptionHandler.problemOf(new VersionConflictException(42));
        assertTrue(problem.message().contains("42"));
    }

    @Test
    void webExceptionsKeepTheirOwnStatusCodeAndMessage() {
        ApiExceptionHandler.Problem standard = ApiExceptionHandler.problemOf(new ApiException(404, "event_not_found"));
        assertProblem(standard, 404, "event_not_found");
        assertEquals(ApiJson.standardMessage("event_not_found"), standard.message());
        ApiExceptionHandler.Problem custom = ApiExceptionHandler.problemOf(new ApiException(400, "invalid_request", "bad max"));
        assertProblem(custom, 400, "invalid_request");
        assertEquals("bad max", custom.message());
    }

    @Test
    void storeAndUnexpectedFailuresAreAGeneric500WithoutAnyDetail() {
        Throwable[] failures = {
            new StoreException("connection to the event table failed"),
            new StoreException("boom", new IllegalStateException("inner detail")),
            new UnknownEventException("unknown type Secret"),
            new IllegalStateException("do not leak this"),
            new NullPointerException("nor this"),
            new Error("not even this")
        };
        for (Throwable failure : failures) {
            ApiExceptionHandler.Problem problem = ApiExceptionHandler.problemOf(failure);
            assertProblem(problem, 500, "internal_error");
            String body = problem.body();
            assertFalse(body.contains("leak"), body);
            assertFalse(body.contains("Secret"), body);
            assertFalse(body.contains("Exception"), body);
            assertFalse(body.contains("event table"), body);
            assertEquals(ApiJson.standardMessage("internal_error"), problem.message());
        }
    }

    @Test
    void frameworkStatusesMapToTheContractCodes() {
        assertProblem(ApiExceptionHandler.frameworkProblem(400), 400, "invalid_request");
        assertProblem(ApiExceptionHandler.frameworkProblem(404), 404, "not_found");
        assertProblem(ApiExceptionHandler.frameworkProblem(405), 405, "method_not_allowed");
        assertProblem(ApiExceptionHandler.frameworkProblem(415), 415, "unsupported_media_type");
        assertProblem(ApiExceptionHandler.frameworkProblem(406), 406, "invalid_request");
        assertProblem(ApiExceptionHandler.frameworkProblem(500), 500, "internal_error");
        assertProblem(ApiExceptionHandler.frameworkProblem(503), 500, "internal_error");
    }

    @Test
    void everyBodyHasExactlyTheThreeContractFieldsInOrder() {
        List<ApiExceptionHandler.Problem> problems = List.of(
                ApiExceptionHandler.problemOf(new VersionConflictException(3)),
                ApiExceptionHandler.problemOf(new MemberNotFoundException("M7")),
                ApiExceptionHandler.problemOf(new ApiException(403, "forbidden_host")),
                ApiExceptionHandler.frameworkProblem(405),
                ApiExceptionHandler.problemOf(new RuntimeException("x")));
        for (ApiExceptionHandler.Problem problem : problems) {
            JsonNode body = ApiJson.parseObject(problem.body());
            assertEquals(3, body.size());
            int position = 0;
            String[] expected = {"status", "error", "message"};
            for (String name : body.propertyNames()) {
                assertEquals(expected[position++], name);
            }
            assertEquals(problem.status(), body.get("status").intValue());
            assertEquals(problem.code(), body.get("error").stringValue());
            assertEquals(problem.message(), body.get("message").stringValue());
        }
    }
}
