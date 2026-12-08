package com.senior.payplay.api;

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

import com.senior.payplay.domain.PayPlayException;

import tools.jackson.databind.json.JsonMapper;

/**
 * Turns every failure into the contract error body {@code {"status":N,"error":"code","message":"text"}}.
 * <ul>
 *   <li>{@link PayPlayException} (and its subclass {@code IllegalTransitionException}): its own status and code;</li>
 *   <li>framework problems (extending {@link ResponseEntityExceptionHandler} routes them through
 *       {@link #handleExceptionInternal}): unknown path 404 {@code not_found}, wrong method 405 {@code method_not_allowed},
 *       unsupported media type 415 {@code unsupported_media_type}, every other 400 {@code invalid_request};</li>
 *   <li>everything else: 500 {@code internal_error} with a generic message; details go to the server log together with the
 *       request id, never the request body (it may hold an instrument).</li>
 * </ul>
 * The body is written as a JSON string through the shared mapper, so it does not depend on message converter selection.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private final JsonMapper mapper;

    /**
     * Creates the handler.
     *
     * @param mapper the single web-layer mapper
     */
    public ApiExceptionHandler(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /** Domain and validation failures thrown by the core and the controllers. */
    @ExceptionHandler(PayPlayException.class)
    ResponseEntity<String> handlePayPlay(PayPlayException e) {
        return body(e.httpStatus(), e.code(), e.getMessage());
    }

    /** Last resort: no stack trace, class name or message reaches the client. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e, WebRequest request) {
        LOG.error("unexpected error, request {}", requestId(request), e);
        return body(500, ApiErrors.INTERNAL_ERROR, ApiErrors.internalError().getMessage());
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        if (status >= 500) {
            LOG.error("framework error {}, request {}", status, requestId(request), ex);
            return asObject(500, ApiErrors.INTERNAL_ERROR, ApiErrors.internalError().getMessage(), headers);
        }
        String code;
        String message;
        switch (status) {
            case 400 -> {
                code = ApiErrors.INVALID_REQUEST;
                message = "the request is invalid";
            }
            case 404 -> {
                code = ApiErrors.NOT_FOUND;
                message = ApiErrors.MSG_NOT_FOUND;
            }
            case 405 -> {
                code = ApiErrors.METHOD_NOT_ALLOWED;
                message = ApiErrors.MSG_METHOD_NOT_ALLOWED;
            }
            case 406 -> {
                code = ApiErrors.NOT_ACCEPTABLE;
                message = ApiErrors.MSG_NOT_ACCEPTABLE;
            }
            case 415 -> {
                code = ApiErrors.UNSUPPORTED_MEDIA_TYPE;
                message = ApiErrors.MSG_UNSUPPORTED_MEDIA_TYPE;
            }
            default -> {
                code = ApiErrors.REQUEST_ERROR;
                message = ApiErrors.MSG_REQUEST_ERROR;
            }
        }
        // keep protocol headers such as Allow on a 405; the body is always our JSON
        return asObject(status, code, message, headers);
    }

    private static String requestId(WebRequest request) {
        Object id = request.getAttribute(RequestIdFilter.ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        return id instanceof String s ? s : "-";
    }

    private ResponseEntity<String> body(int status, String code, String message) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorBody(status, code, message).toJson(mapper));
    }

    private ResponseEntity<Object> asObject(int status, String code, String message, HttpHeaders headers) {
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        Object text = new ErrorBody(status, code, message).toJson(mapper);
        return new ResponseEntity<>(text, copy, HttpStatusCode.valueOf(status));
    }
}
