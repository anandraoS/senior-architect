# 32 · A retry applies the same event twice

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-32-duplicate-delivery/production-scenarios/32-duplicate-delivery/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-32-duplicate-delivery/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-32-duplicate-delivery/production-scenarios/MONITORING.md)

**Customer report** — A customer reports a double debit despite successful HTTP responses.

**Incident lead** — Engage the event platform and domain owners. Establish the affected customer percentage, business operation and onset time. Ask for a healthy comparison before authorizing a change.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 32
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce on your Mac

This exercise uses a bounded local workload. Production services, credentials and monitoring agents are unnecessary.

Run these commands from the existing repository with a clean working tree. Skip the first two lines if you are already on the index branch with all projects available.

```bash
git fetch origin
git switch codex/incident-32-duplicate-delivery
bash production-scenarios/run.sh 32
```

Open [the incident dashboard](http://127.0.0.1:20990). Watch the lag, processing result or business invariant even if the status is 200. The runner switches from baseline to incident at about 8 seconds, removes the fault after another 35 seconds and observes recovery for 12 seconds. It leaves the board open for five minutes. Ctrl-C stops it earlier.

## Investigate

1. **PREDICTED evidence** — Compare the business operation ID, event ID and ledger entries. Reproduce a delivery after a commit acknowledgement is lost.
2. **Dynatrace in an instrumented environment** — Compare partition end offsets, group commits, retries and consumer traces. Use event IDs or entity versions to check effects in the authoritative store.
3. **Challenge the hypothesis** — A different transport message ID may still represent the same payment.
4. **Mitigation to assess** — Pause affected writes, reconcile conflicting balances and enforce transactional uniqueness on the operation key.
5. **Recovery criteria** — Two deliveries produce a single debit. Review existing duplicates separately.


The lab performs a controlled comparison, not a production repair. In [Scenario.java](https://github.com/anandraoS/senior-architect/blob/codex/incident-32-duplicate-delivery/production-scenarios/32-duplicate-delivery/Scenario.java), inspect the `bad` path and the control path. In IntelliJ, set a breakpoint in `exercise` to compare them. Pausing changes the timing.

## Debrief

From the repository root, inspect the recorded samples.

```bash
tail -n 12 production-scenarios/.run/32-duplicate-delivery/samples.tsv
awk -F '\t' '$2=="incident" && ++n<=8' production-scenarios/.run/32-duplicate-delivery/samples.tsv
```

Record the first abnormal signal, the evidence that rules out the alternative above, the owner of the proposed intervention, when you would reverse it and how you would confirm the customer is unblocked. Leave measurements blank until the local run.
