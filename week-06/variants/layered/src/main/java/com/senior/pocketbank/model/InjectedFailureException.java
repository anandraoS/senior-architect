package com.senior.pocketbank.model;

/**
 * The failure thrown by the lab's fault point (the layered variant's own RuntimeException subclass for injected
 * failures). It leaves the {@code @Transactional} service method, so the JDBC transaction rolls back; the web layer maps
 * it to 500 {@code transfer_failed} without showing the class or the point.
 */
public class InjectedFailureException extends TransferFailedException {

    private static final long serialVersionUID = 1L;

    private final String point;

    /**
     * Creates the exception.
     *
     * @param point the name of the failure point that fired (for logs only)
     */
    public InjectedFailureException(String point) {
        super();
        this.point = point;
    }

    /** The name of the failure point that fired, for logs only. */
    public String point() {
        return point;
    }
}
