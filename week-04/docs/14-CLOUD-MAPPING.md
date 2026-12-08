# 14 - Cloud mapping

Status: GENERATED / NOT EXECUTED. This document maps the concepts of Week 04 (ParcelPath: REST and gRPC, HTTP/2, TLS, deadlines, thread models, a slow dependency) onto managed cloud services. No cloud account was used and nothing here was deployed, priced or measured. Every statement about a cloud product is an ESTIMATE based on general knowledge at generation time and is UNVERIFIED unless it is tied to [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md), which covers only AWS and Azure; all Google Cloud content here has no support from that file and is UNVERIFIED. Product names, defaults, limits and feature sets change: confirm each against current provider documentation before relying on it. Labels used: ESTIMATE (a reasoned expectation), UNVERIFIED (not checked against documentation), ILLUSTRATIVE (an example with invented numbers), NOT REPRODUCED LOCALLY (a cloud property the laboratory cannot show). Known defects are cited as "17 section 8 item N".

Related: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [13-QUESTIONS.md](13-QUESTIONS.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [adr/ADR-008-deadline-header-and-timeout-budget.md](adr/ADR-008-deadline-header-and-timeout-budget.md), [adr/ADR-010-http2-and-connection-reuse-policy.md](adr/ADR-010-http2-and-connection-reuse-policy.md), [adr/ADR-011-local-tls-with-self-signed-keystore.md](adr/ADR-011-local-tls-with-self-signed-keystore.md), [adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md](adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).

## 1. What the laboratory is, and what it is not

ParcelPath runs on one Mac. Every actor listens on 127.0.0.1: the REST port 20401 (HTTP/1.1 and h2c), the gRPC port 20402 (plaintext), the TLS port 20403 (`--tls` only), the WebFlux port 20404 and the courier simulator on 20405 (a SIMULATED dependency written for this lab). The "network" is the loopback interface: no latency, no loss, no middleboxes, no DNS, no identity provider, no managed certificate, no autoscaler, no second instance. The cloud differs from the lab in exactly those places, which is where most production incidents of the Week 04 topics occur (idle timeouts that kill connections, a gateway that does not speak gRPC, a retry layer that multiplies load, a certificate that expires). The lab teaches the mechanism; the cloud adds the topology. Section 5 of [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) lists what a laptop can never validate.

## 2. Element-by-element mapping

AWS and Azure columns follow the entries of [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) where they exist and are otherwise ESTIMATE; the GCP column is UNVERIFIED throughout.

| ParcelPath element | AWS (ESTIMATE) | Azure (ESTIMATE) | GCP (UNVERIFIED) | What carries over | What does not (NOT REPRODUCED LOCALLY) |
|---|---|---|---|---|---|
| REST API with routing, throttling, keys | API Gateway (managed APIs) or an Application Load Balancer with listener rules | API Management, Application Gateway, Front Door | API Gateway, Cloud Endpoints or Apigee, Cloud Load Balancing | path routing, header transformation, timeouts, rate limiting | usage plans, developer portal, WAF, managed quotas |
| HTTP/2 to clients | ALB listeners negotiate HTTP/2 with ALPN over TLS | Application Gateway and Front Door advertise HTTP/2 | HTTPS load balancers advertise HTTP/2 | ALPN `h2`, stream multiplexing | exact stream limits and idle timeouts of the product |
| gRPC to services | ALB target group with protocol version gRPC (needs HTTP/2 to the target); API Gateway does not carry gRPC natively (ESTIMATE) | Application Gateway and Container Apps ingress with HTTP/2 or gRPC transport; verify the exact tier (UNVERIFIED) | HTTPS load balancer with HTTP/2 to backends; Cloud Run accepts gRPC | trailers, per-call routing, deadlines | health checks for gRPC services, trailer behaviour of each proxy |
| cleartext h2c between hops | plain HTTP/2 to a target inside the VPC | plain HTTP/2 inside a virtual network | HTTP/2 end to end on Cloud Run (h2c) | what `connbench --mode h2c` exercises | prior knowledge versus upgrade handling at each proxy |
| TLS certificate (self-signed keystore, PEM) | AWS Certificate Manager on the ALB or CloudFront; private certificates through a private CA | Key Vault certificates, managed certificates on Front Door or Application Gateway | Certificate Manager or Google-managed certificates | server authentication, TLS 1.2 and 1.3, ALPN | issuance, renewal, revocation, rotation (17 section 8 item 6) |
| mutual TLS between services | ALB mutual authentication (verify current), or a mesh | Application Gateway client certificates, a mesh | mesh policies or load balancer client authentication | identity of both ends | certificate distribution and rotation |
| deadlines, retries, circuit breaking | a service mesh (Envoy based) or the client library | a service mesh (Istio add-on, verify) or the client library | Cloud Service Mesh (Envoy based) | the deadline budget of ADR-008, cancellation | mesh retry policies that multiply load |
| the runtime process (platform or virtual threads) | ECS on Fargate, EKS, App Runner (HTTP/1.1 focus, verify gRPC support) | Container Apps, AKS | Cloud Run, GKE | one JVM per instance, a request deadline, graceful shutdown | scale-out, instance count, cold start |
| WebFlux variant | the same container | the same container | the same container | event loops and non-blocking waiting | autoscaling signal choice (CPU is low while waiting) |
| function-style deployment | Lambda behind an ALB or function URL | Azure Functions | Cloud Run functions or Cloud Run | stateless handler, idempotency | no h2c or gRPC server in the function model (ESTIMATE); cold start; concurrency limits |
| courier simulator (slow downstream) | a real partner API over the internet, or a service in another VPC | the same | the same | latency, failure, deadline | partial responses, resets, slow bodies, TLS, different failure modes (17 section 8 item 15) |
| courier token (shared secret) | Secrets Manager or Parameter Store; workload identity | Key Vault with managed identity | Secret Manager with workload identity | a secret injected at run time, never on a command line | rotation, audit, access policy (17 section 8 items 3 and 11) |
| lab endpoints `/lab/**` | not deployed; replaced by metrics and tracing (CloudWatch, X-Ray, OpenTelemetry) | Azure Monitor, Application Insights | Cloud Monitoring, Cloud Trace | counters, in-flight gauge | the lab surface must not exist in production |
| loopback binding | a private subnet, security groups, no public address | private network, network security groups | private VPC, firewall rules | "not reachable from outside" | the boundary is now network policy, not a bind address |
| DNS and host names | Route 53 | Azure DNS | Cloud DNS | name to address, Host header | TTLs, rebinding protection, split horizon |
| tools `connbench`, `grpcbench`, `slowload` | run from a separate load generator in the same region | the same | the same | closed-model load | real latency, real client population, an open-model generator |

The courier simulator and the token mechanism are laboratory inventions; a real carrier integration has its own authentication, contract, rate limits and SLA, which the lab does not model.

## 3. Reference architectures

### 3.1 The laboratory (local)

```mermaid
flowchart LR
  T["Lab tools and curl (127.0.0.1)"] --> R["ParcelPath MVC runtime 20401 / 20402 / 20403"]
  T --> W["ParcelPath WebFlux runtime 20404"]
  R --> C["Courier simulator (SIMULATED, 20405)"]
  W --> C
```

### 3.2 REST behind a managed gateway (ESTIMATE, UNVERIFIED)

```mermaid
flowchart LR
  U["Clients (internet)"] --> E["Edge: CDN and WAF (ESTIMATE)"]
  E --> G["API gateway or ALB: TLS termination, ALPN h2, timeouts (ESTIMATE)"]
  G -->|"HTTP/1.1 or h2c inside the private network"| S["ParcelPath containers (several instances)"]
  S -->|"deadline propagated"| D["Courier partner API (real dependency)"]
  S -.-> M["Metrics, logs, traces (managed)"]
  K["Secret store and certificate manager"] -.-> G
  K -.-> S
```

The gateway terminates TLS (the lab's self-signed connector is replaced by a managed certificate), enforces timeouts and size limits, and may add authentication and rate limiting that the lab lacks. The lab's loopback guard becomes network policy.

### 3.3 gRPC internal calls through a mesh (ESTIMATE, UNVERIFIED)

```mermaid
flowchart LR
  A["Caller service + Envoy sidecar"] -->|"mutual TLS, HTTP/2, grpc-timeout"| B["ParcelPath + Envoy sidecar"]
  B -->|"deadline minus reserve"| C["Courier partner API"]
  P["Mesh control plane: routes, timeouts, retries, certificates (ESTIMATE)"] -.-> A
  P -.-> B
```

The sidecars give mutual TLS, per-route timeouts, retry policies, circuit breaking and uniform metrics without changing the application, which the lab replaces with its own deadline arithmetic and nothing else. Mesh retries and application retries must be designed together (section 5).

## 4. Settings that change behaviour in the cloud

All defaults are ESTIMATE or UNVERIFIED; the point is which setting exists, not its value.

| Setting | Where | Why it matters for Week 04 concepts |
|---|---|---|
| idle timeout of the load balancer (an ALB default of 60 s is commonly quoted, UNVERIFIED) | gateway or load balancer | must be longer than the client's keep-alive and shorter than the server's, or the first request on a "reused" connection fails; compare Tomcat's own 5 s idle timeout in the lab (ADR-010) |
| backend keep-alive and connection reuse | load balancer to target | HTTP/1.1 backends need keep-alive to amortise handshakes; HTTP/2 backends multiplex |
| request and response size limits of the gateway | gateway | the lab's 16384-byte body limit has an outer counterpart; whichever is smaller wins and gives a different error body |
| integration or request timeout of the gateway (for example 29 s for one managed API product, UNVERIFIED) | gateway | the ceiling for any request the gateway fronts, regardless of the service's own budget |
| per-request timeout and maximum request duration of serverless container platforms (several minutes by default on one product, UNVERIFIED) | platform | an upper limit on a long ETA or a stream |
| gRPC deadline and `grpc-timeout` header handling | proxy or mesh | the deadline must survive each hop; some proxies cap or ignore it |
| health check path and protocol | load balancer, orchestrator | gRPC services need a gRPC-aware health check or a REST health path (the lab's `health.sh` checks gRPC with a TCP connect only, item 19) |
| maximum concurrent HTTP/2 streams per connection | server and proxy | the lab leaves Tomcat's limit at the default (item 14) |
| concurrency per instance (serverless containers) | platform | the managed counterpart of the thread pool and of Little's law |
| autoscaling signal and cooldown | orchestrator | CPU stays low while requests wait on a dependency (S04-10), so CPU is a poor scaling signal for a waiting-heavy service; in-flight requests or queue depth are better (ESTIMATE) |
| graceful shutdown and connection draining | orchestrator, load balancer | in-flight requests must finish or be cancelled cleanly; cancellation propagation matters (item 7) |
| TLS policy (minimum version, cipher suites) | load balancer | the lab allows TLS 1.2 and 1.3 only |

## 5. Timeouts that must nest

The layers, outermost first, with ILLUSTRATIVE numbers (not defaults of any product):

| Layer | ILLUSTRATIVE value | Rule |
|---|---|---|
| client library timeout | 3000 ms | greater than everything below, so the server's 504 arrives before the client gives up |
| gateway or load balancer timeout | 2500 ms | greater than the service budget plus its reserve |
| service deadline budget (`X-Deadline-Ms`) | 2000 ms | set by the caller within the allowed range 1 to 5000 ms (lab) |
| courier call timeout | `max(1, 2000 - 50)` = 1950 ms | remaining budget minus the reserve (lab arithmetic, ADR-008) |
| courier's own timeout toward its backends | less than 1950 ms | must fit inside what the courier received in `X-Deadline-Ms` |

If an outer layer is shorter than an inner one, it fires first, the client sees an error from the gateway (a different body), and the inner work continues unless cancellation is propagated (MVC REST does not cancel the courier call, item 7). Retries: a retry at any layer consumes budget and multiplies load: with three layers each retrying three times, one failing call becomes 27 attempts (ILLUSTRATIVE). Put retries inside the deadline, make them idempotent (the event POST is, by `eventId`), add backoff with jitter and a retry budget. The lab has no retries: do not claim that it demonstrates them.

## 6. How failures differ locally and in the cloud

| Failure | Laboratory | Cloud (ESTIMATE) |
|---|---|---|
| slow dependency | `--courier-delay-ms` gives a clean, constant delay that ignores the deadline header | variable latency, long tails, partial responses, brown-outs that vary by region |
| dependency down | connection refused: 502 `courier_unavailable` at once | timeouts, resets, DNS failures, TLS errors, slow failure |
| client disconnect | `abort` tool closes a socket on loopback | mobile clients vanish, proxies close connections, half-open connections linger |
| certificate trouble | self-signed, 30 days, trusted by passing the PEM | expiry, chain problems, wrong name, rotation windows, clock skew |
| connection exhaustion | ephemeral ports of one machine (about 546 new connections per second under an ASSUMPTION, [11-PERFORMANCE.md](11-PERFORMANCE.md) section 6) | NAT gateway port limits, load balancer connection limits, backend max connections |
| overload | one process, no queue in front | a gateway queue, autoscaling lag, throttling responses (429) from the managed layer |
| deployment | stop and start | rolling update, connection draining, two versions live, which is why additive evolution and contract tests matter (ADR-012) |
| security boundary | loopback and file modes | identity, network policy, secret manager, audit |
| time | one clock | skew between hosts; use relative deadlines on the wire |

## 7. Cost worksheet (structure only, no figures)

ILLUSTRATIVE structure. Do not fill with invented prices; use the provider calculators and your measured data.

| Line | Driver | Quantity to obtain | Source of the quantity |
|---|---|---|---|
| compute | instance hours, vCPU and memory, or per-request billing | peak in-flight requests (Little's law), instance concurrency | [11-PERFORMANCE.md](11-PERFORMANCE.md) section 4, measured on the target |
| gateway or load balancer | requests, capacity units, data processed | requests per month, average payload | traffic estimate |
| data transfer | bytes out, cross-zone or cross-region | average response size (JSON versus Protobuf matters here: `serbench`) | `serbench` output, then production sampling |
| TLS and certificates | managed certificate (often no charge), private CA | number of certificates | design |
| secrets | secret count and API calls | secrets and rotation frequency | design |
| observability | log, metric and trace volume | lines per request, retention | [08-RUNBOOK.md](08-RUNBOOK.md) |
| dependency | partner API charges, egress to the partner | calls per ETA, cache hit rate | design |
| availability | second zone or region copy | RPO and RTO | requirements |

## 8. Migration checklist (laboratory to cloud)

1. Replace the in-memory store by a durable one; add a unique key on (parcel, event id) (17 section 8 item 1; see [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)).
2. Put the service behind a gateway or load balancer; terminate TLS with a managed certificate; decide on HTTP/2 or h2c to the targets; check gRPC support of every hop.
3. Move the courier token to a secret store; replace the shared token by per-courier identity; keep it off command lines and logs.
4. Remove the lab endpoints; export the counters as metrics and traces; keep the in-flight gauge and the courier outcome counters.
5. Replace the loopback boundary with network policy; validate the Host header; require authentication on reads; replace sequential ids (items 2, 13).
6. Align the timeouts of client, gateway, service and dependency (section 5); propagate the deadline and cancellation; add a bulkhead and a circuit breaker; decide who retries.
7. Choose the scaling signal (in-flight requests or queue depth) and the instance concurrency from the dependency's latency (Little's law).
8. Add consumer contract tests to the pipeline (ADR-012); run them against the deployed version; keep expand-contract rollouts.
9. Run load tests with real dependency latency from a separate generator, with an open-model tool; record the results next to the assumptions.
10. Repeat the security review ([12-SECURITY.md](12-SECURITY.md) section 12) against the real deployment.

## 9. Scenario-to-cloud map

| Scenario | Cloud counterpart (ESTIMATE) | What changes |
|---|---|---|
| S04-01 REST and gRPC parity | a contract test in the pipeline against a staging endpoint | traffic goes through the gateway and mesh |
| S04-02 error mapping | the same checks through the gateway | the gateway may replace error bodies (a different body for timeouts and size limits) |
| S04-03 pagination under appends | the same against a durable store | the store's isolation level decides stability |
| S04-05 deadline budget and the unbounded baseline | gateway timeout plus service budget plus dependency timeout | nesting (section 5) and retries |
| S04-06 cancellation | cancellation through proxies and the mesh | not every proxy forwards cancellation |
| S04-07 connection reuse and h2c | keep-alive and HTTP/2 between load balancer and target | idle timeout alignment |
| S04-08 TLS | managed certificates, ALPN at the load balancer | no PEM passing; rotation |
| S04-09 serialization and gRPC reuse | the same measurements from a client in the same region | real latency changes the weight of handshakes and of size |
| S04-10 thread models | instance concurrency and autoscaling | scale-out replaces the single pool |
| S04-11 contracts and evolution | consumer contracts in CI, rolling updates | two versions live at once |
| S04-12 outage and recovery | dependency failure drills, game days | real failure modes |

## 10. Signals to watch in the cloud

| Signal | Why | Lab counterpart |
|---|---|---|
| requests in flight per instance | Little's law, saturation | `requests.maxInFlight` |
| 504 and 502 rate by route | dependency health | `courier.timeouts`, `courier.unavailable` |
| request duration p50, p95, p99 per route | tail behaviour | `slowload` output |
| connections per instance, new versus reused, handshake rate | connection reuse | `connections.distinctRemotePorts` (a proxy, item 8) |
| TLS handshake failures and certificate days to expiry | certificate health | self-signed 30 days (item 6) |
| gateway timeout count | nesting problems | none |
| cancelled requests | wasted work | `courier.cancelled`, simulator `aborted` |
| retry rate | amplification | none |
| error codes by `error` string | contract health | `error` field of the body |

## 11. Interview framing

A short answer that stays honest: "I built the mechanism locally: two protocols on one contract, a deadline budget that shrinks across hops, connection reuse and TLS, and the thread models compared on a slow dependency, all on loopback with the numbers left to be measured. In the cloud the same ideas sit behind a gateway or load balancer with managed certificates, so the new risks are the gaps between layers: idle timeouts, HTTP/2 and gRPC support at every hop, timeouts that do not nest, retries that multiply, and cancellation that does not propagate. I would verify each of those against the provider's current documentation before relying on it, because the lab cannot show them." Follow with the cost of each choice and with what you would measure first.

Do not say: "gRPC is faster", "virtual threads remove the need for limits", "the gateway handles timeouts for us" or any product limit from memory without checking.

## 12. What is deliberately not claimed

- No price, no latency, no throughput and no limit of any cloud product.
- No statement that a product supports gRPC, h2c or a given timeout, beyond "check this".
- No claim that the lab reproduces cloud behaviour: it demonstrates the mechanism only.
- No claim that the WebFlux variant or virtual threads are the right choice on any platform.
