# 05 · A database call dominates response time

[All incidents](https://github.com/anandraoS/senior-architect/tree/codex/production-scenarios/production-scenarios) · [Implementation](https://github.com/anandraoS/senior-architect/blob/codex/incident-05-slow-sql/production-scenarios/05-slow-sql/Scenario.java) · [Manager checklist](https://github.com/anandraoS/senior-architect/blob/codex/incident-05-slow-sql/production-scenarios/INCIDENT-GUIDE.md) · [Monitoring commands](https://github.com/anandraoS/senior-architect/blob/codex/incident-05-slow-sql/production-scenarios/MONITORING.md)

**Customer report** — The balance API becomes slow for a subset of requests.

**Incident lead** — Engage the database on-call and application owner. Establish the affected customer percentage, business operation and onset time. Ask for a healthy comparison before authorizing a change.

## Run with shared services

From the repository root on this incident branch or the index branch, use Docker Desktop, Python 3.9+ and JDK 21. Start this case with the shared PostgreSQL, Kafka, Kafka UI, exporters, Prometheus and Grafana services.

```bash
./production-scenarios/scenario 5
```

Follow the printed Grafana link. After recovery, use `./production-scenarios/scenario 0` to stop the lab and shared services. This disconnects other projects using those services and preserves data volumes. The manual runner below is an alternative.

## Reproduce on your Mac

Start Docker Desktop and the existing shared Week 02 database. Use the repository root, including the same ignored .run credentials used to initialize this database. Never point this lab at a production system.

Run these commands from the existing repository with a clean working tree. Skip the first two lines if you are already on the index branch with all projects available.

```bash
git fetch origin
git switch codex/incident-05-slow-sql
bash week-02/scripts/db-up.sh
bash production-scenarios/run.sh 05
```

Open [the incident dashboard](http://127.0.0.1:20990). Watch the SQL or pool evidence and duration. Capture a fast control using the same operation. The runner switches from baseline to incident at about 8 seconds, removes the fault after another 35 seconds and observes recovery for 12 seconds. It leaves the board open for five minutes. Ctrl-C stops it earlier.

## Investigate

1. **PREDICTED evidence** — Compare the database span with connection acquisition. Inspect pg_stat_activity for PgSleep in the incident-lab session. This injects SQL wait time, not a missing index.
2. **Dynatrace in an instrumented environment** — Services → endpoint → distributed trace → database calls. Compare total SQL duration, number of calls, acquisition delay and wait events in the same window.
3. **Challenge the hypothesis** — A slow client-side database span can include network and pool wait.
4. **Mitigation to assess** — Stop the expensive path and apply a statement budget within the caller deadline. Investigate the actual plan before adding indexes.
5. **Recovery criteria** — Check database span duration and end-to-end latency together.


The lab performs a controlled comparison, not a production repair. In [Scenario.java](https://github.com/anandraoS/senior-architect/blob/codex/incident-05-slow-sql/production-scenarios/05-slow-sql/Scenario.java), inspect the `bad` path and the control path. In IntelliJ, set a breakpoint in `exercise` to compare them. Pausing changes the timing.

## Debrief

From the repository root, inspect the recorded samples.

```bash
tail -n 12 production-scenarios/.run/05-slow-sql/samples.tsv
awk -F '\t' '$2=="incident" && ++n<=8' production-scenarios/.run/05-slow-sql/samples.tsv
```

Record the first abnormal signal, the evidence that rules out the alternative above, the owner of the proposed intervention, when you would reverse it and how you would confirm the customer is unblocked. Leave measurements blank until the local run.
