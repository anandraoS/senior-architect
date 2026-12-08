package com.senior.ordertown.platform.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.web.ApiJson;

/**
 * Composition root (web): the ONE place that turns every failure into the contract error body
 * {@code {"status":..,"error":"..","message":".."}}. Module controllers do not catch anything: they throw
 * {@link DomainException} and rely on this advice.
 * <ul>
 *   <li>{@link DomainException}: the {@link ErrorKind} decides the status (INVALID 400, NOT_FOUND 404, CONFLICT 409,
 *       UNPROCESSABLE 422), the exception carries the code and the message;</li>
 *   <li>framework problems (through {@link ResponseEntityExceptionHandler}): 400 {@code invalid_request}, 404
 *       {@code not_found} (also every unmapped path: Spring 7 raises {@code NoHandlerFoundException} /
 *       {@code NoResourceFoundException}, which are handled here, so no separate fallback controller is needed), 405
 *       {@code method_not_allowed}, 415 {@code unsupported_media_type}, any 5xx {@code internal_error};</li>
 *   <li>everything else: 500 {@code internal_error} with a generic message; the details go to the server log only, never an
 *       exception class or a stack to the client.</li>
 * </ul>
 * The body is written as a JSON String, so it does not depend on message converter selection.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /**
     * Maps a business failure to its HTTP status.
     *
     * @param kind the kind
     * @return 400, 404, 409 or 422
     */
    static int statusFor(ErrorKind kind) {
        return switch (kind) {
            case INVALID -> 400;
            case NOT_FOUND -> 404;
            case CONFLICT -> 409;
            case UNPROCESSABLE -> 422;
        };
    }

    /**
     * Maps a framework status to the status the client sees.
     *
     * @param frameworkStatus the status the framework chose
     * @return 500 for any 5xx, otherwise the same status
     */
    static int clientStatusFor(int frameworkStatus) {
        return frameworkStatus >= 500 ? 500 : frameworkStatus;
    }

    /**
     * Maps a framework status to the contract error code.
     *
     * @param frameworkStatus the status the framework chose
     * @return the code
     */
    static String codeFor(int frameworkStatus) {
        if (frameworkStatus >= 500) {
            return "internal_error";
        }
        return switch (frameworkStatus) {
            case 404 -> "not_found";
            case 405 -> "method_not_allowed";
            case 415 -> "unsupported_media_type";
            default -> ApiJson.INVALID_REQUEST;
        };
    }

    /**
     * Builds the contract body of a framework failure.
     *
     * @param frameworkStatus the status the framework chose
     * @return the JSON text
     */
    static String frameworkBody(int frameworkStatus) {
        String code = codeFor(frameworkStatus);
        return ApiJson.error(clientStatusFor(frameworkStatus), code, ApiJson.standardMessage(code));
    }

    /**
     * Business failures of every module.
     *
     * @param e the exception
     * @return the response
     */
    @ExceptionHandler(DomainException.class)
    ResponseEntity<String> handleDomain(DomainException e) {
        int status = statusFor(e.kind());
        return json(status, ApiJson.error(status, e.code(), e.getMessage()));
    }

    /**
     * Last resort: no stack trace, class name or message reaches the client.
     *
     * @param e the exception
     * @return 500 internal_error
     */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e) {
        LOG.error("unexpected error", e);
        return json(500, frameworkBody(500));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        if (status >= 500) {
            LOG.error("framework error {}", status, ex);
        }
        // keep protocol headers such as Allow on a 405; the body is always the contract JSON
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(frameworkBody(status), copy, HttpStatusCode.valueOf(clientStatusFor(status)));
    }

    private static ResponseEntity<String> json(int status, String body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
