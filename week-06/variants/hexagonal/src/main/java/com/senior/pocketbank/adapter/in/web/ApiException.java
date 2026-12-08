package com.senior.pocketbank.adapter.in.web;

/**
 * Failure that belongs to the HTTP surface itself (wrong media type, malformed JSON shape, unknown path, bad lab
 * parameter) as opposed to a business rule of the domain. The status, the code and the text are defined here once, in the
 * factory methods and constants; {@link ApiExceptionHandler} turns the exception into the contract error body.
 */
public final class ApiException extends RuntimeException {

    /** Code of a request whose shape or content is invalid. */
    public static final String INVALID_REQUEST = "invalid_request";
    /** Code of an unknown path. */
    public static final String NOT_FOUND = "not_found";
    /** Code of a path that does not support the method. */
    public static final String METHOD_NOT_ALLOWED = "method_not_allowed";
    /** Code of a request with another media type than UTF-8 JSON. */
    public static final String UNSUPPORTED_MEDIA_TYPE = "unsupported_media_type";

    /** Text of {@link #INVALID_REQUEST} when no specific text applies. */
    public static final String MSG_INVALID_REQUEST = "the request is invalid";
    /** Text of {@link #NOT_FOUND}. */
    public static final String MSG_NOT_FOUND = "no such resource";
    /** Text of {@link #METHOD_NOT_ALLOWED}. */
    public static final String MSG_METHOD_NOT_ALLOWED = "the method is not supported for this resource";
    /** Text of {@link #UNSUPPORTED_MEDIA_TYPE}. */
    public static final String MSG_UNSUPPORTED_MEDIA_TYPE = "the request body must be application/json in UTF-8";

    private static final long serialVersionUID = 1L;

    private final int status;
    private final String code;

    private ApiException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    /**
     * 400 invalid_request with a specific text.
     *
     * @param message what is wrong (must not echo request content)
     * @return the exception
     */
    public static ApiException invalidRequest(String message) {
        return new ApiException(400, INVALID_REQUEST, message);
    }

    /**
     * 415 unsupported_media_type.
     *
     * @return the exception
     */
    public static ApiException unsupportedMediaType() {
        return new ApiException(415, UNSUPPORTED_MEDIA_TYPE, MSG_UNSUPPORTED_MEDIA_TYPE);
    }

    /**
     * 404 not_found.
     *
     * @return the exception
     */
    public static ApiException notFound() {
        return new ApiException(404, NOT_FOUND, MSG_NOT_FOUND);
    }

    /**
     * The HTTP status.
     *
     * @return the status
     */
    public int status() {
        return status;
    }

    /**
     * The contract error code.
     *
     * @return the code
     */
    public String code() {
        return code;
    }
}
