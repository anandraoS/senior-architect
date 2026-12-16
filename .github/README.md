# 03 · Worker repeatedly exits and restarts

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-03-restart-loop/production-scenarios/03-restart-loop/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-03-restart-loop/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-03-restart-loop/production-scenarios/MONITORING.md)

**Customer report** — A new release keeps losing its background worker.

**Incident lead** — Engage the platform on-call and release owner. Establish the affected customer percentage, business operation and onset time. Ask for a healthy comparison before authorizing a change.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 3
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce on your Mac

This exercise uses a bounded local workload. Production services, credentials and monitoring agents are unnecessary.

Run these commands from the existing repository with a clean working tree. Skip the first two lines if you are already on the index branch with all projects available.

```bash
git fetch origin
git switch codex/incident-03-restart-loop
bash production-scenarios/run.sh 03
```

Open [the incident dashboard](http://127.0.0.1:20990). Watch PID or readiness state, failure reason and launch history. The runner switches from baseline to incident at about 8 seconds, removes the fault after another 35 seconds and observes recovery for 12 seconds. It leaves the board open for five minutes. Ctrl-C stops it earlier.

## Investigate

1. **PREDICTED evidence** — Track child PIDs, last termination code and restart count. Compare the first failure with rollout time. This lab launches a real child JVM, not a Kubernetes pod.
2. **Dynatrace in an instrumented environment** — Kubernetes → workload → unhealthy pod → events and previous termination. Compare desired, available and ready capacity. Check the recent deployment and process log.
3. **Challenge the hypothesis** — A changed PID after a planned deployment is expected. Exit 23 here is an application exit, not an OOM kill.
4. **Mitigation to assess** — Pause rollout and restore the last working startup configuration. Suppress rapid restart loops with backoff.
5. **Recovery criteria** — Restart count stops rising and the same worker completes several jobs.


The lab performs a controlled comparison, not a production repair. In [Scenario.java](https://github.com/anandraoS/senior-architect/blob/codex/incident-03-restart-loop/production-scenarios/03-restart-loop/Scenario.java), inspect the `bad` path and the control path. In IntelliJ, set a breakpoint in `exercise` to compare them. Pausing changes the timing.

## Debrief

From the repository root, inspect the recorded samples.

```bash
tail -n 12 production-scenarios/.run/03-restart-loop/samples.tsv
awk -F '\t' '$2=="incident" && ++n<=8' production-scenarios/.run/03-restart-loop/samples.tsv
```

Record the first abnormal signal, the evidence that rules out the alternative above, the owner of the proposed intervention, when you would reverse it and how you would confirm the customer is unblocked. Leave measurements blank until the local run.
