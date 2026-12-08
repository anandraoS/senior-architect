package com.senior.ordertown.baseline.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Web plumbing (area {@code other}): the lab guard of every {@code /lab/**} request, the same rule as in the modular app.
 * <ol>
 *   <li>flag {@code ordertown.lab.enabled} off: every method answers 404 {@code not_found} (checked BEFORE the guard);</li>
 *   <li>the {@code Host} header must be {@code 127.0.0.1:<port>} or {@code localhost:<port>} (the port the request really
 *       arrived on), else 403 {@code forbidden_host}: this stops DNS rebinding;</li>
 *   <li>every POST needs the header {@code X-OrderTown-Lab: 1}, else 400 {@code lab_header_required}: a custom header forces
 *       a CORS preflight that no endpoint answers, so a simple cross-origin form POST cannot reach the lab.</li>
 * </ol>
 * The decision itself is the static {@link #decide} method, which needs no servlet and is tested with plain JUnit. No CORS
 * configuration exists anywhere. This is NOT authentication.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class LabGuardFilter extends OncePerRequestFilter {

    /** Name of the required custom header. */
    public static final String LAB_HEADER = "X-OrderTown-Lab";

    /** Outcome of the guard. */
    public enum Decision {
        /** The request may continue to the lab controller. */
        PASS,
        /** The lab flag is off. */
        NOT_FOUND,
        /** The Host header is not a loopback host with the server port. */
        FORBIDDEN_HOST,
        /** A POST without the lab header. */
        HEADER_REQUIRED
    }

    private final boolean labEnabled;

    /**
     * Creates the filter.
     *
     * @param environment source of {@code ordertown.lab.enabled} (default false)
     */
    public LabGuardFilter(Environment environment) {
        this.labEnabled = environment.getProperty("ordertown.lab.enabled", Boolean.class, Boolean.FALSE);
    }

    /**
     * The pure guard decision.
     *
     * @param labEnabled the lab flag
     * @param method     the HTTP method
     * @param hostHeader the raw Host header, may be null
     * @param localPort  the port the request arrived on
     * @param labHeader  the raw {@code X-OrderTown-Lab} header, may be null
     * @return what the filter must do
     */
    public static Decision decide(boolean labEnabled, String method, String hostHeader, int localPort, String labHeader) {
        if (!labEnabled) {
            return Decision.NOT_FOUND;
        }
        String host = hostHeader == null ? "" : hostHeader.strip().toLowerCase(Locale.ROOT);
        if (!host.equals("127.0.0.1:" + localPort) && !host.equals("localhost:" + localPort)) {
            return Decision.FORBIDDEN_HOST;
        }
        if ("POST".equals(method) && !"1".equals(labHeader == null ? null : labHeader.strip())) {
            return Decision.HEADER_REQUIRED;
        }
        return Decision.PASS;
    }

    /**
     * True when a path belongs to the lab. Path parameters ({@code ;x=1}) are removed first, because Spring ignores them
     * when it matches the path and the guard must not be bypassable with {@code /lab;x=1/reset}.
     *
     * @param path a request URI or servlet path, may be null
     * @return true for {@code /lab} and everything below it
     */
    public static boolean isLabPath(String path) {
        if (path == null) {
            return false;
        }
        String clean = path.replaceAll(";[^/]*", "");
        return clean.equals("/lab") || clean.startsWith("/lab/");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !isLabPath(request.getRequestURI()) && !isLabPath(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Decision decision = decide(labEnabled, request.getMethod(), request.getHeader("Host"), request.getLocalPort(),
                request.getHeader(LAB_HEADER));
        switch (decision) {
            case PASS -> chain.doFilter(request, response);
            case NOT_FOUND -> reject(response, Errors.notFound());
            case FORBIDDEN_HOST -> reject(response, Errors.forbiddenHost());
            case HEADER_REQUIRED -> reject(response, Errors.labHeaderRequired());
        }
    }

    private void reject(HttpServletResponse response, ApiException error) throws IOException {
        byte[] body = JsonSupport.error(error.status(), error.code(), error.getMessage()).getBytes(StandardCharsets.UTF_8);
        response.setStatus(error.status());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
        response.getOutputStream().flush();
    }
}
