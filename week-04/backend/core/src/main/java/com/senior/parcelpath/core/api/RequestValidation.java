package com.senior.parcelpath.core.api;

import com.senior.parcelpath.core.domain.ParcelId;
import com.senior.parcelpath.core.domain.ParcelStatus;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Parsing and validation of the raw request parameters shared by the REST runtimes and the gRPC server.
 * Every failure is a {@link ParcelPathException} with HTTP status 400.
 */
public final class RequestValidation {

    /** Only plain decimal digits (at most 18, so the value always fits a long); no sign, no spaces. */
    private static final Pattern DIGITS = Pattern.compile("[0-9]{1,18}");

    private RequestValidation() {
    }

    /**
     * Parses the {@code limit} query parameter.
     *
     * @param raw the raw text or {@code null}
     * @return 20 when {@code raw} is null or blank, otherwise the integer in 1..100
     * @throws ParcelPathException 400 {@code invalid_limit} for a non-integer or a value outside 1..100
     */
    public static int limit(String raw) {
        if (raw == null || raw.isBlank()) {
            return Limits.DEFAULT_LIMIT;
        }
        if (!DIGITS.matcher(raw).matches()) {
            throw invalidLimit();
        }
        long value = Long.parseLong(raw);
        if (value < 1 || value > Limits.MAX_LIMIT) {
            throw invalidLimit();
        }
        return (int) value;
    }

    /**
     * Parses the {@code status} filter of the parcel list.
     *
     * @param raw the raw text or {@code null}
     * @return empty when {@code raw} is null or blank, otherwise the parsed status
     * @throws ParcelPathException 400 {@code invalid_status} for an unknown name
     */
    public static Optional<ParcelStatus> statusFilter(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        Optional<ParcelStatus> parsed = ParcelStatus.parse(raw);
        if (parsed.isEmpty()) {
            throw new ParcelPathException(400, "invalid_status",
                    "status must be one of CREATED, IN_TRANSIT, DELIVERED.");
        }
        return parsed;
    }

    /**
     * Parses the {@code X-Deadline-Ms} header.
     *
     * @param headerValue the raw header value or {@code null} when the header is absent
     * @param defaultMs   the budget used when the header is absent
     * @param maxMs       the largest accepted budget
     * @return the budget in milliseconds
     * @throws ParcelPathException 400 {@code invalid_deadline} for a non-integer, a value below 1 or above {@code maxMs}
     */
    public static long deadlineMs(String headerValue, long defaultMs, long maxMs) {
        if (headerValue == null) {
            return defaultMs;
        }
        if (!DIGITS.matcher(headerValue).matches()) {
            throw invalidDeadline(maxMs);
        }
        long value = Long.parseLong(headerValue);
        if (value < 1 || value > maxMs) {
            throw invalidDeadline(maxMs);
        }
        return value;
    }

    /**
     * Validates a tracking number.
     *
     * @param raw the raw path segment
     * @return {@code raw} unchanged when it matches {@code ^PP-[0-9]{6}$}
     * @throws ParcelPathException 400 {@code invalid_parcel_id} otherwise
     */
    public static String parcelId(String raw) {
        if (!ParcelId.isValid(raw)) {
            throw new ParcelPathException(400, "invalid_parcel_id",
                    "The parcel id must look like PP-000001.");
        }
        return raw;
    }

    private static ParcelPathException invalidLimit() {
        return new ParcelPathException(400, "invalid_limit",
                "limit must be an integer between 1 and " + Limits.MAX_LIMIT + ".");
    }

    private static ParcelPathException invalidDeadline(long maxMs) {
        return new ParcelPathException(400, "invalid_deadline",
                "X-Deadline-Ms must be an integer between 1 and " + maxMs + ".");
    }
}
