#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
while read -r topic; do
 printf '{"demo":true,"topic":"%s","sentAt":"%s"}\n' "$topic" "$(date -u +%FT%TZ)" | docker compose exec -T -e KAFKA_OPTS= kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server kafka:29092 --topic "$topic"
done < topics.txt
