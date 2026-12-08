package com.senior.fulfilment.api;

/**
 * API layer: one contract error, the three fields of every error body in this order: status, error code, message. The
 * message texts are free (the contract compares status and code only) but each code has its text in exactly one place,
 * {@link ApiErrors}.
 *
 * @param status  HTTP status
 * @param code    the machine-readable {@code error} field
 * @param message the human-readable text; never an exception class or a stack
 */
public record ApiError(int status, String code, String message) {

    /**
     * The JSON body.
     *
     * @return {@code {"status":..,"error":"..","message":".."}}
     */
    public String toJson() {
        return ApiJson.error(status, code, message);
    }
}
