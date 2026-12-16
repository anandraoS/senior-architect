# 70 · Restore throughput misses the recovery deadline

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-70-restore-deadline/production-scenarios/70-restore-deadline/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-70-restore-deadline/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-70-restore-deadline/production-scenarios/MONITORING.md)

**Customer report** — A regional restore is progressing but customers still cannot log in.

**Manager decision** — At what point must the team switch recovery paths? Name the affected cohort, incident owner and next update time. Identify one observation that would rule out your leading hypothesis.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 70
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce locally

With Java 21 and Bash, run from a clean checkout. Skip the first two lines on the index branch.

```bash
git fetch origin
git switch codex/incident-70-restore-deadline
bash production-scenarios/run.sh 70
```

Open [the incident board](http://127.0.0.1:20990). Compare the operation evidence across 8 seconds of baseline, 35 seconds of incident and 12 seconds of recovery. Ctrl-C stops the board. In IntelliJ, inspect `exercise` with `bad` true and false. This bounded Java model uses fictional inputs. The runner automatically restores the control path. Real infrastructure is unchanged.

<details>
<summary>Reveal investigation and recovery guide</summary>

## Investigate

1. **PREDICTED evidence to investigate** — Estimate remaining transfer time from sustained throughput and include validation and routing time in the RTO.
2. **Dynatrace with production instrumentation** — Correlate service availability and deployment events with the recovery timeline. Validate business outcomes independently of infrastructure health. Use the same incident window and inspect the specific signals above. The local model does not send telemetry.
3. **Mitigation to evaluate** — Use a verified warm copy or provision additional restore capacity. Keep integrity checks.
4. **Recovery criteria** — A timed rehearsal including validation and routing finishes within 60 minutes.

## Debrief

At what point must the team switch recovery paths? State a rollback trigger, the evidence you would preserve and a prevention action with an owner. Separate what the model demonstrates from the production checks you still need.

</details>
