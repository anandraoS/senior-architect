# 69 · Restore point misses the data loss objective

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-69-backup-age/production-scenarios/69-backup-age/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-69-backup-age/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-69-backup-age/production-scenarios/MONITORING.md)

**Customer report** — Recovered balances omit recent transactions.

**Manager decision** — Who accepts any residual data loss? Name the affected cohort, incident owner and next update time. Identify one observation that would rule out your leading hypothesis.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 69
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce locally

With Java 21 and Bash, run from a clean checkout. Skip the first two lines on the index branch.

```bash
git fetch origin
git switch codex/incident-69-backup-age
bash production-scenarios/run.sh 69
```

Open [the incident board](http://127.0.0.1:20990). Compare the operation evidence across 8 seconds of baseline, 35 seconds of incident and 12 seconds of recovery. Ctrl-C stops the board. In IntelliJ, inspect `exercise` with `bad` true and false. This bounded Java model uses fictional inputs. The runner automatically restores the control path. Real infrastructure is unchanged.

<details>
<summary>Reveal investigation and recovery guide</summary>

## Investigate

1. **PREDICTED evidence to investigate** — Compare the latest verified recoverable transaction time with the failure time and the five-minute RPO.
2. **Dynatrace with production instrumentation** — Correlate service availability and deployment events with the recovery timeline. Validate business outcomes independently of infrastructure health. Use the same incident window and inspect the specific signals above. The local model does not send telemetry.
3. **Mitigation to evaluate** — Hold writes while replaying available journal entries in an isolated restore. Reconcile gaps before cutover.
4. **Recovery criteria** — The verified gap is at most five minutes and all financial discrepancies are resolved.

## Debrief

Who accepts any residual data loss? State a rollback trigger, the evidence you would preserve and a prevention action with an owner. Separate what the model demonstrates from the production checks you still need.

</details>
