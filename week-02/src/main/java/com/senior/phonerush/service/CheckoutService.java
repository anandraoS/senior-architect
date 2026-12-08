package com.senior.phonerush.service;

import org.springframework.stereotype.Service;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.api.RequestContext;

/**
 * Entry point for checkout: spend the request's remaining deadline on admission, then reserve through whichever strategy is
 * configured. Admission uses the protected {@code checkout} lane, so reads can never take its permits.
 */
@Service
public class CheckoutService {

    private final Admission admission;
    private final CheckoutStrategy strategy;

    public CheckoutService(Admission admission, CheckoutStrategy strategy) {
        this.admission = admission;
        this.strategy = strategy;
    }

    public ReserveOutcome reserve(ReserveCommand command) {
        RequestContext.requireTime();
        return admission.checkout().execute(RequestContext.remainingMs(), () -> strategy.reserve(command));
    }
}
