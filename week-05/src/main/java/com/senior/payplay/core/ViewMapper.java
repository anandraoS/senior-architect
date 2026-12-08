package com.senior.payplay.core;

import com.senior.payplay.core.view.PaymentEventView;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.RefundView;
import com.senior.payplay.domain.Payment;
import com.senior.payplay.domain.PaymentEvent;
import com.senior.payplay.domain.Refund;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Maps the domain aggregate to the read models of {@code core.view}. Pattern: Data Transfer Object
 * assembler. A payment is read under its own monitor (the aggregate synchronizes its mutators on the
 * instance) so a view never shows a half-applied transition.
 */
final class ViewMapper {

    private ViewMapper() {
    }

    /** UTC ISO-8601 with seconds and a trailing Z, e.g. 2026-01-05T10:00:00Z. */
    static String timestamp(Instant at) {
        return DateTimeFormatter.ISO_INSTANT.format(at.truncatedTo(ChronoUnit.SECONDS));
    }

    static PaymentView payment(Payment p) {
        synchronized (p) {
            return new PaymentView(p.id(), p.orderId(), p.amount(), p.currency(), p.method().name(),
                    p.instrumentMask(), p.provider(), p.fee(), p.status().name(), p.refundedAmount(),
                    p.failureCode(), timestamp(p.createdAt()), timestamp(p.updatedAt()));
        }
    }

    static PaymentEventView event(PaymentEvent e) {
        return new PaymentEventView(e.seq(), e.from() == null ? null : e.from().name(), e.to().name(),
                e.trigger() == null ? null : e.trigger().name(), e.detail(), timestamp(e.at()));
    }

    static RefundView refund(Payment p, Refund r) {
        synchronized (p) {
            return new RefundView(r.refundId(), p.id(), r.amount(), r.reason(), p.status().name(),
                    p.refundedAmount(), timestamp(r.at()));
        }
    }
}
