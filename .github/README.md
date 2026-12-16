# 43 · Rolling update removes too much capacity

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-43-rollout-capacity/production-scenarios/43-rollout-capacity/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-43-rollout-capacity/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-43-rollout-capacity/production-scenarios/MONITORING.md)

**Customer report** — Errors appear during every deployment and clear afterwards.

**Manager decision** — How much spare capacity must remain while a batch warms up? Name the affected cohort, incident owner and next update time. Identify one observation that would rule out your leading hypothesis.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 43
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce locally

With Java 21 and Bash, run from a clean checkout. Skip the first two lines on the index branch.

```bash
git fetch origin
git switch codex/incident-43-rollout-capacity
bash production-scenarios/run.sh 43
```

Open [the incident board](http://127.0.0.1:20990). Compare the operation evidence across 8 seconds of baseline, 35 seconds of incident and 12 seconds of recovery. Ctrl-C stops the board. In IntelliJ, inspect `exercise` with `bad` true and false. This bounded Java model uses fictional inputs. The runner automatically restores the control path. Real infrastructure is unchanged.

<details>
<summary>Reveal investigation and recovery guide</summary>

## Investigate

1. **PREDICTED evidence to investigate** — Compare ready capacity during rollout with arrival rate and per-pod sustainable throughput. Check surge and unavailable settings.
2. **Dynatrace with production instrumentation** — Infrastructure → affected host or Kubernetes workload → compare resource charts and events with a healthy peer. Use the same incident window and inspect the specific signals above. The local model does not send telemetry.
3. **Mitigation to evaluate** — Pause the rollout, restore healthy capacity and resume with a smaller unavailable budget.
4. **Recovery criteria** — The next rollout maintains adequate ready capacity through warm-up.

## Debrief

How much spare capacity must remain while a batch warms up? State a rollback trigger, the evidence you would preserve and a prevention action with an owner. Separate what the model demonstrates from the production checks you still need.

</details>
