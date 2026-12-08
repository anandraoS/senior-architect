package com.senior.pocketbank.infrastructure.web;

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

import com.senior.pocketbank.application.ApplicationException;
import com.senior.pocketbank.application.InvalidInputException;
import com.senior.pocketbank.application.NotFoundException;
import com.senior.pocketbank.application.RuleViolationException;
import com.senior.pocketbank.application.TransferFailedException;

import tools.jackson.databind.json.JsonMapper;

/**
 * Infrastructure (web adapter): turns every failure into the contract error body. The HTTP STATUS of an application error
 * is decided here, in one exhaustive mapping over the sealed {@link ApplicationException} hierarchy; the application ring
 * knows codes, not statuses.
 * <ul>
 *   <li>{@link ApplicationException}: its code, the status of {@link #statusOf};</li>
 *   <li>{@link ApiException}: protocol problems raised by this adapter;</li>
 *   <li>framework problems (through {@link #handleExceptionInternal}): 404 not_found, 405 method_not_allowed, 415
 *       unsupported_media_type, 400 invalid_request, ...;</li>
 *   <li>everything else: 500 internal_error with a generic message; details go to the server log only.</li>
 * </ul>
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

    /**
     * The HTTP status of an application error: the single place where the application ring's failure kinds meet HTTP.
     *
     * @param e the application error
     * @return 400, 404, 422 or 500
     */
    static int statusOf(ApplicationException e) {
        return switch (e) {
            case InvalidInputException invalid -> 400;
            case NotFoundException missing -> 404;
            case RuleViolationException violation -> 422;
            case TransferFailedException failed -> 500;
        };
    }

    /** Expected failures of the use cases, and the rolled-back transfer failure. */
    @ExceptionHandler(ApplicationException.class)
    ResponseEntity<String> handleApplication(ApplicationException e) {
        if (e instanceof TransferFailedException) {
            // the cause (injected failure, database error) is for the operator only
            LOG.error("transfer failed and was rolled back", e.getCause());
        }
        return body(new ApiError(statusOf(e), e.code(), e.getMessage()));
    }

    /** Protocol problems raised by the controllers. */
    @ExceptionHandler(ApiException.class)
    ResponseEntity<String> handleApi(ApiException e) {
        return body(e.error());
    }

    /** Last resort: no stack trace, class name or message reaches the client. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e) {
        LOG.error("unexpected error", e);
        return body(ApiError.internal());
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        ApiError error;
        if (status >= 500) {
            LOG.error("framework error {}", status, ex);
            error = ApiError.internal();
        } else {
            error = switch (status) {
                case 400 -> new ApiError(400, InvalidInputException.invalidRequest().code(),
                        InvalidInputException.invalidRequest().getMessage());
                case 404 -> ApiError.notFound();
                case 405 -> ApiError.methodNotAllowed();
                case 406 -> ApiError.notAcceptable();
                case 415 -> ApiError.unsupportedMediaType();
                default -> ApiError.requestError(status);
            };
        }
        // keep protocol headers such as Allow on a 405; the body is always our JSON
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        Object text = error.toJson(mapper);
        return new ResponseEntity<>(text, copy, HttpStatusCode.valueOf(error.status()));
    }

    private ResponseEntity<String> body(ApiError error) {
        return ResponseEntity.status(error.status()).contentType(MediaType.APPLICATION_JSON).body(error.toJson(mapper));
    }
}
