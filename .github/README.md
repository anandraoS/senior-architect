# 34 · A rolling release breaks older clients

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-34-contract-drift/production-scenarios/34-contract-drift/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-34-contract-drift/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-34-contract-drift/production-scenarios/MONITORING.md)

**Customer report** — Some clients fail only when routed to a new instance.

**Incident lead** — Engage the release manager and service owner. Establish the affected customer percentage, business operation and onset time. Ask for a healthy comparison before authorizing a change.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 34
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce on your Mac

This exercise uses a bounded local workload. Production services, credentials and monitoring agents are unnecessary.

Run these commands from the existing repository with a clean working tree. Skip the first two lines if you are already on the index branch with all projects available.

```bash
git fetch origin
git switch codex/incident-34-contract-drift
bash production-scenarios/run.sh 34
```

Open [the incident dashboard](http://127.0.0.1:20990). Watch the affected version or replica, response code and control cohort. The runner switches from baseline to incident at about 8 seconds, removes the fault after another 35 seconds and observes recovery for 12 seconds. It leaves the board open for five minutes. Ctrl-C stops it earlier.

## Investigate

1. **PREDICTED evidence** — Compare failures by client version and release. Inspect field presence and contract-test results without copying customer payloads.
2. **Dynatrace in an instrumented environment** — Services → failing requests grouped by version or instance. Match errors with rollout events, contract checks and node time. Compare an unaffected replica.
3. **Challenge the hypothesis** — Healthy readiness checks do not prove payload compatibility.
4. **Mitigation to assess** — Roll back incompatible producers or restore old and new fields during migration.
5. **Recovery criteria** — Old and new contract probes both pass against every revision.


The lab performs a controlled comparison, not a production repair. In [Scenario.java](https://github.com/anandraoS/senior-architect/blob/codex/incident-34-contract-drift/production-scenarios/34-contract-drift/Scenario.java), inspect the `bad` path and the control path. In IntelliJ, set a breakpoint in `exercise` to compare them. Pausing changes the timing.

## Debrief

From the repository root, inspect the recorded samples.

```bash
tail -n 12 production-scenarios/.run/34-contract-drift/samples.tsv
awk -F '\t' '$2=="incident" && ++n<=8' production-scenarios/.run/34-contract-drift/samples.tsv
```

Record the first abnormal signal, the evidence that rules out the alternative above, the owner of the proposed intervention, when you would reverse it and how you would confirm the customer is unblocked. Leave measurements blank until the local run.
