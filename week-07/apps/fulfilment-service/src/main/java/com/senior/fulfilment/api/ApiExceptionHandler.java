package com.senior.fulfilment.api;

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
 * API layer: turns every failure that escapes a controller into the contract error body.
 * <ul>
 *   <li>{@link ApiException}: an HTTP-level problem found by this layer, with its own status and code;</li>
 *   <li>framework problems (through {@link ResponseEntityExceptionHandler}, which also receives unmapped paths because
 *       resources are off): 404 not_found, 405 method_not_allowed, 400 invalid_request (for example a missing query
 *       parameter), 415 unsupported_media_type, any other 4xx request_error;</li>
 *   <li>everything else: 500 internal_error with a generic message; the details go to the server log only.</li>
 * </ul>
 * The body is written as a JSON string, so it does not depend on message converter selection.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** HTTP-level failures detected by the controllers and the body reader. */
    @ExceptionHandler(ApiException.class)
    ResponseEntity<String> handleApi(ApiException e) {
        return Responses.error(e.error());
    }

    /** Last resort: no stack trace, class name or message reaches the client. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e) {
        LOG.error("unexpected error", e);
        return Responses.error(ApiErrors.INTERNAL_ERROR);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        ApiError error;
        if (status >= 500) {
            LOG.error("framework error {}", status, ex);
            error = ApiErrors.INTERNAL_ERROR;
        } else {
            error = switch (status) {
                case 400 -> ApiErrors.INVALID_REQUEST;
                case 404 -> ApiErrors.NOT_FOUND;
                case 405 -> ApiErrors.METHOD_NOT_ALLOWED;
                case 415 -> ApiErrors.UNSUPPORTED_MEDIA_TYPE;
                default -> ApiErrors.requestError(status);
            };
        }
        // keep protocol headers such as Allow on a 405; the body is always our JSON
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(error.toJson(), copy, HttpStatusCode.valueOf(error.status()));
    }
}
