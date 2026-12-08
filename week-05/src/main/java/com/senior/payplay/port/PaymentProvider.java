package com.senior.payplay.port;

/**
 * The single abstraction the core depends on (Dependency Inversion): a payment provider is charge + refund + status
 * plus a name and its declared capabilities. Every adapter and every decorator is substitutable for every other one
 * (Liskov; the contract test runs the same expectations against each adapter).
 */
public interface PaymentProvider extends ChargePort, RefundPort, StatusPort {

    String name();

    ProviderCapabilities capabilities();
}
