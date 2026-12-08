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
