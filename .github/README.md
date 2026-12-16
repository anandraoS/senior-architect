# 16 · Database pool acquisition timeout

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-16-connection-pool/production-scenarios/16-connection-pool/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-16-connection-pool/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-16-connection-pool/production-scenarios/MONITORING.md)

**Customer report** — Requests fail while SQL execution itself stays fast.

**Incident lead** — Engage the database on-call and application owner. Establish the affected customer percentage, business operation and onset time. Ask for a healthy comparison before authorizing a change.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 16
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce on your Mac

This exercise uses a bounded local workload. Production services, credentials and monitoring agents are unnecessary.

Run these commands from the existing repository with a clean working tree. Skip the first two lines if you are already on the index branch with all projects available.

```bash
git fetch origin
git switch codex/incident-16-connection-pool
bash production-scenarios/run.sh 16
```

Open [the incident dashboard](http://127.0.0.1:20990). Watch the SQL or pool evidence and duration. Capture a fast control using the same operation. The runner switches from baseline to incident at about 8 seconds, removes the fault after another 35 seconds and observes recovery for 12 seconds. It leaves the board open for five minutes. Ctrl-C stops it earlier.

## Investigate

1. **PREDICTED evidence** — Compare pending borrowers and acquisition time with database query spans. A two-slot executor models a small pool.
2. **Dynatrace in an instrumented environment** — Services → endpoint → distributed trace → database calls. Compare total SQL duration, number of calls, acquisition delay and wait events in the same window.
3. **Challenge the hypothesis** — Extra pool slots can overwhelm an already saturated database.
4. **Mitigation to assess** — Release connections before remote calls. Limit concurrent work to measured database capacity.
5. **Recovery criteria** — Acquire waits disappear while database CPU and query p95 remain stable.


The lab performs a controlled comparison, not a production repair. In [Scenario.java](https://github.com/anandraoS/senior-architect/blob/codex/incident-16-connection-pool/production-scenarios/16-connection-pool/Scenario.java), inspect the `bad` path and the control path. In IntelliJ, set a breakpoint in `exercise` to compare them. Pausing changes the timing.

## Debrief

From the repository root, inspect the recorded samples.

```bash
tail -n 12 production-scenarios/.run/16-connection-pool/samples.tsv
awk -F '\t' '$2=="incident" && ++n<=8' production-scenarios/.run/16-connection-pool/samples.tsv
```

Record the first abnormal signal, the evidence that rules out the alternative above, the owner of the proposed intervention, when you would reverse it and how you would confirm the customer is unblocked. Leave measurements blank until the local run.
