# 17 · Blocked database transaction

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-17-db-lock/production-scenarios/17-db-lock/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-17-db-lock/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-17-db-lock/production-scenarios/MONITORING.md)

**Customer report** — Only operations touching one resource exceed the deadline.

**Incident lead** — Engage the database on-call and application owner. Establish the affected customer percentage, business operation and onset time. Ask for a healthy comparison before authorizing a change.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 17
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce on your Mac

Start Docker Desktop and the existing shared Week 02 database. Use the repository root, including the same ignored .run credentials used to initialize this database. Never point this lab at a production system.

Run these commands from the existing repository with a clean working tree. Skip the first two lines if you are already on the index branch with all projects available.

```bash
git fetch origin
git switch codex/incident-17-db-lock
bash week-02/scripts/db-up.sh
bash production-scenarios/run.sh 17
```

Open [the incident dashboard](http://127.0.0.1:20990). Watch the SQL or pool evidence and duration. Capture a fast control using the same operation. The runner switches from baseline to incident at about 8 seconds, removes the fault after another 35 seconds and observes recovery for 12 seconds. It leaves the board open for five minutes. Ctrl-C stops it earlier.

## Investigate

1. **PREDICTED evidence** — Use pg_blocking_pids to match waiting and blocking sessions. This exercise holds a transaction-scoped advisory lock, not a customer row.
2. **Dynatrace in an instrumented environment** — Services → endpoint → distributed trace → database calls. Compare total SQL duration, number of calls, acquisition delay and wait events in the same window.
3. **Challenge the hypothesis** — A statement can spend most of its life waiting with low database CPU.
4. **Mitigation to assess** — Shorten transaction boundaries. Coordinate with the transaction owner before cancellation and check for partial effects.
5. **Recovery criteria** — The blocking chain disappears and the affected resource can be updated.


The lab performs a controlled comparison, not a production repair. In [Scenario.java](https://github.com/anandraoS/senior-architect/blob/codex/incident-17-db-lock/production-scenarios/17-db-lock/Scenario.java), inspect the `bad` path and the control path. In IntelliJ, set a breakpoint in `exercise` to compare them. Pausing changes the timing.

## Debrief

From the repository root, inspect the recorded samples.

```bash
tail -n 12 production-scenarios/.run/17-db-lock/samples.tsv
awk -F '\t' '$2=="incident" && ++n<=8' production-scenarios/.run/17-db-lock/samples.tsv
```

Record the first abnormal signal, the evidence that rules out the alternative above, the owner of the proposed intervention, when you would reverse it and how you would confirm the customer is unblocked. Leave measurements blank until the local run.
