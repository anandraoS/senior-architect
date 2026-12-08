package com.senior.payplay.core;

import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentEventView;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.ProviderView;
import com.senior.payplay.core.view.ReconcileReport;
import com.senior.payplay.core.view.RefundResult;
import com.senior.payplay.core.view.WebhookResult;

import java.util.List;

/**
 * The single seam used by the web layer.
 *
 * <p>Patterns and principles: Facade, GRASP Controller, Dependency Inversion. The controllers depend on
 * this interface only; {@link PaymentService} (the refactored engine) and the coupled legacy baseline
 * both implement it, so the same HTTP tests and scenarios drive both engines.
 */
public interface PaymentFacade {

    PayResult pay(PayCommand c);

    PaymentView get(String paymentId);

    List<PaymentView> forOrder(String orderId);

    List<PaymentEventView> events(String paymentId);

    RefundResult refund(RefundCommand c);

    WebhookResult webhook(String provider, String signature, byte[] rawBody);

    ReconcileReport reconcile();

    List<ProviderView> providers();

    void reset();
}
