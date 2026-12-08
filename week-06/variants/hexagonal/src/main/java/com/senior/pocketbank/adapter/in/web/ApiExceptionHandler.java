package com.senior.pocketbank.adapter.in.web;

import com.senior.pocketbank.domain.DomainException;
import com.senior.pocketbank.domain.InjectedFailureException;

import jakarta.servlet.http.HttpServletRequest;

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

import tools.jackson.databind.json.JsonMapper;

/**
 * Driving-adapter translation of every failure into the contract error body. The mapping from the domain's sealed
 * {@link DomainException} hierarchy to status and code is the ONLY place where HTTP meets the business rules: the domain
 * knows no status code.
 * <ul>
 *   <li>{@link ApiException}: its own status and code;</li>
 *   <li>{@link DomainException}: the exhaustive switch in {@link #map};</li>
 *   <li>{@link InjectedFailureException} and any unexpected exception on {@code POST /api/v1/transfers}: 500
 *       {@code transfer_failed} after the transaction rolled back (nothing about the exception reaches the client);</li>
 *   <li>any other unexpected exception: 500 {@code internal_error};</li>
 *   <li>framework problems (routed through {@link #handleExceptionInternal}): 404 not_found, 405 method_not_allowed,
 *       415 unsupported_media_type, 400 invalid_request.</li>
 * </ul>
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private static final String TRANSFER_FAILED = "transfer_failed";
    private static final String MSG_TRANSFER_FAILED = "the transfer could not be completed; nothing was changed";
    private static final String INTERNAL_ERROR = "internal_error";
    private static final String MSG_INTERNAL_ERROR = "an unexpected error occurred";
    private static final String TRANSFERS_PATH = "/api/v1/transfers";

    private final JsonMapper mapper;

    /**
     * Creates the handler.
     *
     * @param mapper the single strict web mapper
     */
    public ApiExceptionHandler(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /** HTTP-surface failures. */
    @ExceptionHandler(ApiException.class)
    ResponseEntity<String> handleApi(ApiException e) {
        return respond(new ApiError(e.status(), e.code(), e.getMessage()));
    }

    /** Business-rule failures of the domain. */
    @ExceptionHandler(DomainException.class)
    ResponseEntity<String> handleDomain(DomainException e) {
        return respond(map(e));
    }

    /** The lab's simulated crash: a normal 500 transfer_failed, logged without a stack trace. */
    @ExceptionHandler(InjectedFailureException.class)
    ResponseEntity<String> handleInjected(InjectedFailureException e) {
        LOG.warn("transfer failed by an injected failure: {}", e.getMessage());
        return respond(new ApiError(500, TRANSFER_FAILED, MSG_TRANSFER_FAILED));
    }

    /** Last resort: details go to the server log only. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e, HttpServletRequest request) {
        LOG.error("unexpected error on {} {}", request.getMethod(), request.getRequestURI(), e);
        boolean transferRequest = "POST".equals(request.getMethod()) && TRANSFERS_PATH.equals(request.getRequestURI());
        return transferRequest
                ? respond(new ApiError(500, TRANSFER_FAILED, MSG_TRANSFER_FAILED))
                : respond(new ApiError(500, INTERNAL_ERROR, MSG_INTERNAL_ERROR));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        if (status >= 500) {
            LOG.error("framework error {}", status, ex);
            return asObject(new ApiError(500, INTERNAL_ERROR, MSG_INTERNAL_ERROR), headers);
        }
        ApiError error = switch (status) {
            case 400 -> new ApiError(400, ApiException.INVALID_REQUEST, ApiException.MSG_INVALID_REQUEST);
            case 404 -> new ApiError(404, ApiException.NOT_FOUND, ApiException.MSG_NOT_FOUND);
            case 405 -> new ApiError(405, ApiException.METHOD_NOT_ALLOWED, ApiException.MSG_METHOD_NOT_ALLOWED);
            case 415 -> new ApiError(415, ApiException.UNSUPPORTED_MEDIA_TYPE, ApiException.MSG_UNSUPPORTED_MEDIA_TYPE);
            default -> new ApiError(status, ApiException.INVALID_REQUEST, ApiException.MSG_INVALID_REQUEST);
        };
        // protocol headers such as Allow on a 405 are kept; the body is always the contract JSON
        return asObject(error, headers);
    }

    /** Exhaustive mapping of the sealed domain hierarchy to status and error code. */
    private static ApiError map(DomainException e) {
        String message = e.getMessage();
        return switch (e) {
            case DomainException.IdempotencyKeyRequired x -> new ApiError(400, "idempotency_key_required", message);
            case DomainException.InvalidIdempotencyKey x -> new ApiError(400, "invalid_idempotency_key", message);
            case DomainException.InvalidAccountId x -> new ApiError(400, "invalid_account_id", message);
            case DomainException.InvalidAmount x -> new ApiError(422, "invalid_amount", message);
            case DomainException.SameAccount x -> new ApiError(422, "same_account", message);
            case DomainException.InsufficientFunds x -> new ApiError(422, "insufficient_funds", message);
            case DomainException.IdempotencyKeyReused x -> new ApiError(422, "idempotency_key_reused", message);
            case DomainException.AccountNotFound x -> new ApiError(404, "account_not_found", message);
            case DomainException.TransferNotFound x -> new ApiError(404, "transfer_not_found", message);
        };
    }

    private ResponseEntity<String> respond(ApiError error) {
        return ResponseEntity.status(error.status()).contentType(MediaType.APPLICATION_JSON).body(error.toJson(mapper));
    }

    private ResponseEntity<Object> asObject(ApiError error, HttpHeaders headers) {
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        Object text = error.toJson(mapper);
        return new ResponseEntity<>(text, copy, HttpStatusCode.valueOf(error.status()));
    }
}
