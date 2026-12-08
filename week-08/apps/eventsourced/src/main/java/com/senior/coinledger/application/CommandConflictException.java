package com.senior.coinledger.application;

/**
 * Application exception: a command id was reused for a DIFFERENT command (another type or other points), HTTP 409
 * {@code command_conflict}. The same command id with the same type and points is a harmless replay, not an error.
 */
public final class CommandConflictException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String memberId;
    private final String commandId;

    /**
     * Creates the exception.
     *
     * @param memberId  the member id
     * @param commandId the reused command id
     */
    public CommandConflictException(String memberId, String commandId) {
        super("command " + commandId + " was already used for a different command");
        this.memberId = memberId;
        this.commandId = commandId;
    }

    /**
     * The member the command id was used on.
     *
     * @return the member id
     */
    public String memberId() {
        return memberId;
    }

    /**
     * The reused command id.
     *
     * @return the command id
     */
    public String commandId() {
        return commandId;
    }
}
