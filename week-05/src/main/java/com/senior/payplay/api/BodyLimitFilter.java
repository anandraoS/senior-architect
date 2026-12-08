package com.senior.payplay.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

/**
 * Rejects oversize or length-less POST bodies before anything reads them (C-15). Only {@code POST} under {@code /api/v1/}
 * and {@code /webhooks/} is checked: no {@code Content-Length} header (chunked or unknown length) gives 411
 * {@code length_required}; a declared length above {@value Limits#MAX_BODY_BYTES} bytes gives 413 {@code payload_too_large}.
 * The decision uses the header alone, so a client cannot make the server buffer or parse a large body first, and it happens
 * before any token or JSON check.
 *
 * <p>One exception: {@code POST /api/v1/admin/reconcile} ignores its body, and plain command line clients send no
 * {@code Content-Length} for a body-less POST, so a missing header is tolerated there (a chunked request is still 411 and an
 * oversize declared length is still 413).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 30)
public class BodyLimitFilter extends OncePerRequestFilter {

    private static final String RECONCILE_PATH = "/api/v1/admin/reconcile";

    private final JsonMapper mapper;

    /**
     * Creates the filter.
     *
     * @param mapper shared mapper used to write the error body
     */
    public BodyLimitFilter(JsonMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return !("POST".equals(request.getMethod()) && (uri.startsWith("/api/v1/") || uri.startsWith("/webhooks/")));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Content-Length");
        if (header == null) {
            boolean bodyLessReconcile = RECONCILE_PATH.equals(request.getRequestURI())
                    && request.getHeader("Transfer-Encoding") == null;
            if (bodyLessReconcile) {
                chain.doFilter(request, response);
            } else {
                reject(response, 411, ApiErrors.LENGTH_REQUIRED, ApiErrors.MSG_LENGTH_REQUIRED);
            }
            return;
        }
        long length;
        try {
            length = Long.parseLong(header.strip());
        } catch (NumberFormatException e) {
            reject(response, 400, ApiErrors.INVALID_REQUEST, "the Content-Length header is not a number");
            return;
        }
        if (length < 0) {
            reject(response, 400, ApiErrors.INVALID_REQUEST, "the Content-Length header is not a number");
            return;
        }
        if (length > Limits.MAX_BODY_BYTES) {
            reject(response, 413, ApiErrors.PAYLOAD_TOO_LARGE, ApiErrors.MSG_PAYLOAD_TOO_LARGE);
            return;
        }
        chain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response, int status, String code, String message) throws IOException {
        byte[] body = new ErrorBody(status, code, message).toJson(mapper).getBytes(StandardCharsets.UTF_8);
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
        response.getOutputStream().flush();
    }
}
