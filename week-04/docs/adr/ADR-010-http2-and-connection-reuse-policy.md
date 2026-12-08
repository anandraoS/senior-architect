# ADR-010: HTTP/1.1 keep-alive with bounded limits, HTTP/2 (h2c and ALPN) enabled next to it, and connection reuse as the client policy

## Status

- Decision status: ACCEPTED for Week 04.
- Evidence status: GENERATED / NOT EXECUTED. The Boot 4 property names for Tomcat keep-alive (C-14), Tomcat h2c through `server.http2.enabled=true` and the JDK client upgrade (C-04), ALPN `h2` on the extra connector (C-05) and every timing are UNVERIFIED; no benchmark result exists. Limits: 17 section 8 items 8, 9 and 14 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-003](ADR-003-rest-json-primary-contract.md), [ADR-004](ADR-004-grpc-protobuf-second-protocol.md), [ADR-009](ADR-009-jdk-httpclient-and-webclient-for-courier-calls.md), [ADR-011](ADR-011-local-tls-with-self-signed-keystore.md).

## Context

### Business context

A partner that opens a fresh connection for every tracking call pays a TCP handshake (one round trip), a TLS handshake when encrypted (another round trip on TLS 1.3 plus CPU for the key exchange and certificate check), a socket and an accept-queue slot on the server, and an ephemeral port that lingers in TIME_WAIT. Reusing connections (HTTP/1.1 keep-alive, HTTP/2 multiplexing, one gRPC channel) amortises that cost. The server must allow reuse but must not let an idle client hold a socket forever.

### Functional requirements

- Port 20401 speaks HTTP/1.1 and cleartext HTTP/2 (h2c) on the same port (`server.http2.enabled=true`); port 20403 (TLS, only with `--tls`) offers ALPN `h2` and `http/1.1` (ADR-011); gRPC on 20402 is HTTP/2 by definition.
- Keep-alive limits: `server.tomcat.keep-alive-timeout=5s`, `max-keep-alive-requests=100`, `connection-timeout=10s`, `max-connections=2000`, `accept-count=100`, `threads.max=200` ([application.properties](../../backend/tracking-mvc/src/main/resources/application.properties)).
- Lab tools measure the strategies: `connbench --mode h1-new|h1-keepalive|h2c|tls-h1-new|tls-h1|tls-h2` and `grpcbench --mode reuse|new-channel`.
- The courier call stays HTTP/1.1 (the simulator is a JDK `HttpServer`).

### Non-functional requirements

- The lab must be able to show reuse deterministically: `connections.distinctRemotePorts` in `/lab/stats` counts distinct client TCP ports seen on tracking requests since the last reset (a proxy, item 8).
- The benchmarks are simple timed loops, not JMH (item 9): numbers are indicative after execution only.

### Constraints

- h2c depends on the client sending an upgrade or using prior knowledge; Tomcat HTTP/2 limits (maximum concurrent streams, header size) are left at their defaults (item 14).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. HTTP/1.1 keep-alive with explicit limits, HTTP/2 enabled on the same ports, clients told to pool (chosen) | Yes | Lets every strategy be measured against one server; bounds idle sockets. |
| B. HTTP/1.1 only | Yes | Simplest; removes the multiplexing lesson and the gRPC comparison on equal terms. |
| C. HTTP/2 only | Yes | Cleanest for service-to-service; breaks `curl` defaults and simple clients, and h2c prior-knowledge support varies. |
| D. Disable keep-alive (close every connection) | No | A load amplifier; only useful as the deliberate baseline `h1-new`. |
| E. A reverse proxy terminating HTTP/2 and speaking HTTP/1.1 behind it | Yes | The common production layout; adds a component and a second set of timeouts, a later week. |
| F. HTTP/3 (QUIC) | Yes | Different transport; no practical JDK server or client support for this lab. |

Selection criteria, in order: (1) all strategies available on one server, (2) bounded idle resources, (3) the effect is observable by a deterministic counter, (4) honest about what loopback cannot show.

## Decision

Option A.

