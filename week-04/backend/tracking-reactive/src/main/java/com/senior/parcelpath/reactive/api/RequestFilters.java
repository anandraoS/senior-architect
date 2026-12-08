package com.senior.parcelpath.reactive.api;

import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import com.senior.parcelpath.core.api.ErrorBody;
import com.senior.parcelpath.core.api.Limits;
import com.senior.parcelpath.reactive.stats.ReactiveStats;

import reactor.core.publisher.Mono;
import reactor.core.publisher.SignalType;

/**
 * The cross-cutting {@link WebFilter} of the WebFlux runtime, one pass in a fixed order (it replaces the three servlet
 * filters of tracking-mvc):
 *
 * <ol>
 *   <li><b>request id</b>: an incoming {@code X-Request-Id} of 1-64 characters {@code [A-Za-z0-9_-]} is echoed, anything
 *       else is replaced by a UUID; the id is also stored as exchange attribute {@link #REQUEST_ID_ATTRIBUTE};</li>
 *   <li><b>stats</b>: in-flight gauge and maximum, status histogram, distinct client ports, distinct
 *       request handler thread names; only {@code /api/v1/**} is counted ({@code /lab/**}, {@code /actuator/**} and
 *       every other path are not, as in tracking-mvc);</li>
 *   <li><b>body limit</b> for {@code POST} under {@code /api/v1/}: no {@code Content-Length} gives 411
 *       {@code length_required} (a chunked body is refused before any byte is read), a declared length above
 *       {@link Limits#MAX_BODY_BYTES} gives 413 {@code payload_too_large}. The error JSON is written straight to the
 *       response, so the check costs no controller call.</li>
 * </ol>
 * The status is recorded just before the response is committed, so statuses written by the error handlers are counted too;
 * a request cancelled before that (the client disconnected) is counted as 499.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestFilters implements WebFilter {

    /** Exchange attribute that carries the request id. */
    public static final String REQUEST_ID_ATTRIBUTE = RequestFilters.class.getName() + ".requestId";

    private static final Pattern REQUEST_ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    private final ReactiveStats stats;
    private final JsonResponses responses;

    public RequestFilters(ReactiveStats stats, JsonResponses responses) {
        this.stats = stats;
        this.responses = responses;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        ServerHttpResponse response = exchange.getResponse();

        String presented = request.getHeaders().getFirst("X-Request-Id");
        String requestId = presented != null && REQUEST_ID.matcher(presented).matches() ? presented : UUID.randomUUID().toString();
        exchange.getAttributes().put(REQUEST_ID_ATTRIBUTE, requestId);
        response.getHeaders().set("X-Request-Id", requestId);

        String path = request.getPath().value();
        if (!isCounted(path)) {
            return guarded(exchange, chain, path);
        }

        stats.requestStarted();
        // The filter runs on the event loop thread that accepted the request: that is the "handler thread" of this runtime.
        stats.handlerThread(Thread.currentThread().getName());
        InetSocketAddress remote = request.getRemoteAddress();
        if (remote != null) {
            stats.remotePort(remote.getPort());
        }
        AtomicBoolean statusRecorded = new AtomicBoolean();
        response.beforeCommit(() -> {
            if (statusRecorded.compareAndSet(false, true)) {
                HttpStatusCode status = response.getStatusCode();
                stats.statusRecorded(status == null ? 200 : status.value());
            }
            return Mono.empty();
        });
        return guarded(exchange, chain, path).doFinally(signal -> {
            stats.requestFinished();
            // Cancelled before any response was committed: the client disconnected (check C-12).
            if (signal == SignalType.CANCEL && statusRecorded.compareAndSet(false, true)) {
                stats.statusRecorded(499);
            }
        });
    }

    /** Same rule as the MVC runtime: only the tracking API under {@code /api/v1/} is counted ({@code /lab}, actuator, probes not). */
    private static boolean isCounted(String path) {
        return path.startsWith("/api/v1/");
    }

    private Mono<Void> guarded(ServerWebExchange exchange, WebFilterChain chain, String path) {
        ServerHttpRequest request = exchange.getRequest();
        if (HttpMethod.POST.equals(request.getMethod()) && path.startsWith("/api/v1/")) {
            String declared = request.getHeaders().getFirst(HttpHeaders.CONTENT_LENGTH);
            if (declared == null) {
                return reject(exchange, 411, "length_required", "a Content-Length header is required");
            }
            long length;
            try {
                length = Long.parseLong(declared.trim());
            } catch (NumberFormatException e) {
                return reject(exchange, 400, "invalid_request", "the Content-Length header is not a number");
            }
            if (length < 0) {
                return reject(exchange, 400, "invalid_request", "the Content-Length header is negative");
            }
            if (length > Limits.MAX_BODY_BYTES) {
                return reject(exchange, 413, "payload_too_large",
                        "request body is larger than " + Limits.MAX_BODY_BYTES + " bytes");
            }
        }
        return chain.filter(exchange);
    }

    private Mono<Void> reject(ServerWebExchange exchange, int status, String code, String message) {
        ServerHttpResponse response = exchange.getResponse();
        byte[] bytes = responses.bytes(new ErrorBody(status, code, message));
        response.setStatusCode(HttpStatusCode.valueOf(status));
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.getHeaders().setContentLength(bytes.length);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
    }
}
