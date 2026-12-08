package com.senior.payplay.domain.state;

import com.senior.payplay.domain.IllegalTransitionException;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;

/**
 * State pattern: one implementation per {@link PaymentStatus}. Each state knows which triggers it
 * accepts and which state follows; a payment holds the current state and delegates to it, so there is no
 * central switch over statuses (polymorphism instead of conditionals, Open/Closed for new statuses).
 *
 * <p>Implementations are stateless singletons, hence safe to share between all payments and threads.
 */
public interface PaymentState {

    /** The status this state represents. */
    PaymentStatus status();

    /** True when {@link #next(PaymentTrigger)} would succeed. */
    boolean accepts(PaymentTrigger t);

    /**
     * The state that follows after the trigger.
     *
     * @throws IllegalTransitionException (409 {@code illegal_transition}) when this state does not accept it
     */
    PaymentState next(PaymentTrigger t);
}
