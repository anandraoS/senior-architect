# 25 · Cache evictions cause repeated slow reads

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-25-cache-thrash/production-scenarios/25-cache-thrash/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-25-cache-thrash/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-25-cache-thrash/production-scenarios/MONITORING.md)

**Customer report** — The same catalogue pages reload on every visit.

**Incident lead** — Engage the cache platform and application owners. Establish the affected customer percentage, business operation and onset time. Ask for a healthy comparison before authorizing a change.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 25
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce on your Mac

This exercise uses a bounded local workload. Production services, credentials and monitoring agents are unnecessary.

Run these commands from the existing repository with a clean working tree. Skip the first two lines if you are already on the index branch with all projects available.

```bash
git fetch origin
git switch codex/incident-25-cache-thrash
bash production-scenarios/run.sh 25
```

Open [the incident dashboard](http://127.0.0.1:20990). Watch the number of misses or origin calls per probe and incident latency. The runner switches from baseline to incident at about 8 seconds, removes the fault after another 35 seconds and observes recovery for 12 seconds. It leaves the board open for five minutes. Ctrl-C stops it earlier.

## Investigate

1. **PREDICTED evidence** — Compare working-set size with capacity and count evictions alongside origin calls.
2. **Dynatrace in an instrumented environment** — Compare hit ratio, evictions and origin calls with slow traces for one bounded key category. Correlate TTL boundaries with database demand.
3. **Challenge the hypothesis** — A cold cache after deployment is temporary. Capacity thrash repeats.
4. **Mitigation to assess** — Right-size the cache within heap limits or reduce the cached working set. Watch memory after the change.
5. **Recovery criteria** — Hit rate returns and GC pressure remains acceptable.


The lab performs a controlled comparison, not a production repair. In [Scenario.java](https://github.com/anandraoS/senior-architect/blob/codex/incident-25-cache-thrash/production-scenarios/25-cache-thrash/Scenario.java), inspect the `bad` path and the control path. In IntelliJ, set a breakpoint in `exercise` to compare them. Pausing changes the timing.

## Debrief

From the repository root, inspect the recorded samples.

```bash
tail -n 12 production-scenarios/.run/25-cache-thrash/samples.tsv
awk -F '\t' '$2=="incident" && ++n<=8' production-scenarios/.run/25-cache-thrash/samples.tsv
```

Record the first abnormal signal, the evidence that rules out the alternative above, the owner of the proposed intervention, when you would reverse it and how you would confirm the customer is unblocked. Leave measurements blank until the local run.
