package com.senior.payplay.api;

import java.io.IOException;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.senior.payplay.config.ServiceStats;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Feeds {@link ServiceStats} with the payment traffic: only {@code /api/v1/**} and {@code /webhooks/**} are counted
 * ({@code /lab/**} and {@code /actuator/**} are not, so observing the service does not disturb the numbers). It runs after
 * the request-id filter and before the body-limit filter, so 411 and 413 rejections are counted too.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class RequestStatsFilter extends OncePerRequestFilter {

    private final ServiceStats stats;

    /**
     * Creates the filter.
     *
     * @param stats the shared counters
     */
    public RequestStatsFilter(ServiceStats stats) {
        this.stats = stats;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return !(uri.startsWith("/api/v1/") || uri.startsWith("/webhooks/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        stats.requestStarted();
        int status = 500; // stays 500 when the chain throws
        try {
            chain.doFilter(request, response);
            status = response.getStatus();
        } finally {
            stats.requestFinished(status);
        }
    }
}
