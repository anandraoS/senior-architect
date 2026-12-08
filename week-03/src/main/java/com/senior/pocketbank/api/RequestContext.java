package com.senior.pocketbank.api;

/**
 * Per-request context: the request id. It lives in a {@link ThreadLocal}, which is NOT inherited by threads the application
 * starts itself; the lab probes that use their own threads therefore do not carry it (and do not need it).
 */
public final class RequestContext {

    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private RequestContext() {
    }

    static void set(String requestId) {
        CURRENT.set(requestId);
    }

    static void clear() {
        CURRENT.remove();
    }

    /** The request id bound to the calling thread, or {@code "none"} when no request is being served on it. */
    public static String currentRequestId() {
        String id = CURRENT.get();
        return id == null ? "none" : id;
    }
}
