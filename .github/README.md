# 42 · Startup exceeds liveness budget

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-42-probe-loop/production-scenarios/42-probe-loop/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-42-probe-loop/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-42-probe-loop/production-scenarios/MONITORING.md)

**Customer report** — A release never becomes available on cold nodes.

**Manager decision** — What distinguishes a slow startup from a dead process? Name the affected cohort, incident owner and next update time. Identify one observation that would rule out your leading hypothesis.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 42
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce locally

With Java 21 and Bash, run from a clean checkout. Skip the first two lines on the index branch.

```bash
git fetch origin
git switch codex/incident-42-probe-loop
bash production-scenarios/run.sh 42
```

Open [the incident board](http://127.0.0.1:20990). Compare the operation evidence across 8 seconds of baseline, 35 seconds of incident and 12 seconds of recovery. Ctrl-C stops the board. In IntelliJ, inspect `exercise` with `bad` true and false. This bounded Java model uses fictional inputs. The runner automatically restores the control path. Real infrastructure is unchanged.

<details>
<summary>Reveal investigation and recovery guide</summary>

## Investigate

1. **PREDICTED evidence to investigate** — Line up startup duration with probe failures and restart intervals. Compare a warm replica with a cold replica.
2. **Dynatrace with production instrumentation** — Infrastructure → affected host or Kubernetes workload → compare resource charts and events with a healthy peer. Use the same incident window and inspect the specific signals above. The local model does not send telemetry.
3. **Mitigation to evaluate** — Use a bounded startup probe based on measured startup percentiles. Keep readiness independent.
4. **Recovery criteria** — A cold instance completes initialization before its first liveness deadline.

## Debrief

What distinguishes a slow startup from a dead process? State a rollback trigger, the evidence you would preserve and a prevention action with an owner. Separate what the model demonstrates from the production checks you still need.

</details>
