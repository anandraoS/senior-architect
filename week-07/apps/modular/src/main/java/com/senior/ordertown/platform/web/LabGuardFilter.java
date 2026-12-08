package com.senior.ordertown.platform.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.senior.ordertown.platform.config.OrderTownProperties;
import com.senior.ordertown.shared.web.LabGuard;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Composition root (web): the servlet filter in front of every {@code /lab/**} request. It only reads the request and
 * applies {@link LabGuard#check}: flag off gives 404 {@code not_found} for EVERY method (before the guard, so a probe cannot
 * tell whether a lab exists), then the Host check (403 {@code forbidden_host}), then the header check for POST (400
 * {@code lab_header_required}). Rejections are written here, in the contract body, before any controller or other lab logic
 * runs. The port compared with the Host header is the port of the connection ({@code getLocalPort}), never a value taken from
 * a header. No CORS configuration exists anywhere (ADR-013).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class LabGuardFilter extends OncePerRequestFilter {

    private final OrderTownProperties props;

    /**
     * Creates the filter.
     *
     * @param props the bound properties (the lab flag)
     */
    public LabGuardFilter(OrderTownProperties props) {
        this.props = props;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !LabGuard.isLabPath(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<LabGuard.Rejection> rejection = LabGuard.check(props.labEnabled(), request.getMethod(),
                request.getHeader("Host"), request.getLocalPort(), request.getHeader(LabGuard.HEADER));
        if (rejection.isEmpty()) {
            chain.doFilter(request, response);
            return;
        }
        LabGuard.Rejection refused = rejection.get();
        byte[] body = refused.body().getBytes(StandardCharsets.UTF_8);
        response.setStatus(refused.status());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
        response.getOutputStream().flush();
    }
}
