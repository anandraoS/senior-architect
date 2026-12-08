package com.senior.phonerush.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Binds a {@link RequestContext} to the serving thread. {@code X-Request-Id} is accepted only when it is 1-64 characters of
 * {@code [A-Za-z0-9_-]} (so a client cannot inject log-forging characters); otherwise a UUID is generated. The optional
 * {@code X-Deadline-Ms} header (1..30000) is the caller's remaining time budget; anything else is rejected with 400 before
 * the request does any work. The id is echoed in the {@code X-Request-Id} response header.
 */
@Component("phoneRushRequestContextFilter")
public class RequestContextFilter extends OncePerRequestFilter {

    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");
    private static final long MAX_DEADLINE_MS = 30_000L;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String presentedId = request.getHeader("X-Request-Id");
        String requestId = presentedId != null && ID.matcher(presentedId).matches() ? presentedId : UUID.randomUUID().toString();
        long deadlineMs = 0L;
        String deadlineHeader = request.getHeader("X-Deadline-Ms");
        if (deadlineHeader != null) {
            try {
                deadlineMs = Long.parseLong(deadlineHeader.trim());
            } catch (NumberFormatException e) {
                deadlineMs = -1L;
            }
            if (deadlineMs < 1L || deadlineMs > MAX_DEADLINE_MS) {
                response.setStatus(400);
                response.setContentType("application/json");
                response.getOutputStream().write(
                        ("{\"status\":400,\"error\":\"invalid_request\",\"message\":\"X-Deadline-Ms must be 1..30000\"}")
                                .getBytes(StandardCharsets.UTF_8));
                return;
            }
        }
        response.setHeader("X-Request-Id", requestId);
        RequestContext.set(RequestContext.of(requestId, deadlineMs));
        try {
            chain.doFilter(request, response);
        } finally {
            RequestContext.clear();
        }
    }
}
