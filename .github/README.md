# 68 · A blocked log sink stalls request threads

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-68-log-pressure/production-scenarios/68-log-pressure/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-68-log-pressure/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-68-log-pressure/production-scenarios/MONITORING.md)

**Customer report** — API latency jumps during verbose diagnostic logging.

**Manager decision** — Which logs can be sampled safely during an outage? Name the affected cohort, incident owner and next update time. Identify one observation that would rule out your leading hypothesis.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 68
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce locally

With Java 21 and Bash, run from a clean checkout. Skip the first two lines on the index branch.

```bash
git fetch origin
git switch codex/incident-68-log-pressure
bash production-scenarios/run.sh 68
```

Open [the incident board](http://127.0.0.1:20990). Compare the operation evidence across 8 seconds of baseline, 35 seconds of incident and 12 seconds of recovery. Ctrl-C stops the board. In IntelliJ, inspect `exercise` with `bad` true and false. This bounded Java model uses fictional inputs. The runner automatically restores the control path. Real infrastructure is unchanged.

<details>
<summary>Reveal investigation and recovery guide</summary>

## Investigate

1. **PREDICTED evidence to investigate** — Compare thread waits in appenders with sink throughput and queue depth. Check downstream timings separately.
2. **Dynatrace with production instrumentation** — Compare service counters and collected traces with independent gateway logs. Inspect telemetry pipeline health for missing data. Use the same incident window and inspect the specific signals above. The local model does not send telemetry.
3. **Mitigation to evaluate** — Reduce debug volume and isolate mandatory audit traffic on a durable path.
4. **Recovery criteria** — Debug backlog clears, audit records reconcile and request latency normalizes.

## Debrief

Which logs can be sampled safely during an outage? State a rollback trigger, the evidence you would preserve and a prevention action with an owner. Separate what the model demonstrates from the production checks you still need.

</details>
