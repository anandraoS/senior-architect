package com.senior.parcelpath.core.domain;

import com.senior.parcelpath.core.api.ParcelPathException;

import java.util.Locale;
import java.util.regex.Pattern;

/** Tracking number format: {@code PP-} followed by six digits (regex {@code ^PP-[0-9]{6}$}). */
public final class ParcelId {

    /** Used with {@code matches()}, which requires the whole text to match (a trailing newline does not). */
    private static final Pattern PATTERN = Pattern.compile("PP-[0-9]{6}");

    private ParcelId() {
    }

    /**
     * Tells whether {@code id} is a well-formed tracking number.
     *
     * @param id the text, may be {@code null}
     * @return true for {@code PP-} plus exactly six digits
     */
    public static boolean isValid(String id) {
        return id != null && PATTERN.matcher(id).matches();
    }

    /**
     * Builds the tracking number of a numeric index.
     *
     * @param index a number in 1..999999
     * @return for example {@code PP-000050} for 50
     * @throws IllegalArgumentException when {@code index} is outside 1..999999
     */
    public static String format(int index) {
        if (index < 1 || index > 999_999) {
            throw new IllegalArgumentException("index must be in 1..999999");
        }
        return String.format(Locale.ROOT, "PP-%06d", index);
    }

    /**
     * Extracts the numeric index of a tracking number.
     *
     * @param id a well-formed tracking number
     * @return the number encoded in the six digits
     * @throws ParcelPathException 400 {@code invalid_parcel_id} when {@code id} is not well-formed
     */
    public static int index(String id) {
        if (!isValid(id)) {
            throw new ParcelPathException(400, "invalid_parcel_id", "The parcel id must look like PP-000001.");
        }
        return Integer.parseInt(id.substring(3));
    }
}
