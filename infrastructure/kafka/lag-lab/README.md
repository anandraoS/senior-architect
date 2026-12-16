# Kafka consumer lag lab

Run from the repository root with Docker Desktop active. On a fresh checkout, first run `bash infrastructure/kafka/setup.sh` to install the shared stack. Then run

```bash
bash infrastructure/kafka/lag-lab/run.sh
```

Open the [live Grafana dashboard](http://localhost:3000/d/consumer-lag-lab/kafka-consumer-lag-lab?from=now-5m&to=now&refresh=5s). The script prints a fixed-time replay link when it finishes. Use that link after the live window moves on. Prometheus retains the samples according to its configured retention period.

The lab uses the existing broker at kafka:29092. Each invocation creates a new lag-lab-<timestamp> topic and a matching group with the suffix -workers. Each record has a unique numeric order ID. The lab uses a replication factor of one, one-day record retention and no offset resets. Topic metadata can remain after retention. No weekly topics or application groups are changed.

## What to watch

1. The first 20,000 records go to partition 0. Each consumer sleeps 2 ms per record, polls up to 100 at a time and commits after processing. One worker can handle roughly 500 records per second.
2. The topic expands to six partitions. Another 20,000 records arrive evenly across the six partitions. The single consumer still performs the work sequentially, so the backlog grows.
3. Five more Kafka consumers join the same group while the last 60,000 records arrive. Each has its own thread and Kafka client. Look for a brief rebalance followed by six assignments and a falling backlog even while production continues.
4. Once production stops, the extra backlog on partition 0 takes the longest to clear. Increasing partitions does not move old records. Choose partition keys and ordering boundaries deliberately in real applications. This lab distributes independent events by explicit partition.

The producer sends 2,000 records per burst and pauses one second after acknowledgements. Actual rates include broker, commit and sampling overhead. The lab reads log ends, committed offsets and active assignments from Kafka. Its one-shot metrics endpoint runs only during the experiment. The eight-second rate graph smooths bursts. The run passes only after 100,000 unique payloads are validated and the committed offsets add up to 100,000. A rebalance may repeat work, so the unique ID check does not imply exactly-once processing.

To inspect a completed run, use the group printed by the runner in [Kafka UI](http://localhost:8080) or run this command with that group name

```bash
docker compose -f infrastructure/kafka/compose.yaml exec -T -e KAFKA_OPTS= kafka \
  /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server kafka:29092 \
  --describe --group YOUR_GROUP
```

Zero active members is expected once the runner exits. Check each partition's LAG column. Run only one experiment at a time.