- Server settings as listed above. A keep-alive connection idles for at most 5 s and serves at most 100 requests, so S04-07 shows reuse yet an idle client cannot pin a socket; the 100-request limit means the S04-07 keep-alive run (10 warm-up plus 100 measured requests) is PREDICTED to use two connections, h2c one or two, `h1-new` about one per request (the proxy can read lower when the operating system reuses a source port after close, item 8).
- `connbench` `h1-new` uses a raw socket with `Connection: close` and `tls-h1-new` a fresh TLS socket per request (ALPN `http/1.1`); `h1-keepalive`, `h2c`, `tls-h1` and `tls-h2` share one `HttpClient` (HTTP/1.1, or HTTP/2 for `h2c` and `tls-h2`); the TLS modes trust only the PEM passed with `--cacert` and verify the host name; the output includes `http_version_seen` so a silent fallback to HTTP/1.1 is visible. Ten warm-up requests are not measured.
- `grpcbench` `reuse` keeps one channel; `new-channel` builds, calls and shuts down a channel per call (shutdown wait of at most 2 s is part of the measured cost).
- The MVC courier client stays HTTP/1.1 (ADR-009); the lab server counts client ports in `RequestStatsFilter`.
- Worked example (ILLUSTRATIVE): on a 40 ms round-trip path a new TCP plus TLS 1.3 connection needs about 2 x 40 = 80 ms before the first request byte is sent; reused for 100 requests, that is 0.8 ms per request. On loopback the round trip is near zero, so the lab shows only CPU cost, port churn and server work, not network latency: S04-07 and S04-08 report timings but assert none.

## Rejected alternatives and reasons

- B and C: remove strategies the week compares.
- D: a deliberate baseline only.
- E: production layout, outside the local lab (see [../14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md)).
- F: no usable support.

## Consequences

### Positive

- S04-07 asserts deterministically that all requests are 200 in every mode and that `h1-new` shows at least ten times the distinct ports of keep-alive; timings are REPORT ONLY.
- PREDICTED direction, not a result: per request, `h1-new` is slower than keep-alive and HTTP/2 because it pays a handshake and a socket each time, but the difference on loopback is small and noisy. The prediction would be wrong if the server's accept path or the client is the bottleneck, or if the operating system reuses ports so aggressively that the proxy collapses.
- HTTP/2 multiplexes streams over one connection, so many concurrent requests need one socket: the `tls-h2` and `h2c` modes make that visible when the load tool runs requests concurrently; the lab's sequential `connbench` shows only the setup cost, not multiplexing gains.

### Negative

- Port counting is a proxy (item 8): reused ports after close, IPv6 and NAT make it inexact.
- Left-at-default HTTP/2 limits (max concurrent streams, header size) are a risk under a flood (item 14); HTTP/2 still shares one TCP connection, so a lost packet delays every stream on it.
- Short keep-alive (5 s) trades reconnect cost for fewer idle sockets; a partner calling every 6 s reconnects every time.
- A low `max-keep-alive-requests` makes long-lived clients reconnect every 100 requests (a deliberate lab value, not a recommendation).

## Risks and failure modes

- Boot 4 or Tomcat 11 renamed a keep-alive property (C-14): the setting is silently ignored and the keep-alive scenario reads the framework default.
- h2c upgrade fails and the client falls back to HTTP/1.1 per request: `http_version_seen` shows `HTTP/1.1` and `distinctRemotePorts` near the request count (S04-07 hypothesis; C-04).
- `h1-new` at a high rate exhausts ephemeral ports (TIME_WAIT) and produces connect errors; the tool reports them as `errors`.
- A load balancer in production has its own idle timeout: idle timeouts of client, balancer and server must be ordered so that the same side always closes first, otherwise a request is written onto a connection that was just closed and fails with a reset (the lab has no balancer, so this is not exercised).

## Operational burden

Low: `GET /lab/stats` (`connections.distinctRemotePorts`) and `bash scripts/run-scenario.sh S04-07`; production would watch new connections per second as a first-class metric.

## Reversibility

HIGH: five properties and the client mode flag.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `ConnectionReuseTest` (`aKeepAliveClientReusesItsConnection`, `connectionCloseCostsOneConnectionPerRequest`), `Http2CleartextTest` (`anHttp2ClientIsAnsweredOverCleartext`, `bothProtocolVersionsReturnTheSameBody`), `TlsTest.httpsNegotiatesHttp2ThroughAlpn`, `TlsTest.anHttp11ClientAlsoWorksOverTls`, `RequestStatsTest`.
- Scenarios: S04-07 (reuse), S04-08 (TLS: reports h1-new, tls-h1-new and tls-h2, asserts correctness), S04-09 (REST versus gRPC overhead, timings REPORT ONLY).
- Pending checks: C-04, C-05, C-14, C-20.

## Migration trigger

Reconsider if: a measurement contradicts the predicted ordering (record it in [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md) and explain which assumption failed); a gateway or load balancer sits in front (align idle timeouts); a client population cannot do h2c (rely on TLS and ALPN); concurrent stream limits matter (tune them and add a flood scenario).

## Links

- [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) (connection budget), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-08), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md)
- [../04-CONCEPTS.md](../04-CONCEPTS.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md)
- Known limitations: [17 section 8 item 8](../17-VERIFICATION.md), [item 9](../17-VERIFICATION.md), [item 14](../17-VERIFICATION.md)
