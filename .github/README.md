# Production scenarios · incident manager’s index

**72 projects** · Java 21 · one local browser dashboard · one dedicated branch per exercise

[Start with the incident guide](https://github.com/anandraoS/senior-architect/blob/codex/production-scenarios/production-scenarios/INCIDENT-GUIDE.md) · [Dynatrace, JVM, SQL and Grafana walkthrough](https://github.com/anandraoS/senior-architect/blob/codex/production-scenarios/production-scenarios/MONITORING.md)

## Run one scenario

From the repository root on the index branch, start Docker Desktop and use Python 3.9+ and JDK 21. The launcher accepts one number. For example, run the CPU case with

```bash
./production-scenarios/scenario 1
```

Choose any ID from 1 through 72. Leading zeros are optional. The launcher starts the existing Week 02 PostgreSQL database, Kafka with JMX, Kafka UI, metrics exporters, Prometheus and Grafana. It waits for readiness and launches only the selected Java project in the background. First use may download dependencies. PostgreSQL labs need Maven if the JDBC driver is missing.

Follow the printed Grafana link or open [the live board](http://127.0.0.1:20990). After about 55 seconds you can launch another number. The script refuses to replace an active run. The live board closes five minutes after recovery. Shared services remain available until you stop them.

```bash
./production-scenarios/scenario 0
```

Zero stops the launcher’s Java lab and the shared stack, including services already running before launch. Other projects using that stack will disconnect. Data volumes and recordings are retained. Each new run replaces that case’s previous samples. Logs are in `production-scenarios/.run/`.

## Grafana and Prometheus

Open [Production incidents in Grafana](http://127.0.0.1:3000/d/production-incidents/production-incidents-c2b7-72-rehearsals?var-scenario=29) and choose a scenario. The first row reports whether the fault appeared and the final five probes were clear. Compare the three measurements and the affected counts. The two live graphs use the selected time range. To see an older incident, set an absolute range from **Run started** through the next two minutes. The phase cards retain the latest capture while the exporter runs.

From the index branch with the existing Kafka stack configured, start monitoring before running the labs.

```bash
mkdir -p production-scenarios/.run
docker compose -f infrastructure/kafka/compose.yaml up -d incident-metrics prometheus grafana
docker compose -f infrastructure/kafka/compose.yaml kill -s HUP prometheus
bash week-02/scripts/db-up.sh
python3 production-scenarios/run-all.py
sleep 3
python3 production-scenarios/verify-grafana.py --history
```

The history check uses the capture timestamps. Omit `--history` to check retained snapshots later. To watch one new incident, select its ID in Grafana and run `bash production-scenarios/run.sh 29`. The exporter reads both individual and batch lab samples.

## Review the recorded incidents

From the repository root on the index branch, open the local recording with `open production-scenarios/.run/dashboard.html`. Select an incident or use the arrows. The three cards preserve the healthy state, an affected probe and the restored state. Click the chart or use the probe slider to inspect the transition.

To capture a fresh set with Java 21, Python 3.9+ and the existing Week 02 PostgreSQL instance, run the following. The batch runs up to 12 labs concurrently. Use the individual runner for isolated performance measurements.

```bash
bash week-02/scripts/db-up.sh
python3 production-scenarios/run-all.py
open production-scenarios/.run/dashboard.html
```

To refresh selected cases, run `python3 production-scenarios/run-all.py 14 29` and then `python3 production-scenarios/replay.py` after all recordings are available. Each run replaces the selected local samples. The offline dashboard contains lab evidence and stays in the ignored .run folder.

## Solve all 72

On the index branch run `python3 production-scenarios/practice.py` with Python 3.9 or newer. You get a customer report before the diagnosis. Answer five questions, compare your response with the guide and score yourself. Credit each specific, defensible answer once. Only 5/5 marks a case solved. The next draw prefers unseen cases and then retries. Use `python3 production-scenarios/practice.py status` for remaining IDs or append an ID such as `37` to practice a particular case.

Only IDs, attempt counts and latest scores are saved in ignored `production-scenarios/.run/progress.json`. Use fictional answers. After scoring, run the project and check whether its evidence supports your diagnosis. Rehearse a one-minute update with impact, owner, mitigation and next checkpoint.

## Choose by symptom

- **Infrastructure and capacity** — 37–44. **Network and gateway** — 45–48.
- **Incorrect business results** — 49–55. **Event processing and compensation** — 56–60.
- **Scheduled work** — 61–64. **Monitoring blind spots** — 65–68.
- **Disaster recovery, failover and error budgets** — 69–72.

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

Open [the live incident board](http://127.0.0.1:20990). Compare 8 seconds of baseline, 35 seconds of injected behavior and 12 seconds of recovery. Use Ctrl-C before starting another case. Evidence stays under the ignored production-scenarios/.run directory. Each new run replaces that case’s prior sample file. All examples use fictional data. **PREDICTED** behavior is documented for rehearsal. Dynatrace instructions require an instrumented environment and have not been validated against a tenant.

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
| 37 | [Disk space exhaustion](https://github.com/anandraoS/senior-architect/tree/codex/incident-37-disk-full/production-scenarios/37-disk-full) | Invoice exports stop while order creation still works. | Local model |
| 38 | [File count limit reached](https://github.com/anandraoS/senior-architect/tree/codex/incident-38-inode-pressure/production-scenarios/38-inode-pressure) | New uploads fail despite plenty of free disk space. | Local model |
| 39 | [Container throttling below node capacity](https://github.com/anandraoS/senior-architect/tree/codex/incident-39-cpu-quota/production-scenarios/39-cpu-quota) | Response times spike on one replica although node CPU is low. | Local model |
| 40 | [Container memory limit exceeded outside the heap](https://github.com/anandraoS/senior-architect/tree/codex/incident-40-oom-termination/production-scenarios/40-oom-termination) | A file processing worker restarts even though heap use is stable. | Local model |
| 41 | [Autoscaler requests unschedulable replicas](https://github.com/anandraoS/senior-architect/tree/codex/incident-41-pending-pods/production-scenarios/41-pending-pods) | Scaling reports more replicas but the queue keeps growing. | Local model |
| 42 | [Startup exceeds liveness budget](https://github.com/anandraoS/senior-architect/tree/codex/incident-42-probe-loop/production-scenarios/42-probe-loop) | A release never becomes available on cold nodes. | Local model |
| 43 | [Rolling update removes too much capacity](https://github.com/anandraoS/senior-architect/tree/codex/incident-43-rollout-capacity/production-scenarios/43-rollout-capacity) | Errors appear during every deployment and clear afterwards. | Local model |
| 44 | [Single-zone dependency failure](https://github.com/anandraoS/senior-architect/tree/codex/incident-44-zone-loss/production-scenarios/44-zone-loss) | One region loses checkout while other operations remain healthy. | Local model |
| 45 | [Stale name resolution after cutover](https://github.com/anandraoS/senior-architect/tree/codex/incident-45-dns-stale/production-scenarios/45-dns-stale) | Some application instances still call a retired destination. | Local model |
| 46 | [Expired certificate on one listener](https://github.com/anandraoS/senior-architect/tree/codex/incident-46-certificate-expiry/production-scenarios/46-certificate-expiry) | A fraction of mobile clients fail before any API trace appears. | Local model |
| 47 | [Idle connection lifetime mismatch](https://github.com/anandraoS/senior-architect/tree/codex/incident-47-stale-keepalive/production-scenarios/47-stale-keepalive) | The first call after a quiet period fails and a retry works. | Local model |
| 48 | [Gateway body limit mismatch](https://github.com/anandraoS/senior-architect/tree/codex/incident-48-gateway-size/production-scenarios/48-gateway-size) | Only larger product imports are rejected after a gateway migration. | Local model |
| 49 | [Read-after-write inconsistency](https://github.com/anandraoS/senior-architect/tree/codex/incident-49-replica-lag/production-scenarios/49-replica-lag) | A new order disappears briefly after successful checkout. | Local model |
| 50 | [Concurrent writes overwrite each other](https://github.com/anandraoS/senior-architect/tree/codex/incident-50-lost-update/production-scenarios/50-lost-update) | Two successful credits leave an incorrect balance. | Local model |
| 51 | [Inventory oversold under concurrency](https://github.com/anandraoS/senior-architect/tree/codex/incident-51-double-booking/production-scenarios/51-double-booking) | Two customers receive confirmation for the final item. | Local model |
| 52 | [Order saved but event never published](https://github.com/anandraoS/senior-architect/tree/codex/incident-52-partial-commit/production-scenarios/52-partial-commit) | Paid orders are missing from downstream fulfilment. | Local model |
| 53 | [Offset pagination skips or repeats rows](https://github.com/anandraoS/senior-architect/tree/codex/incident-53-pagination-gaps/production-scenarios/53-pagination-gaps) | A customer export contains duplicates during concurrent inserts. | Local model |
| 54 | [Rounding policy mismatch](https://github.com/anandraoS/senior-architect/tree/codex/incident-54-rounding/production-scenarios/54-rounding) | Ledger and settlement totals differ by small amounts. | Local model |
| 55 | [Old writer meets a new mandatory column](https://github.com/anandraoS/senior-architect/tree/codex/incident-55-schema-migration/production-scenarios/55-schema-migration) | Only older workers fail to save records after a database release. | Local model |
| 56 | [Consumer commits before processing completes](https://github.com/anandraoS/senior-architect/tree/codex/incident-56-checkpoint/production-scenarios/56-checkpoint) | A missing notification is reported even though consumer lag is zero. | Local model |
| 57 | [Processing exceeds the poll interval](https://github.com/anandraoS/senior-architect/tree/codex/incident-57-rebalance/production-scenarios/57-rebalance) | Consumers keep rejoining the group and processing slows sharply. | Local model |
| 58 | [Backlog ages beyond retention](https://github.com/anandraoS/senior-architect/tree/codex/incident-58-retention-gap/production-scenarios/58-retention-gap) | An offline consumer cannot retrieve the start of its backlog. | Local model |
| 59 | [One invalid item rolls back a complete batch](https://github.com/anandraoS/senior-architect/tree/codex/incident-59-batch-failure/production-scenarios/59-batch-failure) | Valid payments stay pending behind one invalid instruction. | Local model |
| 60 | [Failed saga compensation leaves stock reserved](https://github.com/anandraoS/senior-architect/tree/codex/incident-60-compensation/production-scenarios/60-compensation) | Cancelled payments leave inventory unavailable. | Local model |
| 61 | [A scheduled local time disappears](https://github.com/anandraoS/senior-architect/tree/codex/incident-61-dst-gap/production-scenarios/61-dst-gap) | One region misses its March settlement run. | Local model |
| 62 | [A second import starts before the first finishes](https://github.com/anandraoS/senior-architect/tree/codex/incident-62-job-overlap/production-scenarios/62-job-overlap) | Nightly imports slow down and overwrite recent changes. | Local model |
| 63 | [Late arrivals fall behind a watermark](https://github.com/anandraoS/senior-architect/tree/codex/incident-63-late-data/production-scenarios/63-late-data) | Yesterday’s totals exclude orders that arrived overnight. | Local model |
| 64 | [Two scheduler replicas claim one payout](https://github.com/anandraoS/senior-architect/tree/codex/incident-64-duplicate-trigger/production-scenarios/64-duplicate-trigger) | Payout files arrive twice after scaling up. | Local model |
| 65 | [Sampling hides failed requests](https://github.com/anandraoS/senior-architect/tree/codex/incident-65-trace-bias/production-scenarios/65-trace-bias) | Support sees failures that never appear in trace search. | Local model |
| 66 | [Unique metric labels exhaust a series budget](https://github.com/anandraoS/senior-architect/tree/codex/incident-66-series-limit/production-scenarios/66-series-limit) | Monitoring drops new services as order traffic increases. | Local model |
| 67 | [Transport success masks business failure](https://github.com/anandraoS/senior-architect/tree/codex/incident-67-false-success/production-scenarios/67-false-success) | Customers cannot place orders while availability remains green. | Local model |
| 68 | [A blocked log sink stalls request threads](https://github.com/anandraoS/senior-architect/tree/codex/incident-68-log-pressure/production-scenarios/68-log-pressure) | API latency jumps during verbose diagnostic logging. | Local model |
| 69 | [Restore point misses the data loss objective](https://github.com/anandraoS/senior-architect/tree/codex/incident-69-backup-age/production-scenarios/69-backup-age) | Recovered balances omit recent transactions. | Local model |
| 70 | [Restore throughput misses the recovery deadline](https://github.com/anandraoS/senior-architect/tree/codex/incident-70-restore-deadline/production-scenarios/70-restore-deadline) | A regional restore is progressing but customers still cannot log in. | Local model |
| 71 | [Failover overwhelms the surviving region](https://github.com/anandraoS/senior-architect/tree/codex/incident-71-failover-overload/production-scenarios/71-failover-overload) | A second region becomes unreliable after traffic shifts. | Local model |
| 72 | [A small error rate consumes the monthly allowance](https://github.com/anandraoS/senior-architect/tree/codex/incident-72-budget-burn/production-scenarios/72-budget-burn) | Intermittent checkout errors persist through several releases. | Local model |
