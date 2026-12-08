package com.senior.ordertown.shared;

import java.util.Objects;

/**
 * Shared kernel: the one business exception every module throws. It carries a {@link ErrorKind} (which becomes the HTTP
 * status in the composition root), a stable machine readable {@code code} (the {@code error} field of the contract body)
 * and a human readable message. The kernel stays framework-free: this class knows nothing about HTTP.
 */
public class DomainException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ErrorKind kind;
    private final String code;

    /**
     * Creates the exception.
     *
     * @param kind    the class of failure (mapped to a status by the platform)
     * @param code    the stable error code, for example {@code insufficient_stock}
     * @param message the human readable message (free text, never a stack or class name)
     */
    public DomainException(ErrorKind kind, String code, String message) {
        super(message);
        this.kind = Objects.requireNonNull(kind, "kind");
        this.code = Objects.requireNonNull(code, "code");
    }

    /**
     * Returns the class of failure.
     *
     * @return the kind
     */
    public ErrorKind kind() {
        return kind;
    }

    /**
     * Returns the stable error code.
     *
     * @return the code
     */
    public String code() {
        return code;
    }
}
