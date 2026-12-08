package com.senior.payplay.provider;

import com.senior.payplay.port.PaymentProvider;

import java.time.Clock;

/**
 * Factory (Open/Closed): a recipe for one provider. Each provider ships its own blueprint as a Spring component, the
 * {@link ProviderFactory} discovers them all through the injected list and builds the enabled ones by name. Adding a
 * provider means adding a blueprint and an adapter; no existing production class changes.
 */
public interface ProviderBlueprint {

    /** The provider's unique name, for example {@code cardco}; it must equal {@code create(clock).name()}. */
    String name();

    /** Creates the bare provider (an adapter); the factory wraps it in the decorators. */
    PaymentProvider create(Clock clock);
}
