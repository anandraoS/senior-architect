package com.senior.phonerush.api;

import java.util.function.Supplier;

/**
 * Per-request context: a request id and an optional absolute deadline. It lives in a {@link ThreadLocal}, which works on
 * platform and virtual threads alike but is NOT inherited by threads the application starts itself. Work handed to another
 * thread must capture the context explicitly with {@link #wrap(Runnable)} (scenario S02-10 shows the failure and the fix).
 * Java 21 offers scoped values only as a preview feature, so they are deliberately not used.
 */
public final class RequestContext {

    private static final ThreadLocal<RequestContext> CURRENT = new ThreadLocal<>();

    private final String requestId;
    private final long deadlineNanos;
    private final boolean hasDeadline;

    private RequestContext(String requestId, long deadlineNanos, boolean hasDeadline) {
        this.requestId = requestId;
        this.deadlineNanos = deadlineNanos;
        this.hasDeadline = hasDeadline;
    }

    /** Creates a context; {@code deadlineMs <= 0} means no deadline. */
    public static RequestContext of(String requestId, long deadlineMs) {
        if (deadlineMs <= 0) {
            return new RequestContext(requestId, 0L, false);
        }
        return new RequestContext(requestId, System.nanoTime() + deadlineMs * 1_000_000L, true);
    }

    static void set(RequestContext context) {
        CURRENT.set(context);
    }

    static void clear() {
        CURRENT.remove();
    }

    /** The context bound to the calling thread, or null when none was bound. */
    public static RequestContext current() {
        return CURRENT.get();
    }

    /** The request id on this thread, or {@code "none"} when the context did not reach it. */
    public static String currentRequestId() {
        RequestContext context = CURRENT.get();
        return context == null ? "none" : context.requestId;
    }

    /** Milliseconds left before the deadline on this thread; {@code Long.MAX_VALUE} when there is none. */
    public static long remainingMs() {
        RequestContext context = CURRENT.get();
        if (context == null || !context.hasDeadline) {
            return Long.MAX_VALUE;
        }
        long left = (context.deadlineNanos - System.nanoTime()) / 1_000_000L;
        return Math.max(left, 0L);
    }

    /** Throws 504 when a deadline exists and is spent. Call between the steps of a request. */
    public static void requireTime() {
        if (remainingMs() == 0L) {
            throw new ApiException(504, "deadline_exceeded", "request deadline exceeded");
        }
    }

    public String requestId() {
        return requestId;
    }

    /** Captures this thread's context and re-binds it on whichever thread runs the returned task. */
    public static Runnable wrap(Runnable task) {
        RequestContext captured = CURRENT.get();
        return () -> {
            RequestContext previous = CURRENT.get();
            if (captured == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(captured);
            }
            try {
                task.run();
            } finally {
                if (previous == null) {
                    CURRENT.remove();
                } else {
                    CURRENT.set(previous);
                }
            }
        };
    }

    /**
     * Supplier flavour of {@link #wrap(Runnable)}. It has its own name on purpose: a method reference such as
     * {@code RequestContext::currentRequestId} fits both functional interfaces, so overloading {@code wrap} would be ambiguous.
     */
    public static <T> Supplier<T> wrapSupplier(Supplier<T> task) {
        RequestContext captured = CURRENT.get();
        return () -> {
            RequestContext previous = CURRENT.get();
            if (captured == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(captured);
            }
            try {
                return task.get();
            } finally {
                if (previous == null) {
                    CURRENT.remove();
                } else {
                    CURRENT.set(previous);
                }
            }
        };
    }
}
