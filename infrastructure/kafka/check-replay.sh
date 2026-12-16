#!/usr/bin/env bash
# Run with Week 08 stopped and no other writers to its topic. Only the temporary in-memory app is changed.
set -euo pipefail
cd "$(dirname "$0")/../../week-08"
[ -f .run/kafka.enabled ] || { echo 'Enable Kafka first' >&2; exit 1; }
[ ! -e .run/eventsourced.pid ] || { echo 'Stop the existing event-sourced app first' >&2; exit 1; }
offset() {
  curl -fsS http://127.0.0.1:9404/metrics | awk '/^kafka_log_end_offset\{.*topic="week08.ledger-events"/ {n+=$2; found=1} END {if(!found)exit 1; print n}'
}
before=$(offset)
bash scripts/start.sh --app eventsourced --storage memory
trap 'bash scripts/stop.sh eventsourced' EXIT
earn() {
  curl -sS --max-time 10 -o /dev/null -w '%{http_code}' -H 'Content-Type: application/json' \
    -d "{\"commandId\":\"kafka-proof\",\"points\":$1}" http://127.0.0.1:20801/api/v1/members/M1/earn
}
[ "$(earn 10)" = 201 ]
[ "$(earn 10)" = 200 ]
[ "$(earn 20)" = 409 ]
bash scripts/stop.sh eventsourced
trap - EXIT
after=$(offset)
echo "Create 201, replay 200, conflict 409. Kafka offset $before -> $after"
[ "$after" -eq "$((before+1))" ]
