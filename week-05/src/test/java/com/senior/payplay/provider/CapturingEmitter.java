package com.senior.payplay.provider;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Hand-written fake of {@link WebhookEmitter}: records every emission (provider name and body) and whether it was
 * called from a daemon thread. Thread safe (the simulator's scheduler thread writes, the test thread reads).
 */
public final class CapturingEmitter implements WebhookEmitter {

    private final List<String> bodies = new CopyOnWriteArrayList<>();
    private final List<String> providers = new CopyOnWriteArrayList<>();
    private final AtomicBoolean everNonDaemon = new AtomicBoolean();

    @Override
    public void emit(String providerName, String jsonBody) {
        if (!Thread.currentThread().isDaemon()) {
            everNonDaemon.set(true);
        }
        providers.add(providerName);
        bodies.add(jsonBody); // added last: size() > 0 implies providerName is already visible
    }

    public int size() {
        return bodies.size();
    }

    public List<String> bodies() {
        return List.copyOf(bodies);
    }

    public List<String> providers() {
        return List.copyOf(providers);
    }

    public boolean everCalledFromNonDaemonThread() {
        return everNonDaemon.get();
    }
}
