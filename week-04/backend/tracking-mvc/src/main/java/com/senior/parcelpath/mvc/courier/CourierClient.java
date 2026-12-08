package com.senior.parcelpath.mvc.courier;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Component;

import com.senior.parcelpath.core.api.EtaView;
import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.deadline.DeadlineBudget;
import com.senior.parcelpath.mvc.config.ParcelPathProperties;
import com.senior.parcelpath.mvc.stats.ServiceStats;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Calls the (slow) courier simulator with the JDK {@link HttpClient}: one shared instance, HTTP/1.1, a connect timeout from the
 * properties and a per-request timeout derived from the deadline budget.
 *
 * <p>Cancellation (C-09): {@link #etaAsync} returns a future of its own. Cancelling that future cancels the underlying
 * {@code sendAsync} future, which closes the exchange, so the courier simulator sees an aborted request. (A derived future
 * made with {@code thenApply} would NOT propagate a cancel upstream, which is why the result future is wired by hand.)
 *
 * <p>Counters: {@code courier.calls} when a call starts; {@code ok}, {@code timeouts} and {@code unavailable} by whichever side
 * completes the result first (so nothing is counted twice); {@code cancelled} by whoever cancels on purpose.
 */
@Component
public class CourierClient implements DisposableBean {

    /** Extra wait of the caller beyond the HTTP request timeout, so the client's own timeout normally fires first. */
    static final long SAFETY_MS = 25;

    private final HttpClient client;
    private final String baseUrl;
    private final boolean unbounded;
    private final long reserveMs;
    private final JsonMapper mapper;
    private final ServiceStats stats;

    /**
     * Creates the client.
     *
     * @param props  courier base URL, connect timeout, reserve and the unbounded lab flag
     * @param mapper shared mapper for parsing the courier answer
     * @param stats  counters
     */
    public CourierClient(ParcelPathProperties props, JsonMapper mapper, ServiceStats stats) {
        String url = props.courier().baseUrl().strip();
        this.baseUrl = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        this.unbounded = props.lab().unboundedCourier();
        this.reserveMs = props.deadline().reserveMs();
        this.mapper = mapper;
        this.stats = stats;
        this.client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(props.courier().connectTimeoutMs()))
                .build();
    }

    /** True when the flawed lab baseline is on: no timeout, no deadline on the courier call. */
    public boolean unbounded() {
        return unbounded;
    }

    /** Reserve (ms) kept back from the budget for answering after the courier call. */
    public long reserveMs() {
        return reserveMs;
    }

    /** Same as {@link #etaAsync(String, String, DeadlineBudget, String)} with a freshly generated request id. */
    public CompletableFuture<EtaView> etaAsync(String courierId, String parcelId, DeadlineBudget budget) {
        return etaAsync(courierId, parcelId, budget, UUID.randomUUID().toString());
    }

    /**
     * Starts {@code GET {base}/courier/{courierId}/eta?parcel={parcelId}} and returns immediately.
     *
     * @param courierId courier id from the tracking service (validated there)
     * @param parcelId  validated parcel id
     * @param budget    deadline budget; the courier sees {@code X-Deadline-Ms: <remaining>} and the request times out after
     *                  {@code max(1, remaining - reserve)} ms (no timeout at all in the unbounded lab mode)
     * @param requestId request id forwarded as {@code X-Request-Id}
     * @return a future that completes with the ETA, or exceptionally with a {@link ParcelPathException} (504
     *         {@code deadline_exceeded} for a timeout, 502 {@code courier_unavailable} for everything else); cancelling it
     *         cancels the courier call
     */
    public CompletableFuture<EtaView> etaAsync(String courierId, String parcelId, DeadlineBudget budget, String requestId) {
        CompletableFuture<EtaView> result = new CompletableFuture<>();
        stats.courierCall();

        HttpRequest request;
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + "/courier/" + encode(courierId)
                            + "/eta?parcel=" + encode(parcelId)))
                    .GET()
                    .header("Accept", "application/json")
                    .header("X-Request-Id", requestId)
                    .header("X-Deadline-Ms", Long.toString(Math.max(1, budget.remainingMs())));
            if (!unbounded) {
                builder.timeout(Duration.ofMillis(budget.courierTimeoutMs(reserveMs)));
            }
            request = builder.build();
        } catch (RuntimeException e) {
            failUnavailable(result);
            return result;
        }

        CompletableFuture<HttpResponse<String>> exchange;
        try {
            exchange = client.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (RuntimeException e) {
            failUnavailable(result);
            return result;
        }

        // Cancel propagation: cancelling the result cancels the exchange (closes the connection to the courier).
        result.whenComplete((value, error) -> {
            if (result.isCancelled()) {
                exchange.cancel(true);
            }
        });

        exchange.whenComplete((response, error) -> {
            if (error != null) {
                Throwable cause = unwrap(error);
                if (cause instanceof CancellationException) {
                    result.cancel(false); // no counter: whoever cancelled has counted it
                } else if (cause instanceof HttpTimeoutException) {
                    if (result.completeExceptionally(timeoutException())) {
                        stats.courierTimeout();
                    }
                } else {
                    failUnavailable(result);
                }
                return;
            }
            if (response.statusCode() != 200) {
                failUnavailable(result);
                return;
            }
            try {
                EtaView view = parse(response.body(), courierId, parcelId);
                if (result.complete(view)) {
                    stats.courierOk();
                }
            } catch (RuntimeException e) { // JacksonException is unchecked; a bad shape is reported the same way
                failUnavailable(result);
            }
        });
        return result;
    }

    /**
     * Waits for an ETA future on the calling (blocking) thread and maps every outcome to a {@link ParcelPathException}.
     * The wait is bounded by {@code courierTimeoutMs + 25 ms} (the client's own request timeout normally fires first), or
     * unbounded in the flawed lab baseline.
     *
     * @param future           the future from {@link #etaAsync}
     * @param courierTimeoutMs the courier timeout of the budget ({@code budget.courierTimeoutMs(reserve)})
     * @return the ETA
     * @throws ParcelPathException  504 {@code deadline_exceeded} or 502 {@code courier_unavailable}
     * @throws CancellationException when the future was cancelled by somebody else (the gRPC call context)
     */
    public EtaView awaitEta(CompletableFuture<EtaView> future, long courierTimeoutMs) {
        try {
            return unbounded ? future.get() : future.get(courierTimeoutMs + SAFETY_MS, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            stats.courierTimeout();
            throw timeoutException();
        } catch (ExecutionException e) {
            throw toApiException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // restore the flag; the caller is shutting down or was interrupted
            future.cancel(true);
            throw timeoutException();
        }
    }

    /**
     * Maps a failure from the courier future (possibly wrapped in {@link ExecutionException} or {@link CompletionException})
     * to the API exception: a {@link ParcelPathException} is kept, {@link HttpTimeoutException} is 504, everything else
     * (refused or reset connection, bad status, bad JSON) is 502.
     *
     * @param error the failure
     * @return the exception to throw
     */
    public static ParcelPathException toApiException(Throwable error) {
        Throwable cause = unwrap(error);
        if (cause instanceof ParcelPathException p) {
            return p;
        }
        if (cause instanceof HttpTimeoutException) {
            return timeoutException();
        }
        return unavailableException();
    }

    @Override
    public void destroy() {
        client.shutdownNow();
    }

    private void failUnavailable(CompletableFuture<EtaView> result) {
        if (result.completeExceptionally(unavailableException())) {
            stats.courierUnavailable();
        }
    }

    /** Strict shape check: courierId and parcelId strings that match the request, etaMinutes a non-negative int. */
    private EtaView parse(String body, String courierId, String parcelId) {
        JsonNode root = mapper.readTree(body);
        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException("not an object");
        }
        JsonNode eta = root.get("etaMinutes");
        JsonNode courier = root.get("courierId");
        JsonNode parcel = root.get("parcelId");
        if (eta == null || !eta.isIntegralNumber() || !eta.canConvertToInt() || eta.intValue() < 0
                || courier == null || !courier.isString() || !courierId.equals(courier.stringValue())
                || parcel == null || !parcel.isString() || !parcelId.equals(parcel.stringValue())) {
            throw new IllegalArgumentException("unexpected shape");
        }
        return new EtaView(parcelId, courierId, eta.intValue(), "courier");
    }

    private static Throwable unwrap(Throwable t) {
        Throwable cur = t;
        int depth = 0;
        while ((cur instanceof CompletionException || cur instanceof ExecutionException) && cur.getCause() != null
                && depth++ < 16) {
            cur = cur.getCause();
        }
        return cur;
    }

    private static ParcelPathException timeoutException() {
        return new ParcelPathException(504, "deadline_exceeded", "the courier did not answer within the deadline");
    }

    private static ParcelPathException unavailableException() {
        return new ParcelPathException(502, "courier_unavailable", "the courier service is unavailable");
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
