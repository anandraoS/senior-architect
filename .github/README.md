# 38 · File count limit reached

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-38-inode-pressure/production-scenarios/38-inode-pressure/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-38-inode-pressure/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-38-inode-pressure/production-scenarios/MONITORING.md)

**Customer report** — New uploads fail despite plenty of free disk space.

**Manager decision** — Why might buying additional storage fail to help immediately? Name the affected cohort, incident owner and next update time. Identify one observation that would rule out your leading hypothesis.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 38
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce locally

With Java 21 and Bash, run from a clean checkout. Skip the first two lines on the index branch.

```bash
git fetch origin
git switch codex/incident-38-inode-pressure
bash production-scenarios/run.sh 38
```

Open [the incident board](http://127.0.0.1:20990). Compare the operation evidence across 8 seconds of baseline, 35 seconds of incident and 12 seconds of recovery. Ctrl-C stops the board. In IntelliJ, inspect `exercise` with `bad` true and false. This bounded Java model uses fictional inputs. The runner automatically restores the control path. Real infrastructure is unchanged.

<details>
<summary>Reveal investigation and recovery guide</summary>

## Investigate

1. **PREDICTED evidence to investigate** — Compare free inodes with free bytes and file creation rate. The model floods a directory quota with tiny entries.
2. **Dynatrace with production instrumentation** — Infrastructure → affected host or Kubernetes workload → compare resource charts and events with a healthy peer. Use the same incident window and inspect the specific signals above. The local model does not send telemetry.
3. **Mitigation to evaluate** — Stop the file producer and compact expired fragments under retention policy.
4. **Recovery criteria** — File creation succeeds with inode headroom and unchanged usable bytes.

## Debrief

Why might buying additional storage fail to help immediately? State a rollback trigger, the evidence you would preserve and a prevention action with an owner. Separate what the model demonstrates from the production checks you still need.

</details>
