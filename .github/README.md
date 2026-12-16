# 51 · Inventory oversold under concurrency

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-51-double-booking/production-scenarios/51-double-booking/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-51-double-booking/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-51-double-booking/production-scenarios/MONITORING.md)

**Customer report** — Two customers receive confirmation for the final item.

**Manager decision** — How would you compensate a customer after both confirmations went out? Name the affected cohort, incident owner and next update time. Identify one observation that would rule out your leading hypothesis.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 51
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce locally

With Java 21 and Bash, run from a clean checkout. Skip the first two lines on the index branch.

```bash
git fetch origin
git switch codex/incident-51-double-booking
bash production-scenarios/run.sh 51
```

Open [the incident board](http://127.0.0.1:20990). Compare the operation evidence across 8 seconds of baseline, 35 seconds of incident and 12 seconds of recovery. Ctrl-C stops the board. In IntelliJ, inspect `exercise` with `bad` true and false. This bounded Java model uses fictional inputs. The runner automatically restores the control path. Real infrastructure is unchanged.

<details>
<summary>Reveal investigation and recovery guide</summary>

## Investigate

1. **PREDICTED evidence to investigate** — Compare reservation counts with available units and check whether validation and reservation are atomic.
2. **Dynatrace with production instrumentation** — Distributed traces → database calls. Compare read and write destinations, then reconcile affected IDs against the authoritative ledger. Use the same incident window and inspect the specific signals above. The local model does not send telemetry.
3. **Mitigation to evaluate** — Stop overselling, reconcile affected customers and enforce conditional reservation in the authoritative store.
4. **Recovery criteria** — Exactly one customer succeeds and inventory never becomes negative.

## Debrief

How would you compensate a customer after both confirmations went out? State a rollback trigger, the evidence you would preserve and a prevention action with an owner. Separate what the model demonstrates from the production checks you still need.

</details>
