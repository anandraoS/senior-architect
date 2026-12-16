# Finding the bottleneck in the dashboards

[Manager guide](INCIDENT-GUIDE.md) · [Project index](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios)

## Reading the comparison

The bottom strip marks fault signatures in orange. Counts include errors and case-specific evidence such as incorrect balances, scan plans or delivery gaps. Case 67 measures failure masking. An accurately reported 503 for the declined operation is a healthy monitoring outcome in that case. The Problem card retains an affected probe even if subsequent requests succeed.

The recovered label requires a clean baseline, at least one incident signature and five consecutive clean probes at the end. The time shown starts at the first recovery sample and measures the delay until the final continuous clean run. A zero means the first recovery sample was already clear. The circuit breaker and queue may take several probes to settle. These are lab criteria. Use the business verification steps before concluding a production incident.

## Local browser board

Start a project, then open [the incident board](http://127.0.0.1:20990). Run only one live HTTP dashboard at a time. The batch runner skips the HTTP listener. The board reads GET /samples once per second. It shows internal synthetic probes and their observed duration, status, process CPU relative to a core, heap, thread count and exercise-specific evidence. The HTTP server serves the dashboard independently. Lab statuses describe probe outcomes, not actual gateway responses. Background threads can push CPU over 100% of one core.

Read the evidence lines and compare the three phases. The sample counter restarts per phase. Each experiment restores a healthy code path automatically. This is a control comparison, not proof of a fix in your production environment. Heap can remain high until collection, counters may be cumulative and short-window percentiles are noisy. For short-lived worker pools inspect live thread dumps during the incident, since the thread card samples after each probe.

The exercises do not send data to Dynatrace or change your existing Grafana stack. Production views below require telemetry from your own authorized environment. A standalone lab loop will not automatically create distributed request traces. Names and available features vary by tenant, instrumentation and permissions.

## Dynatrace investigation sequence

1. Open **Services**, select the affected service and request or endpoint. Set a narrow time range around the first slow requests. Record throughput, failure rate and response time distribution. Compare with an equivalent healthy period and the same traffic mix. [Response time analysis](https://docs.dynatrace.com/docs/observe/application-observability/services/services-app/response-time-analysis)
2. Open **Distributed Tracing** for that operation. Filter by duration and timeframe. Pick a slow trace and a healthy one. Compare self time, child spans, repeated calls, exceptions and gaps. Check whether time is spent in the service, a downstream request, database execution or before processing begins. Trace sampling can miss rare cases. [Performance investigation](https://docs.dynatrace.com/latest/observe/distributed-tracing/use-cases/detect-performance-issues)
3. Split by deployment, process, pod and region where available. If only one instance is affected, inspect its CPU quota, memory, GC, active threads, restarts and release history. For CPU or thread issues, open the process in [Profiling](https://docs.dynatrace.com/latest/observe/profiling). Compare hot methods, waiting and blocked time in the same interval.
4. For SQL, drill into [database calls](https://docs.dynatrace.com/latest/observe/services/services-database-monitoring). Compare calls per request, total database time and statement shape. Use the database itself to confirm blockers. For container restarts use [Kubernetes workload health](https://docs.dynatrace.com/latest/observe/kubernetes-app/use-cases/troubleshoot-health-problems) and inspect previous container state, events, exit code and resource limits.
5. For messages, correlate producers and consumers using safe event IDs. Compare throughput, group lag, oldest outstanding age and redelivery. The [Kafka extension](https://docs.dynatrace.com/latest/observe/extensions/apache-kafka) and [message processing views](https://docs.dynatrace.com/docs/observe/application-observability/services/monitor-service-message-processing) require appropriate monitoring coverage.
6. If the backend trace is fast, compare the actual browser waterfall or an authorized real-user session. Identify queue, DNS, connection, TLS, time to first byte, content download and rendering. Check the same operation from a healthy network before declaring a backend incident.

## JVM on the local Mac

Use the PID printed by the board. Confirm it belongs to the live lab with `jcmd -l`. From the repository root use a second terminal during the orange phase. Do not capture unrelated processes.

```bash
PID=12345  # replace with the displayed lab PID
jcmd "$PID" VM.command_line
jcmd "$PID" GC.heap_info
for i in 1 2 3; do jcmd "$PID" Thread.print -l > "production-scenarios/.run/threads-$i.txt"; sleep 2; done
jcmd "$PID" JFR.start name=lab settings=profile duration=15s filename="$PWD/production-scenarios/.run/incident.jfr"
```

Open the recording in JDK Mission Control or IntelliJ if supported. Check execution samples, allocations, pauses, Java monitor events, park durations and socket reads. Look for the same stack in consecutive samples. Distinguish an idle executor from a busy queue. Avoid large heap dumps on pressured production hosts. Collect production diagnostics only under the applicable operational policy.

## PostgreSQL evidence

For the SQL labs use the existing Week 02 PostgreSQL instance. From the root in another terminal during the incident

```bash
docker exec phonerush-w02-db psql -X -U phonerush_admin -d phonerush -c "
SELECT pid, state, wait_event_type, wait_event,
       clock_timestamp() - query_start AS duration,
       pg_blocking_pids(pid) AS blockers
FROM pg_stat_activity WHERE application_name = 'incident-lab'
ORDER BY duration DESC;"
```

Short queries may finish between samples. For project 17 find the blocker PID and its transaction age before proposing action. Project 19 uses an uncommitted table with a random name and rolls the transaction back each time. The outer latency includes fixture creation. Compare the plan evidence instead. Use an approved test copy for expensive EXPLAIN ANALYZE work because it executes the statement.

## Grafana and Prometheus in an instrumented service

These example queries assume matching Micrometer metrics, histograms and labels. Adapt them in Explore. The current Kafka-only Prometheus configuration does not scrape these standalone Java probes.

```promql
histogram_quantile(0.99, sum by (le, uri, instance) (rate(http_server_requests_seconds_bucket[5m])))
sum by (uri) (rate(http_server_requests_seconds_count{status=~"5.."}[5m])) / sum by (uri) (rate(http_server_requests_seconds_count[5m]))
max by (instance) (hikaricp_connections_pending)
sum by (instance) (rate(jvm_gc_pause_seconds_sum[5m]))
sum by (namespace,pod,container) (increase(kube_pod_container_status_restarts_total[15m]))
```

Confirm the denominator is meaningful and use route templates rather than user IDs as metric labels. For the separate real Kafka experiment see [the broker-based lag lab](../infrastructure/kafka/lag-lab/README.md) and [its Grafana dashboard](http://localhost:3000/d/consumer-lag-lab/kafka-consumer-lag-lab). Project 29 itself is a local queue model.

## Prometheus and Grafana

The existing Kafka Compose network contains a read-only incident-metrics service. It reads the latest .run/<case>/samples.tsv for each case and exposes /metrics on internal port 20991. No additional broker or database is needed. The shared fault rules in shared/faults.js keep the local board and exporter aligned. Labels contain case IDs, project names, phases and fixed signal names. Raw evidence, user identifiers and log messages stay out of metric labels.

[Check Prometheus targets](http://127.0.0.1:9090/targets) for production-incidents. Expect UP with a one-second scrape interval. In Grafana Explore select Prometheus and try these instant queries.

```promql
up{job="production-incidents"}
sum(lab_recovered{job="production-incidents"})
lab_signal{scenario="29"}
lab_affected_probes{scenario="32"}
```

The phase totals are gauges for one capture and reset on rerun. The signal cards show the last affected incident probe and latest baseline and recovery probes. Compare them with phase totals to avoid mistaking a representative sample for an average. Recovery requires a clean baseline, a detected fault and five clean final probes. A lagging queue may still have affected probes early in recovery. The recent fault percentage graph uses the last ten probes and hides idle captures after four seconds. Historical charts require Prometheus to have been running during the incident. Opening a saved recording does not reconstruct missing history.

Use the index branch for all 72 cases or a dedicated incident branch for one case. Keep the branch checked out while monitoring because the Compose bind mounts reference its source files. From the repository root with the existing Kafka stack configured, start monitoring before the exercise.

```bash
mkdir -p production-scenarios/.run
docker compose -f infrastructure/kafka/compose.yaml up -d incident-metrics prometheus grafana
docker compose -f infrastructure/kafka/compose.yaml kill -s HUP prometheus
```

Run the case using its README, then select its ID in [Grafana](http://127.0.0.1:3000/d/production-incidents/production-incidents-c2b7-72-rehearsals). After recovery, allow three seconds for scraping and run `python3 production-scenarios/verify-grafana.py --history`. The check covers the projects present on the current branch.

After changing exporter code, restart incident-metrics. After a Prometheus configuration change validate with promtool and send SIGHUP. Grafana provisions the JSON dashboard automatically.
