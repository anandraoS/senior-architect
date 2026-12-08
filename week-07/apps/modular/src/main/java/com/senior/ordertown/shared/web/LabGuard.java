package com.senior.ordertown.shared.web;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/**
 * Shared kernel web support: the decision logic of the LAB GUARD as plain static methods (no servlet type), so every rule
 * is tested with plain JUnit; the servlet filter in the composition root only reads the request and calls {@link #check}.
 *
 * <p>Why it exists (brief section 3.1, ADR-013): a token-less loopback lab can still be reached by a browser through a
 * simple cross-origin POST or a DNS-rebinding page. Two cheap checks raise the bar: the {@code Host} header must be
 * {@code 127.0.0.1:<port>} or {@code localhost:<port>} (a rebound name carries another host), and every POST must carry
 * {@code X-OrderTown-Lab: 1} (a custom header forces a CORS preflight, which no endpoint answers). It is not
 * authentication. The order of the checks is part of the contract: flag off (404) first, then host (403), then header (400).
 */
public final class LabGuard {

    /** The custom header every lab POST must carry. */
    public static final String HEADER = "X-OrderTown-Lab";

    /** The only accepted value of {@link #HEADER}. */
    public static final String HEADER_VALUE = "1";

    private LabGuard() {
    }

    /**
     * A refusal of the guard.
     *
     * @param status  the HTTP status
     * @param code    the error code of the contract body
     * @param message the message of the contract body
     */
    public record Rejection(int status, String code, String message) {

        /**
         * Returns the contract error body of this refusal.
         *
         * @return the JSON text
         */
        public String body() {
            return ApiJson.error(status, code, message);
        }
    }

    /**
     * Tells whether a request URI addresses {@code /lab/**}. It errs on the side of matching: path parameters
     * ({@code ;x=y}), percent-encoding, repeated slashes, dot segments and letter case are normalised the way a router
     * might, so that a disguised path cannot slip past the guard. An undecodable URI counts as a lab path.
     *
     * @param requestUri the raw request URI (not the decoded path)
     * @return true when the first path segment is {@code lab}
     */
    public static boolean isLabPath(String requestUri) {
        if (requestUri == null) {
            return false;
        }
        String path = stripPathParameters(requestUri);
        try {
            path = URLDecoder.decode(path.replace("+", "%2B"), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return true;
        }
        path = stripPathParameters(path);
        Deque<String> segments = new ArrayDeque<>();
        for (String segment : path.split("/")) {
            if (segment.isEmpty() || ".".equals(segment)) {
                continue;
            }
            if ("..".equals(segment)) {
                segments.pollLast();
                continue;
            }
            segments.addLast(segment);
        }
        return !segments.isEmpty() && "lab".equalsIgnoreCase(segments.peekFirst());
    }

    /**
     * Tells whether a {@code Host} header names this server on a loopback name.
     *
     * @param hostHeader the Host header value, may be null
     * @param localPort  the port the request arrived on (taken from the connection, not from the header)
     * @return true for {@code 127.0.0.1:<port>} or {@code localhost:<port>}
     */
    public static boolean isAllowedHost(String hostHeader, int localPort) {
        if (hostHeader == null) {
            return false;
        }
        return hostHeader.equals("127.0.0.1:" + localPort) || hostHeader.equalsIgnoreCase("localhost:" + localPort);
    }

    /**
     * Tells whether the lab header value is the required one.
     *
     * @param value the value of {@link #HEADER}, may be null
     * @return true only for {@code 1}
     */
    public static boolean hasLabHeader(String value) {
        return HEADER_VALUE.equals(value);
    }

    /**
     * Applies the guard to one {@code /lab/**} request.
     *
     * @param labEnabled the value of {@code ordertown.lab.enabled}
     * @param method     the HTTP method
     * @param hostHeader the Host header, may be null
     * @param localPort  the local port of the connection
     * @param labHeader  the value of {@link #HEADER}, may be null
     * @return the refusal, or empty when the request may proceed
     */
    public static Optional<Rejection> check(boolean labEnabled, String method, String hostHeader, int localPort,
                                            String labHeader) {
        if (!labEnabled) {
            return Optional.of(reject(404, "not_found"));
        }
        if (!isAllowedHost(hostHeader, localPort)) {
            return Optional.of(reject(403, "forbidden_host"));
        }
        if ("POST".equals(method) && !hasLabHeader(labHeader)) {
            return Optional.of(reject(400, "lab_header_required"));
        }
        return Optional.empty();
    }

    private static Rejection reject(int status, String code) {
        return new Rejection(status, code, ApiJson.standardMessage(code));
    }

    /** Removes {@code ;...} up to the next slash from every segment. */
    private static String stripPathParameters(String path) {
        StringBuilder out = new StringBuilder(path.length());
        boolean skipping = false;
        for (int i = 0; i < path.length(); i++) {
            char c = path.charAt(i);
            if (c == '/') {
                skipping = false;
                out.append(c);
            } else if (c == ';') {
                skipping = true;
            } else if (!skipping) {
                out.append(c);
            }
        }
        return out.toString();
    }
}
