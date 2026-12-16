# 10 · One tenant monopolizes compute

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-10-hot-tenant/production-scenarios/10-hot-tenant/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-10-hot-tenant/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-10-hot-tenant/production-scenarios/MONITORING.md)

**Customer report** — A small customer cohort reports severe latency on an otherwise fast endpoint.

**Incident lead** — Engage the java performance lead. Establish the affected customer percentage, business operation and onset time. Ask for a healthy comparison before authorizing a change.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 10
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce on your Mac

This exercise uses a bounded local workload. Production services, credentials and monitoring agents are unnecessary.

Run these commands from the existing repository with a clean working tree. Skip the first two lines if you are already on the index branch with all projects available.

```bash
git fetch origin
git switch codex/incident-10-hot-tenant
bash production-scenarios/run.sh 10
```

Open [the incident dashboard](http://127.0.0.1:20990). Watch CPU percentage, probe duration and the operation label. The runner switches from baseline to incident at about 8 seconds, removes the fault after another 35 seconds and observes recovery for 12 seconds. It leaves the board open for five minutes. Ctrl-C stops it earlier.

## Investigate

1. **PREDICTED evidence** — Split traces by a bounded cohort tag and compare per-request CPU. Find the export operation behind the long tail.
2. **Dynatrace in an instrumented environment** — Profiling → CPU samples for the affected process. Compare the busiest stacks with a healthy cohort and check container throttling.
3. **Challenge the hypothesis** — A global median hides a minority of expensive requests.
4. **Mitigation to assess** — Put exports on a separate bounded queue and enforce fair tenant limits.
5. **Recovery criteria** — Check p99 separately for normal and high-volume customers.


The lab performs a controlled comparison, not a production repair. In [Scenario.java](https://github.com/anandraoS/senior-architect/blob/codex/incident-10-hot-tenant/production-scenarios/10-hot-tenant/Scenario.java), inspect the `bad` path and the control path. In IntelliJ, set a breakpoint in `exercise` to compare them. Pausing changes the timing.

## Debrief

From the repository root, inspect the recorded samples.

```bash
tail -n 12 production-scenarios/.run/10-hot-tenant/samples.tsv
awk -F '\t' '$2=="incident" && ++n<=8' production-scenarios/.run/10-hot-tenant/samples.tsv
```

Record the first abnormal signal, the evidence that rules out the alternative above, the owner of the proposed intervention, when you would reverse it and how you would confirm the customer is unblocked. Leave measurements blank until the local run.
