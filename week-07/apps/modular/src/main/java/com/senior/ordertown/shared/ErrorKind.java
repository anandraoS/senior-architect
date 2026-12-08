package com.senior.ordertown.shared;

/**
 * Shared kernel: the four classes of business failure a module may report. The composition root maps them to HTTP
 * ({@code INVALID} 400, {@code NOT_FOUND} 404, {@code CONFLICT} 409, {@code UNPROCESSABLE} 422), so a module never needs a
 * web type to say "this request is wrong".
 */
public enum ErrorKind {
    /** The request is malformed (HTTP 400). */
    INVALID,
    /** The addressed thing does not exist (HTTP 404). */
    NOT_FOUND,
    /** The request conflicts with the current state (HTTP 409). */
    CONFLICT,
    /** The request is well formed but breaks a business rule (HTTP 422). */
    UNPROCESSABLE
}
