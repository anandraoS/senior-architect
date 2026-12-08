package com.senior.parcelpath.core.api;

/**
 * Business or validation failure of ParcelPath that maps one-to-one to an HTTP status and a stable error code.
 *
 * <p>The runtimes turn it into the uniform error body {@link ErrorBody}; the gRPC server maps {@link #code()} to a gRPC
 * status. Messages are fixed English texts and never contain internals (class names, stack traces, file paths).</p>
 */
public class ParcelPathException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int httpStatus;
    private final String code;

    /**
     * Creates the exception.
     *
     * @param httpStatus the HTTP status of the REST answer (for example 400, 404, 409)
     * @param code       the stable error code (for example {@code invalid_cursor})
     * @param message    a short fixed English text safe to show to a client
     */
    public ParcelPathException(int httpStatus, String code, String message) {
        super(message);
        this.httpStatus = httpStatus;
        this.code = code;
    }

    /** Returns the HTTP status of the REST answer. */
    public int httpStatus() {
        return httpStatus;
    }

    /** Returns the stable error code. */
    public String code() {
        return code;
    }
}
