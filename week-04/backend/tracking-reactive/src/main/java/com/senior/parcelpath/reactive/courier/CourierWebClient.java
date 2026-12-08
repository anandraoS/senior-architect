package com.senior.parcelpath.reactive.courier;

import java.time.Duration;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import com.senior.parcelpath.core.api.EtaView;
import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.deadline.DeadlineBudget;
import com.senior.parcelpath.reactive.config.ReactiveProperties;
import com.senior.parcelpath.reactive.stats.ReactiveStats;

import io.netty.channel.ChannelOption;
import io.netty.channel.ConnectTimeoutException;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The courier-planning dependency of the ETA endpoint, called through Spring's nonblocking {@link WebClient} on Reactor Netty.
 *
 * <p>Deadline and cancellation (brief 3.4, 3.5):
 * <ul>
 *   <li>the connect timeout is a Netty channel option; the total timeout of one call is
 *       {@code budget.courierTimeoutMs(reserve)} = {@code max(1, remaining - reserve)}, applied with {@code Mono.timeout};
 *       a {@link TimeoutException} becomes 504 {@code deadline_exceeded}. The timeout is omitted when the lab flag
 *       {@code parcelpath.lab.unbounded-courier} is on (the flawed baseline);</li>
 *   <li>the courier request carries {@code X-Request-Id} and {@code X-Deadline-Ms} (the remaining budget);</li>
 *   <li>refused or reset connections, a non-2xx status and an answer that is not JSON of the expected shape become
 *       502 {@code courier_unavailable};</li>
 *   <li>when the REST client disconnects, Reactor Netty cancels the subscription and the cancel signal travels up through
 *       this chain to the WebClient exchange, which closes the connection to the courier (check C-12). It is counted by
 *       {@code doOnCancel}, placed downstream of {@code timeout}: the cancel that the timeout operator itself sends upstream
 *       never passes it, so a 504 is not counted as a cancellation.</li>
 * </ul>
 * Nothing here blocks: a slow courier holds a subscription, not a thread.
 */
@Component
public class CourierWebClient implements DisposableBean {

    private static final Logger LOG = Logger.getLogger(CourierWebClient.class.getName());

    /**
     * Connection pool limit towards the courier. Reactor Netty's default pool is only {@code max(cores, 8) * 2} connections
     * with {@code 2 * that} waiting acquirers: 60 concurrent ETA calls (scenario S04-10) would queue on a small machine, lose
     * their timeout budget while waiting and the surplus would be refused. The pool must not be the bottleneck of a
     * comparison that is about threads; it is still bounded.
     */
    private static final int POOL_MAX_CONNECTIONS = 512;

    private final ConnectionProvider pool;
    private final WebClient client;
    private final ReactiveStats stats;
    private final JsonMapper mapper;
    private final long reserveMs;
    private final boolean unbounded;

    public CourierWebClient(ReactiveProperties props, ReactiveStats stats, JsonMapper mapper) {
        this.pool = ConnectionProvider.builder("courier")
                .maxConnections(POOL_MAX_CONNECTIONS)
                .pendingAcquireMaxCount(POOL_MAX_CONNECTIONS * 2)
                .pendingAcquireTimeout(Duration.ofSeconds(10))
                // Shorter than the idle timeout of the JDK HttpServer behind the courier simulator (about 30 s), so a pooled
                // connection is retired by us before the server closes it under a request.
                .maxIdleTime(Duration.ofSeconds(10))
                .build();
        HttpClient httpClient = HttpClient.create(pool)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, props.courier().connectTimeoutMs());
        this.client = WebClient.builder()
                .baseUrl(props.courier().baseUrl())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();
        this.stats = stats;
        this.mapper = mapper;
        this.reserveMs = props.deadline().reserveMs();
        this.unbounded = props.lab().unboundedCourier();
    }

    /**
     * Asks the courier for the ETA of a parcel. The returned Mono is cold: nothing is sent before it is subscribed, and the
     * remaining budget is read at that moment.
     *
     * @param courierId courier of the parcel (from {@code TrackingService.courierFor})
     * @param parcelId  validated parcel id
     * @param requestId request id to forward as {@code X-Request-Id}
     * @param budget    the deadline budget that started when the REST handler started
     * @return the ETA, or an error signal carrying a {@link ParcelPathException} (504 or 502)
     */
    public Mono<EtaView> eta(String courierId, String parcelId, String requestId, DeadlineBudget budget) {
        return Mono.defer(() -> {
            stats.courierCall();
            Mono<String> answer = client.get()
                    .uri(uriBuilder -> uriBuilder.path("/courier/{courierId}/eta").queryParam("parcel", "{parcel}")
                            .build(courierId, parcelId))
                    .header("X-Request-Id", requestId)
                    .header("X-Deadline-Ms", Long.toString(Math.max(1, budget.remainingMs())))
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .bodyToMono(String.class)
                    .defaultIfEmpty("");
            if (!unbounded) {
                answer = answer.timeout(Duration.ofMillis(budget.courierTimeoutMs(reserveMs)));
            }
            return answer
                    .map(body -> parse(body, courierId, parcelId))
                    .doOnNext(view -> stats.courierOk())
                    .onErrorMap(this::classify)
                    .doOnCancel(stats::courierCancelled);
        });
    }

    /** Own parse of the courier body so that every shape problem is one exception type (-> 502). */
    private EtaView parse(String body, String courierId, String parcelId) {
        JsonNode root;
        try {
            root = mapper.readTree(body);
        } catch (JacksonException e) {
            throw new CourierShapeException("courier answer is not valid JSON");
        }
        if (root == null || !root.isObject()) {
            throw new CourierShapeException("courier answer is not a JSON object");
        }
        JsonNode courier = root.get("courierId");
        JsonNode parcel = root.get("parcelId");
        JsonNode eta = root.get("etaMinutes");
        // Same strict shape check as the MVC client: the ids must be the ones asked for, etaMinutes a non-negative int.
        if (courier == null || !courier.isString() || !courierId.equals(courier.stringValue())
                || parcel == null || !parcel.isString() || !parcelId.equals(parcel.stringValue())
                || eta == null || !eta.isInt() || eta.intValue() < 0) {
            throw new CourierShapeException("courier answer lacks courierId, parcelId or etaMinutes of the expected value");
        }
        return new EtaView(parcelId, courierId, eta.intValue(), "courier");
    }

    /** Releases the connection pool at shutdown. */
    @Override
    public void destroy() {
        pool.dispose();
    }

    /** Maps any failure of the call to the contract exception and counts it; the cause is logged, never sent. */
    private ParcelPathException classify(Throwable failure) {
        if (failure instanceof ParcelPathException already) {
            return already;
        }
        if (isTimeout(failure)) {
            stats.courierTimeout();
            return new ParcelPathException(504, "deadline_exceeded", "the courier did not answer within the deadline");
        }
        stats.courierUnavailable();
        LOG.log(Level.WARNING, "courier call failed: " + failure.getClass().getSimpleName());
        return new ParcelPathException(502, "courier_unavailable", "the courier service is unavailable");
    }

    private static boolean isTimeout(Throwable failure) {
        int depth = 0;
        for (Throwable t = failure; t != null && depth < 16; t = t.getCause(), depth++) {
            // A connect timeout is a timeout too (the JDK client of tracking-mvc reports it as HttpTimeoutException).
            if (t instanceof TimeoutException || t instanceof ConnectTimeoutException) {
                return true;
            }
        }
        return false;
    }

    /** The courier answered 2xx but not with the expected JSON shape. */
    private static final class CourierShapeException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        CourierShapeException(String message) {
            super(message);
        }
    }
}
