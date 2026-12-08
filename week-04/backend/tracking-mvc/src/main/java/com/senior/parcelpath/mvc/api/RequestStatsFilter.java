package com.senior.parcelpath.mvc.api;

import java.io.IOException;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.senior.parcelpath.mvc.stats.ServiceStats;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Feeds {@link ServiceStats} with the tracking traffic: only {@code /api/v1/**} is counted ({@code /lab/**} and
 * {@code /actuator/**} are not, so observing the service does not disturb the numbers). It runs after the request-id filter and
 * before the body-limit filter, so 411 and 413 rejections are counted too. It records the in-flight gauge, the status after the
 * response, the client's remote port (a proxy for the number of connections, known defect 8) and the handler thread.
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
        return !request.getRequestURI().startsWith("/api/v1/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        stats.requestStarted(request.getRemotePort());
        int status = 500; // stays 500 when the chain throws
        try {
            chain.doFilter(request, response);
            status = response.getStatus();
        } finally {
            stats.requestFinished(status);
        }
    }
}
