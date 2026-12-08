package com.senior.ordertown.ordering.internal;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Component;

import com.senior.ordertown.shared.Resettable;

/**
 * Module internal (ordering): the order id generator, {@code ORD-} plus six digits starting at 000001.
 *
 * <p>Role: sequence owned by the ordering module. A lab reset restarts it, so it is {@link Resettable}. An id is
 * burned when an order is rejected after the id was drawn (documented limitation 16 of the brief); the sequence never
 * hands out the same id twice, also under concurrency.
 */
@Component
public class OrderIdSequence implements Resettable {

    private static final int MAX = 999_999;

    private final AtomicInteger counter = new AtomicInteger();

    /**
     * Draws the next id.
     *
     * @return {@code ORD-000001}, {@code ORD-000002}, ...
     * @throws IllegalStateException when the six-digit range is exhausted
     */
    public String next() {
        int value = counter.incrementAndGet();
        if (value > MAX) {
            throw new IllegalStateException("order id range exhausted");
        }
        return String.format(Locale.ROOT, "ORD-%06d", value);
    }

    /** Restarts the sequence at 000001 (lab reset). */
    @Override
    public void reset() {
        counter.set(0);
    }
}
