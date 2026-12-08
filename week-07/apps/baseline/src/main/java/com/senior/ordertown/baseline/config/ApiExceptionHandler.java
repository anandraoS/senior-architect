package com.senior.ordertown.baseline.config;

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

/**
 * Web plumbing (area {@code other}): turns every failure that escapes a controller into the contract error body.
 * <ul>
 *   <li>{@link ApiException}: the status and code it carries (also {@code order_failed}, the baseline's answer to an
 *       injected failure);</li>
 *   <li>framework problems (through {@link ResponseEntityExceptionHandler}): 400 invalid_request, 404 not_found,
 *       405 method_not_allowed, 415 unsupported_media_type, including unmapped paths;</li>
 *   <li>everything else: 500 internal_error with a generic message; details go to the server log only.</li>
 * </ul>
 * The same mapping exists in the modular app; only the exception that carries the failure differs.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** Failures raised by the layers below (BASELINE FLAW: they carry HTTP statuses). */
    @ExceptionHandler(ApiException.class)
    ResponseEntity<String> handleApi(ApiException e) {
        return ApiResponses.error(e);
    }

    /** Last resort: no stack trace, class name or message reaches the client. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e) {
        LOG.error("unexpected error", e);
        return ApiResponses.error(Errors.internalError());
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (statusCode.value() >= 500) {
            LOG.error("framework error {}", statusCode.value(), ex);
        }
        ApiException error = Errors.forFrameworkStatus(statusCode.value());
        // keep protocol headers such as Allow on a 405; the body is always our JSON
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(JsonSupport.error(error.status(), error.code(), error.getMessage()), copy,
                HttpStatusCode.valueOf(error.status()));
    }
}
