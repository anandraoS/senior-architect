package com.senior.parcelpath.mvc.api;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * First filter of the chain: gives every response an {@code X-Request-Id}. An incoming id of 1-64 characters from
 * {@code [A-Za-z0-9_-]} is echoed; anything else (too long, odd characters that could forge log lines) is replaced by a fresh
 * UUID. The id is also stored as a request attribute so controllers and the exception handler can log and forward it.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestIdFilter extends OncePerRequestFilter {

    /** Request attribute holding the effective request id. */
    public static final String ATTRIBUTE = "parcelpath.requestId";

    /** Name of the request and response header. */
    public static final String HEADER = "X-Request-Id";

    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String presented = request.getHeader(HEADER);
        String requestId = presented != null && ID.matcher(presented).matches() ? presented : UUID.randomUUID().toString();
        request.setAttribute(ATTRIBUTE, requestId);
        response.setHeader(HEADER, requestId);
        chain.doFilter(request, response);
    }

    /**
     * Reads the effective request id of a request, or a fresh UUID when the filter did not run.
     *
     * @param request the current request
     * @return a header-safe request id
     */
    public static String of(HttpServletRequest request) {
        Object value = request.getAttribute(ATTRIBUTE);
        return value instanceof String s ? s : UUID.randomUUID().toString();
    }
}
