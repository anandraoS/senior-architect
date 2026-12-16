# 27 · Sequential calls exhaust the request budget

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-27-deadline-budget/production-scenarios/27-deadline-budget/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-27-deadline-budget/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-27-deadline-budget/production-scenarios/MONITORING.md)

**Customer report** — Every dependency meets its individual target but checkout still times out.

**Incident lead** — Engage the caller and downstream service owners. Establish the affected customer percentage, business operation and onset time. Ask for a healthy comparison before authorizing a change.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 27
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce on your Mac

This exercise uses a bounded local workload. Production services, credentials and monitoring agents are unnecessary.

Run these commands from the existing repository with a clean working tree. Skip the first two lines if you are already on the index branch with all projects available.

```bash
git fetch origin
git switch codex/incident-27-deadline-budget
bash production-scenarios/run.sh 27
```

Open [the incident dashboard](http://127.0.0.1:20990). Watch attempts or child timing, success rate and total duration. The runner switches from baseline to incident at about 8 seconds, removes the fault after another 35 seconds and observes recovery for 12 seconds. It leaves the board open for five minutes. Ctrl-C stops it earlier.

## Investigate

1. **PREDICTED evidence** — Reconstruct the critical path and compare each child span with remaining parent time. The tasks in this lab are independent.
2. **Dynatrace in an instrumented environment** — Distributed Tracing → slow parent request → outgoing calls. Count attempts and inspect deadlines, fan-out and overlap. Compare dependency response times with the parent.
3. **Challenge the hypothesis** — Separate downstream timeouts do not guarantee a bounded end-to-end time.
4. **Mitigation to assess** — Propagate one deadline and parallelize only independent work with bounded concurrency.
5. **Recovery criteria** — Total completion fits the budget with consistent results from both steps.


The lab performs a controlled comparison, not a production repair. In [Scenario.java](https://github.com/anandraoS/senior-architect/blob/codex/incident-27-deadline-budget/production-scenarios/27-deadline-budget/Scenario.java), inspect the `bad` path and the control path. In IntelliJ, set a breakpoint in `exercise` to compare them. Pausing changes the timing.

## Debrief

From the repository root, inspect the recorded samples.

```bash
tail -n 12 production-scenarios/.run/27-deadline-budget/samples.tsv
awk -F '\t' '$2=="incident" && ++n<=8' production-scenarios/.run/27-deadline-budget/samples.tsv
```

Record the first abnormal signal, the evidence that rules out the alternative above, the owner of the proposed intervention, when you would reverse it and how you would confirm the customer is unblocked. Leave measurements blank until the local run.
