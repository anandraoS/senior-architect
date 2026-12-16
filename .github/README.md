# 65 · Sampling hides failed requests

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-65-trace-bias/production-scenarios/65-trace-bias/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-65-trace-bias/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-65-trace-bias/production-scenarios/MONITORING.md)

**Customer report** — Support sees failures that never appear in trace search.

**Manager decision** — Which source can estimate customer impact independently? Name the affected cohort, incident owner and next update time. Identify one observation that would rule out your leading hypothesis.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 65
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce locally

With Java 21 and Bash, run from a clean checkout. Skip the first two lines on the index branch.

```bash
git fetch origin
git switch codex/incident-65-trace-bias
bash production-scenarios/run.sh 65
```

Open [the incident board](http://127.0.0.1:20990). Compare the operation evidence across 8 seconds of baseline, 35 seconds of incident and 12 seconds of recovery. Ctrl-C stops the board. In IntelliJ, inspect `exercise` with `bad` true and false. This bounded Java model uses fictional inputs. The runner automatically restores the control path. Real infrastructure is unchanged.

<details>
<summary>Reveal investigation and recovery guide</summary>

## Investigate

1. **PREDICTED evidence to investigate** — Compare ingress error counters with retained trace counts by status. Check sampling decisions and exporter drops.
2. **Dynatrace with production instrumentation** — Compare service counters and collected traces with independent gateway logs. Inspect telemetry pipeline health for missing data. Use the same incident window and inspect the specific signals above. The local model does not send telemetry.
3. **Mitigation to evaluate** — Retain error traces within a bounded budget and preserve independent request counters.
4. **Recovery criteria** — Known failures appear in trace search and unsampled counters still show the true rate.

## Debrief

Which source can estimate customer impact independently? State a rollback trigger, the evidence you would preserve and a prevention action with an owner. Separate what the model demonstrates from the production checks you still need.

</details>
