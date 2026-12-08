package com.senior.parcelpath.reactive.api;

import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import com.senior.parcelpath.core.api.ErrorBody;
import com.senior.parcelpath.core.api.ParcelPathException;

/**
 * Turns every failure into the contract error body {@code {"status":N,"error":"code","message":"text"}} (brief 3.1):
 * {@link ParcelPathException} keeps its own status and code, framework errors are mapped to the contract codes
 * (400 {@code invalid_request}, 404 {@code not_found}, 405 {@code method_not_allowed}, 415 {@code unsupported_media_type}),
 * anything else is a 500 {@code internal_error} with a generic message (class names, stack traces and messages of the
 * exception are logged server side only).
 *
 * <p>This {@code @RestControllerAdvice} only sees exceptions raised while a controller method runs. Failures raised by the
 * handler mapping or the resource handler (unknown path, wrong method, unsupported media type found at mapping time) never
 * reach it in WebFlux; {@link GlobalErrorWebExceptionHandler} covers those with the same {@link #map(Throwable)} rules.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger LOG = Logger.getLogger(ApiExceptionHandler.class.getName());

    /** A failure translated to the contract: status, body and extra response headers. */
    public record Mapped(int status, ErrorBody body, HttpHeaders headers) {
    }

    private final JsonResponses responses;

    public ApiExceptionHandler(JsonResponses responses) {
        this.responses = responses;
    }

    @ExceptionHandler(ParcelPathException.class)
    ResponseEntity<String> handleParcelPath(ParcelPathException e) {
        return responses.error(map(e));
    }

    @ExceptionHandler({ResponseStatusException.class, ErrorResponseException.class})
    ResponseEntity<String> handleFramework(Exception e) {
        return responses.error(map(e));
    }

    @ExceptionHandler(DataBufferLimitException.class)
    ResponseEntity<String> handleTooLarge(DataBufferLimitException e) {
        return responses.error(map(e));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e) {
        return responses.error(map(e));
    }

    /**
     * The single place that decides which status and code a failure gets. Unexpected failures are logged here (once) and
     * answered with a generic body.
     */
    public static Mapped map(Throwable error) {
        if (error instanceof ParcelPathException p) {
            return new Mapped(p.httpStatus(), new ErrorBody(p.httpStatus(), p.code(), p.getMessage()), new HttpHeaders());
        }
        if (error instanceof DataBufferLimitException) {
            return mapped(413, "payload_too_large", "request body is larger than 16384 bytes");
        }
        if (error instanceof ErrorResponse framework) {
            int status = framework.getStatusCode().value();
            HttpHeaders headers = new HttpHeaders();
            String allow = framework.getHeaders().getFirst(HttpHeaders.ALLOW);
            if (allow != null) {
                headers.set(HttpHeaders.ALLOW, allow);
            }
            if (status >= 500) {
                LOG.log(Level.WARNING, "framework error " + status + ": " + error.getClass().getSimpleName());
                return mapped(500, "internal_error", "unexpected server error");
            }
            String code;
            String message;
            switch (status) {
                case 404 -> {
                    code = "not_found";
                    message = "not found";
                }
                case 405 -> {
                    code = "method_not_allowed";
                    message = "method not allowed for this path";
                }
                case 415 -> {
                    code = "unsupported_media_type";
                    message = "unsupported media type, use application/json";
                }
                default -> {
                    code = "invalid_request";
                    message = "the request is not valid";
                }
            }
            return new Mapped(status, new ErrorBody(status, code, message), headers);
        }
        LOG.log(Level.SEVERE, "unexpected error", error);
        return mapped(500, "internal_error", "unexpected server error");
    }

    private static Mapped mapped(int status, String code, String message) {
        return new Mapped(status, new ErrorBody(status, code, message), new HttpHeaders());
    }
}
