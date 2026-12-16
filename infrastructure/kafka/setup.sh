#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
if [ ! -s .env ]; then
  (umask 077; printf 'GRAFANA_ADMIN_PASSWORD=%s\n' "$(openssl rand -hex 24)" > .env)
fi
if [ ! -s exporter.jar ]; then
  curl -fsSL https://repo.maven.apache.org/maven2/io/prometheus/jmx/jmx_prometheus_javaagent/1.0.1/jmx_prometheus_javaagent-1.0.1.jar -o exporter.jar
fi
echo '7d61f737fd661610ccc14aea79764faa1ea94a340cbc8f0029b3d2edea3d80c1  exporter.jar' | shasum -a 256 -c -
if [ -z "$(docker compose ps -q kafka)" ]; then
  docker compose run --rm --no-deps --user root --entrypoint chown kafka appuser /tmp/kraft-combined-logs
fi
docker compose up -d kafka ui prometheus grafana
for i in {1..60}; do
  if curl -fsS http://127.0.0.1:9404/metrics 2>/dev/null | grep 'kafka_log_end_offset' >/dev/null; then
    bash topics.sh
    docker compose up -d --build event-metrics
    exit 0
  fi
  sleep 2
done
echo 'Kafka did not become ready. Check docker compose logs kafka.' >&2
exit 1
