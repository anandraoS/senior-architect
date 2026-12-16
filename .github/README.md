# 23 · Circuit opens and callers fail fast

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-23-circuit-breaker/production-scenarios/23-circuit-breaker/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-23-circuit-breaker/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-23-circuit-breaker/production-scenarios/MONITORING.md)

**Customer report** — Response times suddenly look better while errors rise.

**Incident lead** — Engage the caller and downstream service owners. Establish the affected customer percentage, business operation and onset time. Ask for a healthy comparison before authorizing a change.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 23
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce on your Mac

This exercise uses a bounded local workload. Production services, credentials and monitoring agents are unnecessary.

Run these commands from the existing repository with a clean working tree. Skip the first two lines if you are already on the index branch with all projects available.

```bash
git fetch origin
git switch codex/incident-23-circuit-breaker
bash production-scenarios/run.sh 23
```

Open [the incident dashboard](http://127.0.0.1:20990). Watch attempts or child timing, success rate and total duration. The runner switches from baseline to incident at about 8 seconds, removes the fault after another 35 seconds and observes recovery for 12 seconds. It leaves the board open for five minutes. Ctrl-C stops it earlier.

## Investigate

1. **PREDICTED evidence** — Find the sequence of slow failures followed by immediate rejections. Compare breaker state with outbound call volume.
2. **Dynatrace in an instrumented environment** — Distributed Tracing → slow parent request → outgoing calls. Count attempts and inspect deadlines, fan-out and overlap. Compare dependency response times with the parent.
3. **Challenge the hypothesis** — A fast error lowers mean latency without helping customers.
4. **Mitigation to assess** — Restore dependency health, allow bounded half-open probes, then ramp traffic gradually.
5. **Recovery criteria** — Successful probes close the breaker and genuine business success recovers.


The lab performs a controlled comparison, not a production repair. In [Scenario.java](https://github.com/anandraoS/senior-architect/blob/codex/incident-23-circuit-breaker/production-scenarios/23-circuit-breaker/Scenario.java), inspect the `bad` path and the control path. In IntelliJ, set a breakpoint in `exercise` to compare them. Pausing changes the timing.

## Debrief

From the repository root, inspect the recorded samples.

```bash
tail -n 12 production-scenarios/.run/23-circuit-breaker/samples.tsv
awk -F '\t' '$2=="incident" && ++n<=8' production-scenarios/.run/23-circuit-breaker/samples.tsv
```

Record the first abnormal signal, the evidence that rules out the alternative above, the owner of the proposed intervention, when you would reverse it and how you would confirm the customer is unblocked. Leave measurements blank until the local run.
