# 55 · Old writer meets a new mandatory column

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-55-schema-migration/production-scenarios/55-schema-migration/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-55-schema-migration/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-55-schema-migration/production-scenarios/MONITORING.md)

**Customer report** — Only older workers fail to save records after a database release.

**Manager decision** — Can you reverse the change without discarding new data? Name the affected cohort, incident owner and next update time. Identify one observation that would rule out your leading hypothesis.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 55
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce locally

With Java 21 and Bash, run from a clean checkout. Skip the first two lines on the index branch.

```bash
git fetch origin
git switch codex/incident-55-schema-migration
bash production-scenarios/run.sh 55
```

Open [the incident board](http://127.0.0.1:20990). Compare the operation evidence across 8 seconds of baseline, 35 seconds of incident and 12 seconds of recovery. Ctrl-C stops the board. In IntelliJ, inspect `exercise` with `bad` true and false. This bounded Java model uses fictional inputs. The runner automatically restores the control path. Real infrastructure is unchanged.

<details>
<summary>Reveal investigation and recovery guide</summary>

## Investigate

1. **PREDICTED evidence to investigate** — Split write errors by writer version and compare column requirements with rollout order. Check migration history.
2. **Dynatrace with production instrumentation** — Distributed traces → database calls. Compare read and write destinations, then reconcile affected IDs against the authoritative ledger. Use the same incident window and inspect the specific signals above. The local model does not send telemetry.
3. **Mitigation to evaluate** — Restore backward compatibility using a reviewed default or phased migration. Backfill before enforcing mandatory fields.
4. **Recovery criteria** — Both writer versions succeed and stored rows meet the new invariant.

## Debrief

Can you reverse the change without discarding new data? State a rollback trigger, the evidence you would preserve and a prevention action with an owner. Separate what the model demonstrates from the production checks you still need.

</details>
