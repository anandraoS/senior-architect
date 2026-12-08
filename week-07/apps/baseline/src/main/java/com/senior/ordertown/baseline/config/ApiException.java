package com.senior.ordertown.baseline.config;

/**
 * Web plumbing (area {@code other}): a failure that carries its own HTTP status and contract error code.
 *
 * <p>BASELINE FLAW: services and repositories throw this web-level exception directly, so every layer knows about HTTP
 * status codes. The modular app throws a framework-free {@code DomainException} with an {@code ErrorKind} from the shared
 * kernel and lets the platform web layer map the kind to a status.
 */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;
    private final String code;

    /**
     * Creates the exception.
     *
     * @param status  HTTP status
     * @param code    contract error code such as {@code insufficient_stock}
     * @param message free text for the body
     */
    public ApiException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    /** The HTTP status. */
    public int status() {
        return status;
    }

    /** The contract error code. */
    public String code() {
        return code;
    }
}
