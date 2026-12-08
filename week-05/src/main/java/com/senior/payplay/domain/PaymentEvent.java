package com.senior.payplay.domain;

import java.time.Instant;

/**
 * One entry of a payment's history: sequence number (from 1), the status before and after, the trigger,
 * a free-text detail and the time. Immutable value, appended by {@link Payment#apply}.
 */
public record PaymentEvent(int seq, PaymentStatus from, PaymentStatus to, PaymentTrigger trigger,
                           String detail, Instant at) {
}
