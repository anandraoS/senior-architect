package com.senior.booknest.api;

import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns every failure into the {@link ApiError} body. Extending {@link ResponseEntityExceptionHandler} keeps the
 * framework's correct statuses for standard MVC problems (404 unknown path, 400 bad parameter type, 405, 415 ...);
 * only the body is replaced. Unexpected exceptions become a generic 500 and are logged server-side only.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = Logger.getLogger(ApiExceptionHandler.class.getName());

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiError> handleApi(ApiException e) {
        return ResponseEntity.status(e.status()).body(new ApiError(e.status(), e.code(), e.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> handleUnexpected(Exception e) {
        LOG.log(Level.SEVERE, "unexpected error", e);
        return ResponseEntity.status(500).body(new ApiError(500, "internal_error", "unexpected server error"));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        String reason = statusCode instanceof HttpStatus status ? status.getReasonPhrase() : "request error";
        return ResponseEntity.status(statusCode).headers(headers)
                .body(new ApiError(statusCode.value(), "request_error", reason));
    }
}
