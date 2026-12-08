package com.senior.ordertown.fulfilment.internal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.senior.ordertown.fulfilment.FulfilmentPort;
import com.senior.ordertown.fulfilment.internal.local.LocalFulfilmentPort;
import com.senior.ordertown.fulfilment.internal.local.LocalShipmentLedger;
import com.senior.ordertown.fulfilment.internal.remote.HttpFulfilmentPort;

/**
 * Module internal (fulfilment, configuration): chooses the {@code FulfilmentPort} adapter by the property
 * {@code ordertown.fulfilment.mode}. {@code in-process} (also when the property is absent) gives the
 * {@link LocalFulfilmentPort} together with its resettable {@link LocalShipmentLedger}; {@code remote} gives the
 * {@link HttpFulfilmentPort}. Exactly one port bean exists in either mode, so the subscriber is wired identically; the
 * extraction exercise changes this class and nothing else.
 *
 * <p>The module reads its own settings with {@code @Value} and defaults (500 ms connect, 2000 ms read,
 * {@code http://127.0.0.1:20703}); it does not use any platform class. Validation of the values (loopback URL, ranges)
 * is the platform's startup check, so that a bad value stops the application before the first request.
 */
@Configuration(proxyBeanMethods = false)
public class PortSelection {

    /**
     * The state of the in-process adapter (a {@code Resettable}, so the lab reset restarts the shipment sequence).
     *
     * @return a new ledger
     */
    @Bean
    @ConditionalOnProperty(name = "ordertown.fulfilment.mode", havingValue = "in-process", matchIfMissing = true)
    public LocalShipmentLedger localShipmentLedger() {
        return new LocalShipmentLedger();
    }

    /**
     * The in-process adapter.
     *
     * @param ledger the sequence and receipts of this process
     * @return the port used in {@code in-process} mode
     */
    @Bean
    @ConditionalOnProperty(name = "ordertown.fulfilment.mode", havingValue = "in-process", matchIfMissing = true)
    public LocalFulfilmentPort localFulfilmentPort(LocalShipmentLedger ledger) {
        return new LocalFulfilmentPort(ledger);
    }

    /**
     * The HTTP adapter for the extracted service.
     *
     * @param url              the service root
     * @param connectTimeoutMs connect timeout in milliseconds
     * @param readTimeoutMs    request timeout in milliseconds
     * @return the port used in {@code remote} mode
     */
    @Bean
    @ConditionalOnProperty(name = "ordertown.fulfilment.mode", havingValue = "remote")
    public HttpFulfilmentPort httpFulfilmentPort(
            @Value("${ordertown.fulfilment.url:http://127.0.0.1:20703}") String url,
            @Value("${ordertown.fulfilment.connect-timeout-ms:500}") int connectTimeoutMs,
            @Value("${ordertown.fulfilment.read-timeout-ms:2000}") int readTimeoutMs) {
        return new HttpFulfilmentPort(url, connectTimeoutMs, readTimeoutMs);
    }

    /**
     * Fails fast, with a message that names the property, for any mode other than {@code in-process} and
     * {@code remote}. Without this bean an unknown mode would leave the context without a {@code FulfilmentPort}, and the
     * startup would stop with an anonymous missing-bean error instead of a clear refusal (secure default: refuse, and say why).
     *
     * @param mode the configured mode
     * @return never returns normally
     * @throws IllegalStateException always, naming {@code ordertown.fulfilment.mode}
     */
    @Bean
    @ConditionalOnExpression("!'${ordertown.fulfilment.mode:in-process}'.equals('in-process')"
            + " and !'${ordertown.fulfilment.mode:in-process}'.equals('remote')")
    public FulfilmentPort unsupportedFulfilmentMode(@Value("${ordertown.fulfilment.mode:in-process}") String mode) {
        throw new IllegalStateException("ordertown.fulfilment.mode must be in-process or remote");
    }
}
