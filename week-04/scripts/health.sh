#!/usr/bin/env bash
# health.sh - prints the health of what is running: the tracking runtime (REST, gRPC, TLS) and the courier simulator.
#
# Usage (from week-04):  bash scripts/health.sh
# Output (one key=value per line):
#   runtime=<mvc-platform|mvc-virtual|reactive|none>
#   rest=UP|DOWN       GET /actuator/health of the running runtime (port from .run/port: 20401 or 20404) answers {"status":"UP"}
#   grpc=UP|DOWN|off   TCP connect to 127.0.0.1:20402 (off when the runtime has no gRPC server: reactive or --grpc-off)
#   courier=UP|DOWN    GET http://127.0.0.1:20405/courier/health
#   tls=UP|DOWN|off    GET https://localhost:20403/actuator/health with --cacert .run/tls/parcelpath-localhost.pem (off without --tls)
# Exit status: 0 when everything that is running is UP; 1 when something that is running (or recorded as running) is DOWN;
#              2 when nothing is started (no tracking runtime and no courier simulator in .run/).
# A courier simulator that was never started (start.sh --no-courier) is printed as courier=DOWN but does not make the exit status 1.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  '') ;;
  -h|--help) usage_of "$0"; exit 0 ;;
  *) usage_of "$0" >&2; die "unknown option: $1" ;;
esac

refresh_urls
T_RECORDED="false"; C_RECORDED="false"
[ -f "$TRACKING_PID_FILE" ] && T_RECORDED="true"
[ -f "$COURIER_PID_FILE" ] && C_RECORDED="true"
T_ALIVE="false"; C_ALIVE="false"
if tracking_pid >/dev/null 2>&1; then T_ALIVE="true"; fi
if courier_pid >/dev/null 2>&1; then C_ALIVE="true"; fi

up_body() { # body -> true when it contains "status":"UP"
  printf '%s' "$1" | grep -Eq '"status" *: *"UP"'
}

BAD=0
REST="DOWN"; GRPC="off"; TLS="off"; COURIER="DOWN"

if [ "$T_RECORDED" = "true" ] || [ "$T_ALIVE" = "true" ]; then
  if up_body "$(curl -sS --max-time 3 "$BASE_URL/actuator/health" 2>/dev/null || true)"; then REST="UP"; else REST="DOWN"; BAD=1; fi
  if [ "$GRPC_ENABLED" = "true" ]; then
    if port_in_use "$GRPC_PORT"; then GRPC="UP"; else GRPC="DOWN"; BAD=1; fi
  fi
  if [ "$TLS_ENABLED" = "true" ]; then
    if up_body "$(curl -sS --max-time 3 --cacert "$RUN_DIR/tls/parcelpath-localhost.pem" "$TLS_URL/actuator/health" 2>/dev/null || true)"; then
      TLS="UP"
    else
      TLS="DOWN"; BAD=1
    fi
  fi
fi

if courier_healthy; then
  COURIER="UP"
else
  COURIER="DOWN"
  if [ "$C_RECORDED" = "true" ]; then BAD=1; fi
fi

echo "runtime=$RUNTIME_MODE"
echo "rest=$REST"
echo "grpc=$GRPC"
echo "courier=$COURIER"
echo "tls=$TLS"

if [ "$T_RECORDED" = "false" ] && [ "$T_ALIVE" = "false" ] && [ "$C_RECORDED" = "false" ] && [ "$C_ALIVE" = "false" ] && [ "$COURIER" = "DOWN" ]; then
  echo "nothing is started (start it with: bash scripts/start.sh --lab)" >&2
  exit 2
fi
if [ "$BAD" -ne 0 ]; then
  echo "UNHEALTHY: something that is running is DOWN (logs: .run/logs/tracking.log, .run/logs/courier.log)" >&2
  exit 1
fi
echo "HEALTHY"
exit 0
