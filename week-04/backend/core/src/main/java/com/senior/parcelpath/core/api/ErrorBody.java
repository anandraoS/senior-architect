package com.senior.parcelpath.core.api;

/**
 * The uniform error body of every REST answer: {@code {"status":N,"error":"code","message":"text"}}.
 *
 * @param status  the HTTP status repeated in the body
 * @param error   the stable error code
 * @param message a short fixed English text without internals
 */
public record ErrorBody(int status, String error, String message) {
}
