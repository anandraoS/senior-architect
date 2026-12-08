package com.senior.parcelpath.mvc.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.senior.parcelpath.core.api.ErrorBody;
import com.senior.parcelpath.core.api.Limits;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

/**
 * Rejects oversize or length-less POST bodies before anything reads them (C-15). Only {@code POST} under {@code /api/v1/} is
 * checked: no {@code Content-Length} header (chunked or unknown length) gives 411 {@code length_required}; a declared length
 * above {@value Limits#MAX_BODY_BYTES} bytes gives 413 {@code payload_too_large}. The decision uses the header alone, so a client
 * cannot make the server buffer or parse a large body first. The error is written directly in the contract error JSON.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 30)
public class BodyLimitFilter extends OncePerRequestFilter {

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
        return !("POST".equals(request.getMethod()) && request.getRequestURI().startsWith("/api/v1/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Content-Length");
        if (header == null) {
            reject(response, 411, "length_required", "a Content-Length header is required");
            return;
        }
        long length;
        try {
            length = Long.parseLong(header.strip());
        } catch (NumberFormatException e) {
            reject(response, 400, "invalid_request", "the Content-Length header is not a number");
            return;
        }
        if (length < 0) {
            reject(response, 400, "invalid_request", "the Content-Length header is not a number");
            return;
        }
        if (length > Limits.MAX_BODY_BYTES) {
            reject(response, 413, "payload_too_large", "the request body must not exceed " + Limits.MAX_BODY_BYTES + " bytes");
            return;
        }
        chain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response, int status, String code, String message) throws IOException {
        byte[] body = mapper.writeValueAsString(new ErrorBody(status, code, message)).getBytes(StandardCharsets.UTF_8);
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
        response.getOutputStream().flush();
    }
}
