# 20 · Database work exceeds its deadline

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-20-statement-timeout/production-scenarios/20-statement-timeout/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-20-statement-timeout/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-20-statement-timeout/production-scenarios/MONITORING.md)

**Customer report** — A report fails at a repeatable duration with a query cancellation.

**Incident lead** — Engage the database on-call and application owner. Establish the affected customer percentage, business operation and onset time. Ask for a healthy comparison before authorizing a change.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 20
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce on your Mac

Start Docker Desktop and the existing shared Week 02 database. Use the repository root, including the same ignored .run credentials used to initialize this database. Never point this lab at a production system.

Run these commands from the existing repository with a clean working tree. Skip the first two lines if you are already on the index branch with all projects available.

```bash
git fetch origin
git switch codex/incident-20-statement-timeout
bash week-02/scripts/db-up.sh
bash production-scenarios/run.sh 20
```

Open [the incident dashboard](http://127.0.0.1:20990). Watch the SQL or pool evidence and duration. Capture a fast control using the same operation. The runner switches from baseline to incident at about 8 seconds, removes the fault after another 35 seconds and observes recovery for 12 seconds. It leaves the board open for five minutes. Ctrl-C stops it earlier.

## Investigate

1. **PREDICTED evidence** — Compare SQLState 57014 with server statement timeout and upstream deadlines. Check the first cancellation before blaming network errors.
2. **Dynatrace in an instrumented environment** — Services → endpoint → distributed trace → database calls. Compare total SQL duration, number of calls, acquisition delay and wait events in the same window.
3. **Challenge the hypothesis** — Increasing every timeout can make pool saturation worse.
4. **Mitigation to assess** — Reduce the report range or move it to an asynchronous job. Keep database deadlines shorter than the end-to-end budget.
5. **Recovery criteria** — Small requests finish before the timeout and cancelled work no longer holds connections.


The lab performs a controlled comparison, not a production repair. In [Scenario.java](https://github.com/anandraoS/senior-architect/blob/codex/incident-20-statement-timeout/production-scenarios/20-statement-timeout/Scenario.java), inspect the `bad` path and the control path. In IntelliJ, set a breakpoint in `exercise` to compare them. Pausing changes the timing.

## Debrief

From the repository root, inspect the recorded samples.

```bash
tail -n 12 production-scenarios/.run/20-statement-timeout/samples.tsv
awk -F '\t' '$2=="incident" && ++n<=8' production-scenarios/.run/20-statement-timeout/samples.tsv
```

Record the first abnormal signal, the evidence that rules out the alternative above, the owner of the proposed intervention, when you would reverse it and how you would confirm the customer is unblocked. Leave measurements blank until the local run.
