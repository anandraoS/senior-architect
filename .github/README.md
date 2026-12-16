# 35 · A batch tenant consumes shared capacity

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-35-noisy-neighbor/production-scenarios/35-noisy-neighbor/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-35-noisy-neighbor/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-35-noisy-neighbor/production-scenarios/MONITORING.md)

**Customer report** — Small interactive orders queue behind one tenant's import.

**Incident lead** — Engage the service runtime owner. Establish the affected customer percentage, business operation and onset time. Ask for a healthy comparison before authorizing a change.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 35
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce on your Mac

This exercise uses a bounded local workload. Production services, credentials and monitoring agents are unnecessary.

Run these commands from the existing repository with a clean working tree. Skip the first two lines if you are already on the index branch with all projects available.

```bash
git fetch origin
git switch codex/incident-35-noisy-neighbor
bash production-scenarios/run.sh 35
```

Open [the incident dashboard](http://127.0.0.1:20990). Watch elapsed time, worker outcome and the latest evidence. Take three thread dumps during the fault. The runner switches from baseline to incident at about 8 seconds, removes the fault after another 35 seconds and observes recovery for 12 seconds. It leaves the board open for five minutes. Ctrl-C stops it earlier.

## Investigate

1. **PREDICTED evidence** — Compare queue wait by workload class with the actual service time of an interactive request.
2. **Dynatrace in an instrumented environment** — Profiling → thread analysis for the affected process. Compare blocked, parked and running stacks. Match the lock owner or saturated executor with a slow trace.
3. **Challenge the hypothesis** — Fleet capacity may look sufficient while one shared queue is unfair.
4. **Mitigation to assess** — Reserve capacity for interactive traffic and enforce per-tenant concurrency limits.
5. **Recovery criteria** — Interactive p95 recovers while batch jobs continue making progress.


The probe cancels remaining synthetic batch work at the end of each trial. Use the interactive deadline for this comparison. Measure sustained batch throughput separately in production.

The lab performs a controlled comparison, not a production repair. In [Scenario.java](https://github.com/anandraoS/senior-architect/blob/codex/incident-35-noisy-neighbor/production-scenarios/35-noisy-neighbor/Scenario.java), inspect the `bad` path and the control path. In IntelliJ, set a breakpoint in `exercise` to compare them. Pausing changes the timing.

## Debrief

From the repository root, inspect the recorded samples.

```bash
tail -n 12 production-scenarios/.run/35-noisy-neighbor/samples.tsv
awk -F '\t' '$2=="incident" && ++n<=8' production-scenarios/.run/35-noisy-neighbor/samples.tsv
```

Record the first abnormal signal, the evidence that rules out the alternative above, the owner of the proposed intervention, when you would reverse it and how you would confirm the customer is unblocked. Leave measurements blank until the local run.
