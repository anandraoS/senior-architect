package com.senior.phonerush.api;

/**
 * The single error body shape of the API. It never contains stack traces, SQL, class names or internal paths.
 *
 * @param status  HTTP status code
 * @param error   stable machine-readable code, for example {@code out_of_stock}
 * @param message human-readable explanation that is safe to show to a client
 */
public record ApiError(int status, String error, String message) {
}
