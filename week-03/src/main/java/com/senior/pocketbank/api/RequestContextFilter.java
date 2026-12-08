package com.senior.pocketbank.api;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Binds a request id to the serving thread. {@code X-Request-Id} is accepted only when it is 1-64 characters of
 * {@code [A-Za-z0-9_-]} (so a client cannot inject log-forging characters); otherwise a UUID is generated. The id is echoed in
 * the {@code X-Request-Id} response header.
 */
@Component("pocketBankRequestContextFilter")
public class RequestContextFilter extends OncePerRequestFilter {

    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String presented = request.getHeader("X-Request-Id");
        String requestId = presented != null && ID.matcher(presented).matches() ? presented : UUID.randomUUID().toString();
        response.setHeader("X-Request-Id", requestId);
        RequestContext.set(requestId);
        try {
            chain.doFilter(request, response);
        } finally {
            RequestContext.clear();
        }
    }
}
