package com.senior.pocketbank.api;

/**
 * The single error body shape of the API. It never contains stack traces, SQL, constraint names, class names or internal paths.
 *
 * @param status  HTTP status code
 * @param error   stable machine-readable code, for example {@code insufficient_funds}
 * @param message human-readable explanation that is safe to show to a client
 */
public record ApiError(int status, String error, String message) {
}
