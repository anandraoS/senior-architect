package com.senior.coinledger.application;

/**
 * Application exception: the member has no events (HTTP 404 {@code member_not_found}). A member is not created by a
 * separate step; the first {@code earn} creates the stream, so "not found" means "no events".
 */
public final class MemberNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String memberId;

    /**
     * Creates the exception.
     *
     * @param memberId the member id that has no events
     */
    public MemberNotFoundException(String memberId) {
        super("member " + memberId + " has no events");
        this.memberId = memberId;
    }

    /**
     * The member that was not found.
     *
     * @return the member id
     */
    public String memberId() {
        return memberId;
    }
}
