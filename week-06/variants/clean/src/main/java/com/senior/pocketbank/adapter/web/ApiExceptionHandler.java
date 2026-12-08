package com.senior.pocketbank.adapter.web;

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

import com.senior.pocketbank.entity.DomainException;
import com.senior.pocketbank.usecase.FailureKind;

import tools.jackson.databind.json.JsonMapper;

/**
 * Interface adapter (web): turns every failure that escapes a controller into the contract error body.
 * <ul>
 *   <li>{@link ApiException}: an HTTP-level problem found by this adapter, with its own status and code;</li>
 *   <li>{@link DomainException} (a read use case refused): classified by the use-case ring's {@link FailureKind} and
 *       translated by {@link ApiErrors}, so this class repeats no status table;</li>
 *   <li>framework problems (through {@link ResponseEntityExceptionHandler}): 404 not_found, 405 method_not_allowed, 415
 *       unsupported_media_type, any other 400 invalid_request;</li>
 *   <li>everything else: 500 internal_error with a generic message; the details go to the server log only.</li>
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

    /** HTTP-level failures detected by the controllers. */
    @ExceptionHandler(ApiException.class)
    ResponseEntity<String> handleApi(ApiException e) {
        return body(e.error());
    }

    /** Business failures of the read use cases. */
    @ExceptionHandler(DomainException.class)
    ResponseEntity<String> handleDomain(DomainException e) {
        return body(ApiErrors.forKind(FailureKind.of(e)));
    }

    /** Last resort: no stack trace, class name or message reaches the client. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<String> handleUnexpected(Exception e) {
        LOG.error("unexpected error", e);
        return body(ApiErrors.internalError());
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        int status = statusCode.value();
        ApiError error;
        if (status >= 500) {
            LOG.error("framework error {}", status, ex);
            error = ApiErrors.internalError();
        } else {
            error = switch (status) {
                case 400 -> ApiErrors.invalidRequestParameter().error();
                case 404 -> ApiErrors.notFound();
                case 405 -> ApiErrors.methodNotAllowed();
                case 415 -> ApiErrors.unsupportedMediaType().error();
                default -> ApiErrors.requestError(status);
            };
        }
        // keep protocol headers such as Allow on a 405; the body is always our JSON
        HttpHeaders copy = new HttpHeaders();
        if (headers != null) {
            copy.putAll(headers);
        }
        copy.setContentType(MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(error.toJson(mapper), copy, HttpStatusCode.valueOf(error.status()));
    }

    private ResponseEntity<String> body(ApiError error) {
        return Responses.json(error.status(), error.toJson(mapper));
    }
}
