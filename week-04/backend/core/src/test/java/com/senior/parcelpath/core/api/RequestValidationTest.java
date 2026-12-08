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
