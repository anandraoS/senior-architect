package com.senior.parcelpath.core.domain;

import com.senior.parcelpath.core.api.ParcelPathException;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Pattern;

/**
 * Opaque keyset cursors. A cursor is the base64url text (no padding) of {@code h1:<seq>} (history, the last sequence
 * number already delivered) or {@code l1:<parcelId>} (list, the last id already delivered). Anything that does not
 * decode to exactly this canonical form is rejected with 400 {@code invalid_cursor}. The cursor is not secret and not
 * signed: it is only opaque by convention (clients must not build it).
 */
public final class Cursor {

    private static final String HISTORY_PREFIX = "h1:";
    private static final String LIST_PREFIX = "l1:";
    /** At most nine digits so the value always fits an int. */
    private static final Pattern DIGITS = Pattern.compile("[0-9]{1,9}");
    private static final int MAX_CURSOR_LENGTH = 128;

    private Cursor() {
    }

    /**
     * Encodes a history cursor.
     *
     * @param lastSeq the last sequence number of the page just delivered, at least 1
     * @return the opaque cursor text
     */
    public static String encodeSeq(int lastSeq) {
        if (lastSeq < 1) {
            throw new IllegalArgumentException("lastSeq must be positive");
        }
        return encode(HISTORY_PREFIX + lastSeq);
    }

    /**
     * Decodes a history cursor.
     *
     * @param cursor the cursor text
     * @return the last sequence number already delivered (at least 1)
     * @throws ParcelPathException 400 {@code invalid_cursor} for anything that is not a canonical history cursor
     */
    public static int decodeSeq(String cursor) {
        String plain = decode(cursor);
        if (plain == null || !plain.startsWith(HISTORY_PREFIX)) {
            throw invalid();
        }
        String digits = plain.substring(HISTORY_PREFIX.length());
        if (!DIGITS.matcher(digits).matches()) {
            throw invalid();
        }
        int seq = Integer.parseInt(digits);
        if (seq < 1 || !digits.equals(Integer.toString(seq))) {
            throw invalid();
        }
        return seq;
    }

    /**
     * Encodes a list cursor.
     *
     * @param lastId the last parcel id of the page just delivered
     * @return the opaque cursor text
     */
    public static String encodeId(String lastId) {
        if (!ParcelId.isValid(lastId)) {
            throw new IllegalArgumentException("lastId must be a valid parcel id");
        }
        return encode(LIST_PREFIX + lastId);
    }

    /**
     * Decodes a list cursor.
     *
     * @param cursor the cursor text
     * @return the last parcel id already delivered
     * @throws ParcelPathException 400 {@code invalid_cursor} for anything that is not a canonical list cursor
     */
    public static String decodeId(String cursor) {
        String plain = decode(cursor);
        if (plain == null || !plain.startsWith(LIST_PREFIX)) {
            throw invalid();
        }
        String id = plain.substring(LIST_PREFIX.length());
        if (!ParcelId.isValid(id)) {
            throw invalid();
        }
        return id;
    }

    private static String encode(String plain) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(plain.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Decodes strictly: the text must be the canonical (unpadded, url-safe) encoding of the decoded string, which
     * rejects padding, stray characters, non-zero trailing bits and bytes that are not valid UTF-8.
     */
    private static String decode(String cursor) {
        if (cursor == null || cursor.isEmpty() || cursor.length() > MAX_CURSOR_LENGTH) {
            return null;
        }
        byte[] bytes;
        try {
            bytes = Base64.getUrlDecoder().decode(cursor);
        } catch (IllegalArgumentException e) {
            return null;
        }
        String plain = new String(bytes, StandardCharsets.UTF_8);
        if (!encode(plain).equals(cursor)) {
            return null;
        }
        return plain;
    }

    private static ParcelPathException invalid() {
        return new ParcelPathException(400, "invalid_cursor", "The cursor is not valid.");
    }
}
