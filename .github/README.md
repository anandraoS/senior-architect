# Production scenarios · incident manager’s index

**36 projects** · Java 21 · one local browser dashboard · one dedicated branch per exercise

[Start with the incident guide](https://github.com/anandraoS/senior-architect/blob/codex/production-scenarios/production-scenarios/INCIDENT-GUIDE.md) · [Dynatrace, JVM, SQL and Grafana walkthrough](https://github.com/anandraoS/senior-architect/blob/codex/production-scenarios/production-scenarios/MONITORING.md)

## Choose by symptom

- **High CPU** — 01 and 10. **Unresponsive API** — 02, 04, 08, 09 and 27.
- **Restarting or unavailable** — 03 and 11–13. **High thread usage** — 04, 08, 09 and 35.
- **Database slow** — 05 and 15–20. **Only some users slow** — 10, 14, 15, 26 and 35.
- **Dependency or network** — 21–28. **Delayed or incorrect business data** — 29–33.
- **Deployment-specific errors** — 12, 34 and 36. **Memory pressure** — 06 and 07.

## Rehearse an incident

Click a title below to open its dedicated branch and guide. Clicking a GitHub link changes the browser view only. To run locally, use the checkout instructions on that page. This index branch also contains all projects, so you can run any ID without switching.

```bash
git fetch origin
git switch codex/production-scenarios
bash production-scenarios/run.sh 01
```

Open [the live incident board](http://127.0.0.1:20990). Compare 8 seconds of baseline, 35 seconds of injected behavior and 12 seconds of recovery. Use Ctrl-C before starting another case. Evidence stays under the ignored production-scenarios/.run directory. Each new run replaces that case’s prior sample file. All examples use fictional data. **PREDICTED** behavior is documented for rehearsal. These exercises have not been executed or validated against a Dynatrace tenant.

Java 21 JDK and Bash are required. The six PostgreSQL projects also require the existing Week 02 database and JDBC driver, downloaded with Maven on a cache miss. The local models do not require Kubernetes, Kafka or Dynatrace. No monitoring account is needed for the browser board.

## Scenario directory

| ID | Open project branch | What the customer sees | Exercise |
| --- | --- | --- | --- |
| 01 | [CPU saturation in search](https://github.com/anandraoS/senior-architect/tree/codex/incident-01-cpu-hot-loop/production-scenarios/01-cpu-hot-loop) | Book searches slow down after a ranking change. | JVM / OS |
| 02 | [Requests hang while health stays green](https://github.com/anandraoS/senior-architect/tree/codex/incident-02-no-response/production-scenarios/02-no-response) | Checkout times out while the health page keeps answering. | JVM / OS |
| 03 | [Worker repeatedly exits and restarts](https://github.com/anandraoS/senior-architect/tree/codex/incident-03-restart-loop/production-scenarios/03-restart-loop) | A new release keeps losing its background worker. | JVM / OS |
| 04 | [Request thread pool exhausted](https://github.com/anandraoS/senior-architect/tree/codex/incident-04-thread-starvation/production-scenarios/04-thread-starvation) | Customers queue behind long-running work despite low CPU. | JVM / OS |
| 05 | [A database call dominates response time](https://github.com/anandraoS/senior-architect/tree/codex/incident-05-slow-sql/production-scenarios/05-slow-sql) | The balance API becomes slow for a subset of requests. | PostgreSQL |
| 06 | [Retained objects grow across requests](https://github.com/anandraoS/senior-architect/tree/codex/incident-06-heap-retention/production-scenarios/06-heap-retention) | Memory pressure grows while request volume stays steady. | JVM / OS |
| 07 | [Allocation pressure and frequent GC](https://github.com/anandraoS/senior-architect/tree/codex/incident-07-allocation-churn/production-scenarios/07-allocation-churn) | Latency becomes uneven during report generation. | JVM / OS |
| 08 | [Requests serialize on a shared lock](https://github.com/anandraoS/senior-architect/tree/codex/incident-08-monitor-contention/production-scenarios/08-monitor-contention) | One slow request stalls unrelated accounts. | JVM / OS |
| 09 | [Two transfers wait on opposite locks](https://github.com/anandraoS/senior-architect/tree/codex/incident-09-lock-order/production-scenarios/09-lock-order) | Transfers between the same two accounts intermittently fail. | JVM / OS |
| 10 | [One tenant monopolizes compute](https://github.com/anandraoS/senior-architect/tree/codex/incident-10-hot-tenant/production-scenarios/10-hot-tenant) | A small customer cohort reports severe latency on an otherwise fast endpoint. | JVM / OS |
| 11 | [Live instance fails its readiness check](https://github.com/anandraoS/senior-architect/tree/codex/incident-11-readiness/production-scenarios/11-readiness) | Healthy-looking pods receive no traffic after deployment. | Local model |
| 12 | [Malformed configuration breaks a release](https://github.com/anandraoS/senior-architect/tree/codex/incident-12-bad-config/production-scenarios/12-bad-config) | Only the new deployment rejects traffic during initialization. | Local model |
| 13 | [Unclosed resources exhaust a handle budget](https://github.com/anandraoS/senior-architect/tree/codex/incident-13-handle-leak/production-scenarios/13-handle-leak) | A service gradually stops opening files even though heap looks healthy. | JVM / OS |
| 14 | [Oversized responses hurt a few users](https://github.com/anandraoS/senior-architect/tree/codex/incident-14-large-response/production-scenarios/14-large-response) | Users with long histories report slow downloads. | Local model |
| 15 | [Large accounts scan far more rows](https://github.com/anandraoS/senior-architect/tree/codex/incident-15-data-skew/production-scenarios/15-data-skew) | The same API is fast for most accounts and slow for large ones. | PostgreSQL |
| 16 | [Database pool acquisition timeout](https://github.com/anandraoS/senior-architect/tree/codex/incident-16-connection-pool/production-scenarios/16-connection-pool) | Requests fail while SQL execution itself stays fast. | Local model |
| 17 | [Blocked database transaction](https://github.com/anandraoS/senior-architect/tree/codex/incident-17-db-lock/production-scenarios/17-db-lock) | Only operations touching one resource exceed the deadline. | PostgreSQL |
| 18 | [N+1 database round trips](https://github.com/anandraoS/senior-architect/tree/codex/incident-18-n-plus-one/production-scenarios/18-n-plus-one) | An order page slows down as line items increase. | PostgreSQL |
| 19 | [A predicate bypasses an existing index](https://github.com/anandraoS/senior-architect/tree/codex/incident-19-query-plan/production-scenarios/19-query-plan) | Search slows after a change to the filter expression. | PostgreSQL |
| 20 | [Database work exceeds its deadline](https://github.com/anandraoS/senior-architect/tree/codex/incident-20-statement-timeout/production-scenarios/20-statement-timeout) | A report fails at a repeatable duration with a query cancellation. | PostgreSQL |
| 21 | [A downstream dependency dominates latency](https://github.com/anandraoS/senior-architect/tree/codex/incident-21-downstream-latency/production-scenarios/21-downstream-latency) | Shipping quotes slow the entire checkout. | Local model |
| 22 | [Retries amplify a small outage](https://github.com/anandraoS/senior-architect/tree/codex/incident-22-retry-storm/production-scenarios/22-retry-storm) | A payment provider receives many more calls than customer requests. | Local model |
| 23 | [Circuit opens and callers fail fast](https://github.com/anandraoS/senior-architect/tree/codex/incident-23-circuit-breaker/production-scenarios/23-circuit-breaker) | Response times suddenly look better while errors rise. | Local model |
| 24 | [Simultaneous cache misses overwhelm the origin](https://github.com/anandraoS/senior-architect/tree/codex/incident-24-cache-stampede/production-scenarios/24-cache-stampede) | A traffic spike follows the expiry of one popular item. | Local model |
| 25 | [Cache evictions cause repeated slow reads](https://github.com/anandraoS/senior-architect/tree/codex/incident-25-cache-thrash/production-scenarios/25-cache-thrash) | The same catalogue pages reload on every visit. | Local model |
| 26 | [One tenant receives 429 responses](https://github.com/anandraoS/senior-architect/tree/codex/incident-26-rate-limit/production-scenarios/26-rate-limit) | Batch imports fail while normal browsing looks healthy. | Local model |
| 27 | [Sequential calls exhaust the request budget](https://github.com/anandraoS/senior-architect/tree/codex/incident-27-deadline-budget/production-scenarios/27-deadline-budget) | Every dependency meets its individual target but checkout still times out. | Local model |
| 28 | [Peer resets a TCP connection](https://github.com/anandraoS/senior-architect/tree/codex/incident-28-connection-reset/production-scenarios/28-connection-reset) | Some calls fail before the service returns any HTTP response. | JVM / OS |
| 29 | [Event consumers fall behind incoming traffic](https://github.com/anandraoS/senior-architect/tree/codex/incident-29-consumer-lag/production-scenarios/29-consumer-lag) | Orders are accepted but confirmation is delayed. | Local model |
| 30 | [One hot key dominates a partition](https://github.com/anandraoS/senior-architect/tree/codex/incident-30-partition-skew/production-scenarios/30-partition-skew) | A single merchant sees stale notifications despite idle consumers. | Local model |
| 31 | [A malformed event blocks progress](https://github.com/anandraoS/senior-architect/tree/codex/incident-31-poison-record/production-scenarios/31-poison-record) | One consumer repeatedly logs the same offset while other partitions advance. | Local model |
| 32 | [A retry applies the same event twice](https://github.com/anandraoS/senior-architect/tree/codex/incident-32-duplicate-delivery/production-scenarios/32-duplicate-delivery) | A customer reports a double debit despite successful HTTP responses. | Local model |
| 33 | [A stale update overwrites newer state](https://github.com/anandraoS/senior-architect/tree/codex/incident-33-out-of-order/production-scenarios/33-out-of-order) | A shipped order appears to return to confirmed state. | Local model |
| 34 | [A rolling release breaks older clients](https://github.com/anandraoS/senior-architect/tree/codex/incident-34-contract-drift/production-scenarios/34-contract-drift) | Some clients fail only when routed to a new instance. | Local model |
| 35 | [A batch tenant consumes shared capacity](https://github.com/anandraoS/senior-architect/tree/codex/incident-35-noisy-neighbor/production-scenarios/35-noisy-neighbor) | Small interactive orders queue behind one tenant's import. | Local model |
| 36 | [One node rejects valid time-bound requests](https://github.com/anandraoS/senior-architect/tree/codex/incident-36-clock-skew/production-scenarios/36-clock-skew) | Signed requests fail intermittently on one replica. | Local model |
