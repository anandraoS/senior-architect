package com.senior.fulfilment.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.senior.fulfilment.config.FulfilmentProperties;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * API layer: servlet filter in front of every {@code /lab/**} request. It applies {@link LabGuard} (flag, Host header, lab
 * header) and answers a refusal itself, so the guard runs before any controller, parameter binding or exception handler and
 * also covers paths that no controller maps. The request path is taken from the servlet path (decoded and normalised by the
 * container), never from the raw URI, so an encoded spelling such as {@code /%6Cab/reset} cannot slip past the prefix test
 * while still being routed to the lab controller.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class LabGuardFilter extends OncePerRequestFilter {

    private final FulfilmentProperties props;

    /**
     * Creates the filter.
     *
     * @param props the bound properties (the lab flag)
     */
    public LabGuardFilter(FulfilmentProperties props) {
        this.props = props;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !LabGuard.isLabPath(pathOf(request));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<ApiError> refusal = LabGuard.check(props.labEnabled(), request.getMethod(), request.getHeader("Host"),
                request.getHeader(LabGuard.LAB_HEADER), request.getLocalPort());
        if (refusal.isPresent()) {
            write(response, refusal.get());
            return;
        }
        chain.doFilter(request, response);
    }

    private static String pathOf(HttpServletRequest request) {
        String servletPath = request.getServletPath();
        String pathInfo = request.getPathInfo();
        return pathInfo == null ? servletPath : servletPath + pathInfo;
    }

    private static void write(HttpServletResponse response, ApiError error) throws IOException {
        byte[] body = error.toJson().getBytes(StandardCharsets.UTF_8);
        response.setStatus(error.status());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
        response.getOutputStream().flush();
    }
}
