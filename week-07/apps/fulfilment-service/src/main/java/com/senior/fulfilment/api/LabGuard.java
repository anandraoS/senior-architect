package com.senior.fulfilment.api;

import java.util.Optional;

/**
 * API layer: the pure decision of the lab guard, with no servlet and no Spring type, so it is tested with plain JUnit. The
 * {@link LabGuardFilter} only feeds it the facts of a request.
 *
 * <p>Order of the checks (the contract): (1) lab flag off: 404 not_found for every method, BEFORE the guard, so a disabled
 * lab does not even reveal that a guard exists; (2) the Host header must be {@code 127.0.0.1:<port>} or
 * {@code localhost:<port>} with the port the request arrived on, else 403 forbidden_host (blocks DNS rebinding: a rebound
 * name carries another Host); (3) a POST must carry {@code X-OrderTown-Lab: 1}, else 400 lab_header_required (a custom header
 * forces a CORS preflight, which no endpoint answers, so a browser page cannot send a simple cross-origin POST).
 */
public final class LabGuard {

    /** Name of the header a lab POST must carry. */
    public static final String LAB_HEADER = "X-OrderTown-Lab";
    /** Value of the header a lab POST must carry. */
    public static final String LAB_HEADER_VALUE = "1";

    private LabGuard() {
    }

    /**
     * Tells whether a request path belongs to the lab.
     *
     * @param path the decoded request path, may be null
     * @return true for {@code /lab} and everything under {@code /lab/}
     */
    public static boolean isLabPath(String path) {
        return path != null && (path.equals("/lab") || path.startsWith("/lab/"));
    }

    /**
     * Judges a lab request.
     *
     * @param labEnabled the value of {@code fulfilment.lab.enabled}
     * @param method     the HTTP method
     * @param hostHeader the Host header, may be null
     * @param labHeader  the value of the {@code X-OrderTown-Lab} header, may be null
     * @param localPort  the port the request arrived on
     * @return empty when the request may proceed, otherwise the error to answer
     */
    public static Optional<ApiError> check(boolean labEnabled, String method, String hostHeader, String labHeader,
                                           int localPort) {
        if (!labEnabled) {
            return Optional.of(ApiErrors.NOT_FOUND);
        }
        if (!hostAllowed(hostHeader, localPort)) {
            return Optional.of(ApiErrors.FORBIDDEN_HOST);
        }
        if ("POST".equals(method) && !LAB_HEADER_VALUE.equals(labHeader)) {
            return Optional.of(ApiErrors.LAB_HEADER_REQUIRED);
        }
        return Optional.empty();
    }

    private static boolean hostAllowed(String hostHeader, int localPort) {
        if (hostHeader == null) {
            return false;
        }
        return hostHeader.equalsIgnoreCase("127.0.0.1:" + localPort)
                || hostHeader.equalsIgnoreCase("localhost:" + localPort);
    }
}
