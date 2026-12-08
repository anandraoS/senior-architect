package com.senior.pocketbank.web;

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

import com.senior.pocketbank.model.AccountNotFoundException;
import com.senior.pocketbank.model.IdempotencyKeyReusedException;
import com.senior.pocketbank.model.InjectedFailureException;
import com.senior.pocketbank.model.InsufficientFundsException;
import com.senior.pocketbank.model.InvalidAmountException;
import com.senior.pocketbank.model.PocketBankException;
import com.senior.pocketbank.model.SameAccountException;
import com.senior.pocketbank.model.TransferFailedException;
import com.senior.pocketbank.model.TransferNotFoundException;

import tools.jackson.databind.json.JsonMapper;

/**
 * Turns every failure into the contract error body (architectural role: exception translation of the web layer).
 * <ul>
 *   <li>{@link ApiException}: its own status and code (the web layer's decisions);</li>
 *   <li>{@link PocketBankException} subclasses of the model: the status and code of the business failure; the text
 *       is the exception's own;</li>
 *   <li>framework problems (extending {@link ResponseEntityExceptionHandler} routes them through
 *       {@link #handleExceptionInternal}): unknown path 404 {@code not_found}, wrong method 405
 *       {@code method_not_allowed}, unsupported media type 415, every other 400 {@code invalid_request};</li>
 *   <li>everything else: 500 {@code internal_error} with a generic message; details go to the server log only.</li>
 * </ul>
 * The body is written as a JSON string through the single mapper, so it does not depend on converter selection.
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

    /** Failures decided by the web layer. */
    @ExceptionHandler(ApiException.class)
    ResponseEntity<String> handleApi(ApiException e) {
        return body(e.error());
    }

    /** Business failures of the model. */
    @ExceptionHandler(PocketBankException.class)
    ResponseEntity<String> handleDomain(PocketBankException e) {
        if (e instanceof TransferFailedException && !(e instanceof InjectedFailureException)) {
            // an unexpected failure wrapped by the controller: the cause goes to the log, never to the client
            LOG.error("transfer failed unexpectedly", e);
        } else if (e instanceof InjectedFailureException injected) {
            LOG.warn("injected failure at {}", injected.point());
        }
        return body(describe(e));
    }

    /** Last resort: no stack trace, class name or message reaches the client. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e) {
        LOG.error("unexpected error", e);
        return body(new ApiError(500, ApiError.INTERNAL_ERROR, ApiError.MSG_INTERNAL_ERROR));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        if (status >= 500) {
            LOG.error("framework error {}", status, ex);
            return asObject(new ApiError(500, ApiError.INTERNAL_ERROR, ApiError.MSG_INTERNAL_ERROR), headers);
        }
        ApiError error = switch (status) {
            case 400 -> new ApiError(400, ApiError.INVALID_REQUEST, "the request is invalid");
            case 404 -> new ApiError(404, ApiError.NOT_FOUND, ApiError.MSG_NOT_FOUND);
            case 405 -> new ApiError(405, ApiError.METHOD_NOT_ALLOWED, ApiError.MSG_METHOD_NOT_ALLOWED);
            case 406 -> new ApiError(406, ApiError.NOT_ACCEPTABLE, ApiError.MSG_NOT_ACCEPTABLE);
            case 415 -> new ApiError(415, ApiError.UNSUPPORTED_MEDIA_TYPE, ApiError.MSG_UNSUPPORTED_MEDIA_TYPE);
            default -> new ApiError(status, ApiError.REQUEST_ERROR, ApiError.MSG_REQUEST_ERROR);
        };
        // keep protocol headers such as Allow on a 405; the body is always our JSON
        return asObject(error, headers);
    }

    /** The one mapping from a business exception to status, code and text. */
    private static ApiError describe(PocketBankException e) {
        if (e instanceof AccountNotFoundException) {
            return new ApiError(404, ApiError.ACCOUNT_NOT_FOUND, e.getMessage());
        }
        if (e instanceof TransferNotFoundException) {
            return new ApiError(404, ApiError.TRANSFER_NOT_FOUND, e.getMessage());
        }
        if (e instanceof InsufficientFundsException) {
            return new ApiError(422, ApiError.INSUFFICIENT_FUNDS, e.getMessage());
        }
        if (e instanceof IdempotencyKeyReusedException) {
            return new ApiError(422, ApiError.IDEMPOTENCY_KEY_REUSED, e.getMessage());
        }
        if (e instanceof SameAccountException) {
            return new ApiError(422, ApiError.SAME_ACCOUNT, e.getMessage());
        }
        if (e instanceof InvalidAmountException) {
            return new ApiError(422, ApiError.INVALID_AMOUNT, e.getMessage());
        }
        if (e instanceof TransferFailedException) {
            return new ApiError(500, ApiError.TRANSFER_FAILED, TransferFailedException.MESSAGE);
        }
        return new ApiError(500, ApiError.INTERNAL_ERROR, ApiError.MSG_INTERNAL_ERROR);
    }

    private ResponseEntity<String> body(ApiError error) {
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
