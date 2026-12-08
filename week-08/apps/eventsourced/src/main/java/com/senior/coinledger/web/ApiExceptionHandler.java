package com.senior.coinledger.web;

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

import com.senior.coinledger.application.CommandConflictException;
import com.senior.coinledger.application.MemberNotFoundException;
import com.senior.coinledger.application.VersionConflictException;
import com.senior.coinledger.domain.InsufficientPointsException;
import com.senior.coinledger.domain.InvalidPointsException;

/**
 * Web layer: the ONE place that turns every failure into the contract error body
 * {@code {"status":..,"error":"..","message":".."}}. Controllers catch nothing: they let exceptions fly and rely on this advice.
 * <ul>
 *   <li>{@link ApiException} (a web-layer detection): its own status and code;</li>
 *   <li>business failures, mapped BY TYPE so the application layer knows no HTTP: {@link InvalidPointsException} 422
 *       {@code invalid_points}, {@link InsufficientPointsException} 422 {@code insufficient_points},
 *       {@link MemberNotFoundException} 404 {@code member_not_found}, {@link CommandConflictException} 409
 *       {@code command_conflict}, {@link VersionConflictException} 409 {@code version_conflict} (the message names the
 *       current version);</li>
 *   <li>framework problems (through {@link ResponseEntityExceptionHandler}): 400 {@code invalid_request}, 404
 *       {@code not_found} (also every unmapped path: Spring 7 raises {@code NoResourceFoundException}, handled here), 405
 *       {@code method_not_allowed}, 415 {@code unsupported_media_type}, any 5xx {@code internal_error};</li>
 *   <li>everything else, a {@code StoreException} included: 500 {@code internal_error} with a generic message; the details go to
 *       the server log only, never an exception class or a stack to the client.</li>
 * </ul>
 * The mapping itself is the static {@link #problemOf} and {@link #frameworkProblem}, testable without Spring. The body is written
 * as a JSON String, so it does not depend on message converter selection.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /**
     * What the client sees for one failure.
     *
     * @param status  the HTTP status
     * @param code    the contract error code
     * @param message the message of the body
     */
    record Problem(int status, String code, String message) {

        /**
         * Returns the contract error body.
         *
         * @return the JSON text
         */
        String body() {
            return ApiJson.error(status, code, message);
        }
    }

    /**
     * Maps a business or web failure to its contract problem; anything unknown is a generic 500.
     *
     * @param failure the exception
     * @return the problem (never null)
     */
    static Problem problemOf(Throwable failure) {
        if (failure instanceof ApiException e) {
            return new Problem(e.status(), e.code(), e.getMessage());
        }
        if (failure instanceof InvalidPointsException) {
            return standard(422, "invalid_points");
        }
        if (failure instanceof InsufficientPointsException) {
            return standard(422, "insufficient_points");
        }
        if (failure instanceof MemberNotFoundException) {
            return standard(404, "member_not_found");
        }
        if (failure instanceof CommandConflictException) {
            return standard(409, "command_conflict");
        }
        if (failure instanceof VersionConflictException e) {
            return new Problem(409, "version_conflict", ApiJson.versionConflictMessage(e.currentVersion()));
        }
        return standard(500, "internal_error");
    }

    /**
     * Maps a status chosen by the framework to the problem the client sees.
     *
     * @param frameworkStatus the status the framework chose
     * @return the problem: any 5xx becomes 500 {@code internal_error}; 404, 405 and 415 keep their status with their
     *         code; every other 4xx keeps its status with {@code invalid_request}
     */
    static Problem frameworkProblem(int frameworkStatus) {
        if (frameworkStatus >= 500) {
            return standard(500, "internal_error");
        }
        return switch (frameworkStatus) {
            case 404 -> standard(404, "not_found");
            case 405 -> standard(405, "method_not_allowed");
            case 415 -> standard(415, "unsupported_media_type");
            default -> standard(frameworkStatus, ApiJson.INVALID_REQUEST);
        };
    }

    private static Problem standard(int status, String code) {
        return new Problem(status, code, ApiJson.standardMessage(code));
    }

    /**
     * Business and web failures with a known contract answer.
     *
     * @param e the exception
     * @return the response
     */
    @ExceptionHandler({ApiException.class, InvalidPointsException.class, InsufficientPointsException.class,
        MemberNotFoundException.class, CommandConflictException.class, VersionConflictException.class})
    ResponseEntity<String> handleKnown(RuntimeException e) {
        return json(problemOf(e));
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
        return json(problemOf(e));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        if (status >= 500) {
            LOG.error("framework error {}", status, ex);
        }
        Problem problem = frameworkProblem(status);
        // keep protocol headers such as Allow on a 405; the body is always the contract JSON
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(problem.body(), copy, HttpStatusCode.valueOf(problem.status()));
    }

    private static ResponseEntity<String> json(Problem problem) {
        return ResponseEntity.status(problem.status()).contentType(MediaType.APPLICATION_JSON).body(problem.body());
    }
}
