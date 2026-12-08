package com.senior.payplay.idempotency;

import com.senior.payplay.domain.PayPlayException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Idempotency registry (GRASP Pure Fabrication: a class that exists for a technical need, not for a
 * business concept). A client key plus a scope ("pay" or "refund") is claimed atomically: exactly one
 * caller gets a {@code fresh} claim and creates the resource; every duplicate gets the same future and
 * waits for the resource id, so ten concurrent identical requests produce one payment and nine replays.
 *
 * <p>Failure handling: errors are never stored. When the creator fails before a resource exists it calls
 * {@link #abandon}, which removes the entry (the client may retry with the same key) and releases the
 * waiting duplicates with 409 {@code idempotency_abandoned}. The creator must complete or abandon the
 * claim in a {@code finally}, otherwise duplicates wait until their timeout (503).
 *
 * <p>Known limitation (defect 7): no expiry and no size bound.
 */
public final class IdempotencyRegistry {

    /** Texts of the two errors this class raises; each code has exactly one message. */
    public static final String MSG_IN_PROGRESS = "The original request with this idempotency key is still in progress";
    public static final String MSG_ABANDONED = "The original request with this idempotency key failed before a result existed";

    private record Key(String scope, String key) {
    }

    /** One claimed key. The monitor of the entry makes "complete or abandon, exactly once" atomic. */
    private static final class Entry {
        final String fingerprint;
        final CompletableFuture<String> future = new CompletableFuture<>();

        Entry(String fingerprint) {
            this.fingerprint = fingerprint;
        }
    }

    private final ConcurrentHashMap<Key, Entry> entries = new ConcurrentHashMap<>();

    public IdempotencyRegistry() {
        // empty registry
    }

    /**
     * Atomic claim. The first caller for (scope, key) is fresh; later callers are duplicates and carry
     * whether their fingerprint equals the first one's.
     */
    public Claim claim(String scope, String key, String fingerprint) {
        Entry mine = new Entry(fingerprint);
        Entry existing = entries.putIfAbsent(new Key(scope, key), mine);
        if (existing == null) {
            return new Claim(true, true, mine.future);
        }
        return new Claim(false, existing.fingerprint.equals(fingerprint), existing.future);
    }

    /** Publishes the resource id to all waiting duplicates. No effect when absent or already finished. */
    public void complete(String scope, String key, String resourceId) {
        Entry e = entries.get(new Key(scope, key));
        if (e == null) {
            return;
        }
        synchronized (e) {
            e.future.complete(resourceId);
        }
    }

    /**
     * The creation failed before a resource existed: the entry is removed so that the same key can be
     * retried, and the waiters are released with 409 {@code idempotency_abandoned}. No effect when the
     * claim was already completed (a resource exists, the entry must stay).
     */
    public void abandon(String scope, String key) {
        Key k = new Key(scope, key);
        Entry e = entries.get(k);
        if (e == null) {
            return;
        }
        synchronized (e) {
            if (e.future.isDone()) {
                return;
            }
            entries.remove(k, e); // remove first: a retry after the release must find the slot free
            e.future.completeExceptionally(new PayPlayException(409, "idempotency_abandoned", MSG_ABANDONED));
        }
    }

    /** Drops every entry; pending waiters are released as abandoned so that no thread hangs (lab reset). */
    public void clear() {
        List<Entry> pending = new ArrayList<>(entries.values());
        entries.clear();
        for (Entry e : pending) {
            synchronized (e) {
                e.future.completeExceptionally(new PayPlayException(409, "idempotency_abandoned", MSG_ABANDONED));
            }
        }
    }

    public int size() {
        return entries.size();
    }

    /** Result of {@link #claim}: who owns the key and how a duplicate gets the resource id. */
    public static final class Claim {
        private final boolean fresh;
        private final boolean fingerprintMatches;
        private final CompletableFuture<String> future;

        private Claim(boolean fresh, boolean fingerprintMatches, CompletableFuture<String> future) {
            this.fresh = fresh;
            this.fingerprintMatches = fingerprintMatches;
            this.future = future;
        }

        /** True for the caller that must create the resource. */
        public boolean fresh() {
            return fresh;
        }

        /** True when the request body of this call equals the one that created the entry. */
        public boolean fingerprintMatches() {
            return fingerprintMatches;
        }

        /**
         * Waits for the resource id published by {@link IdempotencyRegistry#complete}.
         *
         * @throws PayPlayException 503 {@code request_in_progress} on timeout or interruption (the
         *                          interrupt flag is restored); 409 {@code idempotency_abandoned} when the
         *                          creator gave up
         */
        public String awaitResourceId(long timeoutMs) {
            try {
                return future.get(Math.max(0L, timeoutMs), TimeUnit.MILLISECONDS);
            } catch (TimeoutException e) {
                throw new PayPlayException(503, "request_in_progress", MSG_IN_PROGRESS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new PayPlayException(503, "request_in_progress", MSG_IN_PROGRESS);
            } catch (ExecutionException e) {
                Throwable cause = e.getCause();
                if (cause instanceof PayPlayException p) {
                    // a fresh exception per waiter: the stored one would carry a foreign stack trace
                    throw new PayPlayException(p.httpStatus(), p.code(), p.getMessage());
                }
                throw new PayPlayException(409, "idempotency_abandoned", MSG_ABANDONED);
            }
        }
    }
}
