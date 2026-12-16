# 28 · Peer resets a TCP connection

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-28-connection-reset/production-scenarios/28-connection-reset/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-28-connection-reset/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-28-connection-reset/production-scenarios/MONITORING.md)

**Customer report** — Some calls fail before the service returns any HTTP response.

**Incident lead** — Engage the gateway or client platform owner. Establish the affected customer percentage, business operation and onset time. Ask for a healthy comparison before authorizing a change.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 28
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce on your Mac

This exercise uses a bounded local workload. Production services, credentials and monitoring agents are unnecessary.

Run these commands from the existing repository with a clean working tree. Skip the first two lines if you are already on the index branch with all projects available.

```bash
git fetch origin
git switch codex/incident-28-connection-reset
bash production-scenarios/run.sh 28
```

Open [the incident dashboard](http://127.0.0.1:20990). Watch the status, transport evidence and request duration. The runner switches from baseline to incident at about 8 seconds, removes the fault after another 35 seconds and observes recovery for 12 seconds. It leaves the board open for five minutes. Ctrl-C stops it earlier.

## Investigate

1. **PREDICTED evidence** — Compare connection failures with HTTP errors and look for a peer restart or idle-timeout mismatch. The lab resets a real loopback TCP connection.
2. **Dynatrace in an instrumented environment** — Inspect a real-user network waterfall alongside gateway timing and the matching service trace. Split by region, response size and client version.
3. **Challenge the hypothesis** — An upstream reset is different from a valid HTTP 500.
4. **Mitigation to assess** — Align idle lifetimes and reconnect stale sockets. Replay only operations known to be safe.
5. **Recovery criteria** — New and reused connections succeed through several idle intervals.


The lab performs a controlled comparison, not a production repair. In [Scenario.java](https://github.com/anandraoS/senior-architect/blob/codex/incident-28-connection-reset/production-scenarios/28-connection-reset/Scenario.java), inspect the `bad` path and the control path. In IntelliJ, set a breakpoint in `exercise` to compare them. Pausing changes the timing.

## Debrief

From the repository root, inspect the recorded samples.

```bash
tail -n 12 production-scenarios/.run/28-connection-reset/samples.tsv
awk -F '\t' '$2=="incident" && ++n<=8' production-scenarios/.run/28-connection-reset/samples.tsv
```

Record the first abnormal signal, the evidence that rules out the alternative above, the owner of the proposed intervention, when you would reverse it and how you would confirm the customer is unblocked. Leave measurements blank until the local run.
