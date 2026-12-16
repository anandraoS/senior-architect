#!/bin/bash
set -eu
cd "$(dirname "$0")"
while read -r topic; do
 docker compose exec -T -e KAFKA_OPTS= kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:29092 --create --if-not-exists --topic "$topic" --partitions 1 --replication-factor 1 </dev/null
done < topics.txt
