# 61 · A scheduled local time disappears

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-61-dst-gap/production-scenarios/61-dst-gap/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-61-dst-gap/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-61-dst-gap/production-scenarios/MONITORING.md)

**Customer report** — One region misses its March settlement run.

**Manager decision** — Who approves the processing date when the clock jumps? Name the affected cohort, incident owner and next update time. Identify one observation that would rule out your leading hypothesis.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 61
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce locally

With Java 21 and Bash, run from a clean checkout. Skip the first two lines on the index branch.

```bash
git fetch origin
git switch codex/incident-61-dst-gap
bash production-scenarios/run.sh 61
```

Open [the incident board](http://127.0.0.1:20990). Compare the operation evidence across 8 seconds of baseline, 35 seconds of incident and 12 seconds of recovery. Ctrl-C stops the board. In IntelliJ, inspect `exercise` with `bad` true and false. This bounded Java model uses fictional inputs. The runner automatically restores the control path. Real infrastructure is unchanged.

<details>
<summary>Reveal investigation and recovery guide</summary>

## Investigate

1. **PREDICTED evidence to investigate** — Compare the expected business date with scheduler logs and valid offsets for 02:30 in New York on March 8, 2026.
2. **Dynatrace with production instrumentation** — Logs → filter by job and business date. Compare execution times and worker IDs across replicas. Use the same incident window and inspect the specific signals above. The local model does not send telemetry.
3. **Mitigation to evaluate** — Apply the agreed next-valid-time policy and backfill by unique business date.
4. **Recovery criteria** — Exactly one settlement exists for the missing date and adjacent dates.

## Debrief

Who approves the processing date when the clock jumps? State a rollback trigger, the evidence you would preserve and a prevention action with an owner. Separate what the model demonstrates from the production checks you still need.

</details>
