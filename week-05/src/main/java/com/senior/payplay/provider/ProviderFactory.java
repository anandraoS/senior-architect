package com.senior.payplay.provider;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.provider.decorator.MeteredProvider;
import com.senior.payplay.provider.decorator.ProviderMetrics;
import com.senior.payplay.provider.decorator.TimeoutGuardProvider;

import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Factory plus Decorator assembly. Knows only {@link ProviderBlueprint}s (never a concrete adapter), so a new provider
 * needs no change here (Open/Closed). Every provider it builds is {@code Metered(TimeoutGuard(adapter))}.
 *
 * <p>The factory owns the virtual-thread executor that the timeout guards run on; {@link #close()} shuts it down
 * (Spring calls it as the bean's destroy method).</p>
 */
public final class ProviderFactory implements AutoCloseable {

    private final Map<String, ProviderBlueprint> blueprints = new TreeMap<>();
    private final ProviderMetrics metrics;
    private final Clock clock;
    private final long timeoutMs;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public ProviderFactory(List<ProviderBlueprint> blueprints, ProviderMetrics metrics, Clock clock, long timeoutMs) {
        Objects.requireNonNull(blueprints, "blueprints");
        this.metrics = Objects.requireNonNull(metrics, "metrics");
        this.clock = Objects.requireNonNull(clock, "clock");
        if (timeoutMs < 1) {
            throw new IllegalArgumentException("timeoutMs must be at least 1");
        }
        this.timeoutMs = timeoutMs;
        for (ProviderBlueprint blueprint : blueprints) {
            if (this.blueprints.put(blueprint.name(), blueprint) != null) {
                throw new IllegalArgumentException("duplicate provider blueprint: " + blueprint.name());
            }
        }
    }

    /**
     * Builds the enabled providers.
     *
     * @throws IllegalArgumentException for an unknown name, or when a blueprint creates a provider whose name differs
     *                                  from the blueprint's name
     */
    public ProviderRegistry build(List<String> enabledNames) {
        Objects.requireNonNull(enabledNames, "enabledNames");
        Set<String> names = new LinkedHashSet<>(enabledNames); // a name listed twice is built once
        List<PaymentProvider> built = new ArrayList<>();
        for (String name : names) {
            ProviderBlueprint blueprint = name == null ? null : blueprints.get(name);
            if (blueprint == null) {
                throw new IllegalArgumentException("unknown provider: " + name + "; available: " + availableNames());
            }
            PaymentProvider adapter = blueprint.create(clock);
            if (!blueprint.name().equals(adapter.name())) {
                throw new IllegalArgumentException("blueprint " + blueprint.name() + " created a provider named "
                        + adapter.name());
            }
            built.add(new MeteredProvider(new TimeoutGuardProvider(adapter, executor, timeoutMs), metrics));
        }
        return new ProviderRegistry(built);
    }

    /** The names of every known blueprint, ascending. */
    public List<String> availableNames() {
        return List.copyOf(blueprints.keySet());
    }

    /** Stops the guard executor: calls still running are interrupted. Idempotent. */
    @Override
    public void close() {
        executor.shutdownNow();
        try {
            executor.awaitTermination(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
