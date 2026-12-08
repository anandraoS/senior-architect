package com.senior.ordertown.ordering.internal;

/**
 * Module internal (ordering): the lifecycle states of an order and the ONE table of allowed transitions.
 *
 * <pre>
 *   CONFIRMED --> INVOICED --> SHIPPED
 *       |
 *       +-----> CANCELLED
 * </pre>
 *
 * <p>Role: the state machine's rule table. Everything else (the cancel endpoint, the event subscriber) asks
 * {@link #canMoveTo(OrderStatus)} instead of repeating the rules, so a late or duplicate event can never move an order
 * backwards or out of {@code CANCELLED}. {@code SHIPPED} and {@code CANCELLED} are terminal.
 */
public enum OrderStatus {

    /** Stock is reserved and {@code OrderConfirmed} was published. */
    CONFIRMED,
    /** The invoice was issued. */
    INVOICED,
    /** The shipment was created (terminal). */
    SHIPPED,
    /** The order was cancelled while CONFIRMED (terminal). */
    CANCELLED;

    /**
     * Whether the order may move from this state to {@code next}.
     *
     * @param next the target state
     * @return {@code true} only for CONFIRMED to INVOICED, CONFIRMED to CANCELLED and INVOICED to SHIPPED
     */
    public boolean canMoveTo(OrderStatus next) {
        return switch (this) {
            case CONFIRMED -> next == INVOICED || next == CANCELLED;
            case INVOICED -> next == SHIPPED;
            case SHIPPED, CANCELLED -> false;
        };
    }

    /**
     * Whether no transition leaves this state.
     *
     * @return {@code true} for SHIPPED and CANCELLED
     */
    public boolean isTerminal() {
        return this == SHIPPED || this == CANCELLED;
    }
}
