package com.senior.parcelpath.mvc.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.senior.parcelpath.core.api.ErrorBody;
import com.senior.parcelpath.core.api.ParcelPathException;

/**
 * Turns every failure into the contract error body {@code {"status":N,"error":"code","message":"text"}} (ADR-007).
 * <ul>
 *   <li>{@link ParcelPathException}: its own status and code;</li>
 *   <li>framework problems (extending {@link ResponseEntityExceptionHandler} routes them through
 *       {@link #handleExceptionInternal}): unknown path 404 {@code not_found}, wrong method 405 {@code method_not_allowed},
 *       unsupported media type 415 {@code unsupported_media_type}, every other 400 (type mismatch, missing parameter, ...)
 *       {@code invalid_request};</li>
 *   <li>everything else: 500 {@code internal_error} with a generic message; the details go to the server log together with
 *       the request id, never the request body.</li>
 * </ul>
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** Domain and validation failures thrown by the core, the controllers and the courier client. */
    @ExceptionHandler(ParcelPathException.class)
    ResponseEntity<ErrorBody> handleParcelPath(ParcelPathException e) {
        return body(e.httpStatus(), e.code(), e.getMessage());
    }

    /** Last resort: no stack trace, class name or message reaches the client. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorBody> handleUnexpected(Exception e, WebRequest request) {
        LOG.error("unexpected error, request {}", requestId(request), e);
        return internal();
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        if (status >= 500) {
            LOG.error("framework error {}, request {}", status, requestId(request), ex);
            return internalObject();
        }
        String code;
        String message;
        switch (status) {
            case 400 -> {
                code = "invalid_request";
                message = "the request is invalid";
            }
            case 404 -> {
                code = "not_found";
                message = "not found";
            }
            case 405 -> {
                code = "method_not_allowed";
                message = "the method is not allowed for this resource";
            }
            case 406 -> {
                code = "not_acceptable";
                message = "the requested representation is not available";
            }
            case 415 -> {
                code = "unsupported_media_type";
                message = "the media type is not supported";
            }
            default -> {
                code = "request_error";
                message = "the request could not be processed";
            }
        }
        // keep protocol headers such as Allow on a 405; the body is always our JSON
        return ResponseEntity.status(statusCode).headers(headers).contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorBody(status, code, message));
    }

    private static String requestId(WebRequest request) {
        Object id = request.getAttribute(RequestIdFilter.ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        return id instanceof String s ? s : "-";
    }

    private static ResponseEntity<ErrorBody> body(int status, String code, String message) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(new ErrorBody(status, code, message));
    }

    private static ResponseEntity<ErrorBody> internal() {
        return body(500, "internal_error", "unexpected server error");
    }

    private static ResponseEntity<Object> internalObject() {
        return ResponseEntity.status(500).contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorBody(500, "internal_error", "unexpected server error"));
    }
}
