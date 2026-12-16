#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [ -n "$(docker compose ps --status running -q lag-lab)" ]; then
  echo 'A lag lab is already running. Wait for it to finish.' >&2
  exit 1
fi
docker compose up -d kafka prometheus grafana ui
docker compose kill -s SIGHUP prometheus
docker compose build lag-lab
docker compose up -d --no-deps --force-recreate lag-lab
id=$(docker compose ps -q lag-lab)
echo 'Live dashboard http://localhost:3000/d/consumer-lag-lab/kafka-consumer-lag-lab?from=now-5m&to=now&refresh=5s'
docker logs -f "$id"
test "$(docker inspect --format '{{.State.ExitCode}}' "$id")" = 0
start=$(docker logs "$id" 2>&1 | sed -n 's/^Topic=.*startMs=//p')
end=$(docker logs "$id" 2>&1 | sed -n 's/^PASS .*endMs=//p')
test -n "$start" && test -n "$end"
echo "Replay http://localhost:3000/d/consumer-lag-lab/kafka-consumer-lag-lab?from=$((start-3000))&to=$((end+6000))&refresh=off"
