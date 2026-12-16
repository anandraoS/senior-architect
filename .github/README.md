# 21 · A downstream dependency dominates latency

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-21-downstream-latency/production-scenarios/21-downstream-latency/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-21-downstream-latency/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-21-downstream-latency/production-scenarios/MONITORING.md)

**Customer report** — Shipping quotes slow the entire checkout.

**Incident lead** — Engage the caller and downstream service owners. Establish the affected customer percentage, business operation and onset time. Ask for a healthy comparison before authorizing a change.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 21
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce on your Mac

This exercise uses a bounded local workload. Production services, credentials and monitoring agents are unnecessary.

Run these commands from the existing repository with a clean working tree. Skip the first two lines if you are already on the index branch with all projects available.

```bash
git fetch origin
git switch codex/incident-21-downstream-latency
bash production-scenarios/run.sh 21
```

Open [the incident dashboard](http://127.0.0.1:20990). Watch attempts or child timing, success rate and total duration. The runner switches from baseline to incident at about 8 seconds, removes the fault after another 35 seconds and observes recovery for 12 seconds. It leaves the board open for five minutes. Ctrl-C stops it earlier.

## Investigate

1. **PREDICTED evidence** — Compare child-span duration with application self time. Look for the same dependency across unrelated callers.
2. **Dynatrace in an instrumented environment** — Distributed Tracing → slow parent request → outgoing calls. Count attempts and inspect deadlines, fan-out and overlap. Compare dependency response times with the parent.
3. **Challenge the hypothesis** — Parallel spans overlap. Summing them can exceed wall-clock duration.
4. **Mitigation to assess** — Disable optional quotes or serve a clearly marked fallback. Keep mandatory checks intact.
5. **Recovery criteria** — End-to-end latency drops and quote accuracy remains acceptable.


The lab performs a controlled comparison, not a production repair. In [Scenario.java](https://github.com/anandraoS/senior-architect/blob/codex/incident-21-downstream-latency/production-scenarios/21-downstream-latency/Scenario.java), inspect the `bad` path and the control path. In IntelliJ, set a breakpoint in `exercise` to compare them. Pausing changes the timing.

## Debrief

From the repository root, inspect the recorded samples.

```bash
tail -n 12 production-scenarios/.run/21-downstream-latency/samples.tsv
awk -F '\t' '$2=="incident" && ++n<=8' production-scenarios/.run/21-downstream-latency/samples.tsv
```

Record the first abnormal signal, the evidence that rules out the alternative above, the owner of the proposed intervention, when you would reverse it and how you would confirm the customer is unblocked. Leave measurements blank until the local run.
