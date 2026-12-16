#!/usr/bin/env bash
# start.sh - starts BookNest in the background (loopback only, port 20101 by default).
#
# Usage (from week-01):
#   bash scripts/start.sh [--heap 512m] [--gc g1|zgc] [--lab] [--leaky] [--vthreads]
#                         [--jfr .run/FILE.jfr] [--gc-log .run/FILE.log] [--port N] [--seed-books N]
#
#   --lab          enable the lab-only endpoints (/lab/*) and the ?engine= search override
#   --leaky        use the intentionally leaking cache (requires --lab)
#   --vthreads     serve requests on Java 21 virtual threads instead of platform threads
#   --gc zgc       generational ZGC (-XX:+UseZGC -XX:+ZGenerational, Java 21 flags); default is G1
#   --jfr FILE     record with Java Flight Recorder (dumped when the JVM exits); FILE must start with .run/
#   --gc-log FILE  write the unified GC log; FILE must start with .run/
#
# SECURITY: a random admin token is generated for every run into .run/admin-token (mode 600) and handed to the JVM
# ONLY through the environment variable BOOKNEST_ADMIN_TOKEN, never on a command line. The token is not printed.
# Be aware that JFR recordings and heap dumps can contain the process environment, and therefore the token: treat
# everything under .run/ as sensitive and delete it after use (bash scripts/reset.sh --yes).
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

HEAP="${BOOKNEST_HEAP:-512m}"
GC="g1"
LAB="false"
LEAKY="false"
VTHREADS="false"
JFR=""
GCLOG=""
PORT="${BOOKNEST_PORT:-20101}"
SEED_BOOKS=""

usage() { sed -n '2,16p' "$0"; }

while [ $# -gt 0 ]; do
  case "$1" in
    --heap) HEAP="${2:?--heap needs a value}"; shift 2 ;;
    --gc) GC="${2:?--gc needs a value}"; shift 2 ;;
    --lab) LAB="true"; shift ;;
    --leaky) LEAKY="true"; shift ;;
    --vthreads) VTHREADS="true"; shift ;;
    --jfr) JFR="${2:?--jfr needs a value}"; shift 2 ;;
    --gc-log) GCLOG="${2:?--gc-log needs a value}"; shift 2 ;;
    --port) PORT="${2:?--port needs a value}"; shift 2 ;;
    --seed-books) SEED_BOOKS="${2:?--seed-books needs a value}"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) usage >&2; die "unknown option: $1" ;;
  esac
done

printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,5}[mMgG]$' || die "--heap must look like 512m or 2g"
case "$GC" in g1|zgc) ;; *) die "--gc must be g1 or zgc" ;; esac
printf '%s' "$PORT" | grep -Eq '^[0-9]{4,5}$' || die "--port must be a number between 1024 and 65535"
if [ "$PORT" -lt 1024 ] || [ "$PORT" -gt 65535 ]; then die "--port must be between 1024 and 65535"; fi
if [ -n "$SEED_BOOKS" ]; then
  printf '%s' "$SEED_BOOKS" | grep -Eq '^[0-9]{1,6}$' || die "--seed-books must be an integer"
  if [ "$SEED_BOOKS" -gt 200000 ]; then die "--seed-books must be at most 200000"; fi
fi
for pair in "jfr:$JFR" "gc-log:$GCLOG"; do
  name="${pair%%:*}"
  value="${pair#*:}"
  if [ -n "$value" ]; then
    printf '%s' "$value" | grep -Eq '^\.run/[A-Za-z0-9._/-]+$' || die "--$name must be a path under .run/ using only letters, digits, . _ / -"
    case "$value" in *..*) die "--$name must not contain '..'" ;; esac
  fi
done
if [ "$LEAKY" = "true" ] && [ "$LAB" != "true" ]; then die "--leaky is a lab-only flawed baseline: add --lab"; fi

require_java21
need_cmd curl
mkdir -p "$RUN_DIR/logs"

if pid="$(app_pid)"; then
  die "BookNest is already running (pid $pid). Stop it first: bash scripts/stop.sh"
fi
rm -f "$RUN_DIR/booknest.pid"
if [ "$(http_status "http://127.0.0.1:$PORT/actuator/health" 2)" != "000" ]; then
  die "port $PORT already answers HTTP: something else is using it. Pick another with --port N"
fi

ensure_jar

new_token() {
  if command -v openssl >/dev/null 2>&1; then
    openssl rand -hex 24
  else
    od -An -N24 -tx1 /dev/urandom | tr -d ' \n'
  fi
}
TOKEN="$(new_token)"
[ -n "$TOKEN" ] || die "could not generate an admin token"
printf '%s' "$TOKEN" > "$RUN_DIR/admin-token"
chmod 600 "$RUN_DIR/admin-token"

JVM_OPTS=("-Xms$HEAP" "-Xmx$HEAP")
if [ -f "$PROJECT_DIR/.run/kafka.enabled" ]; then
  JVM_OPTS+=("-Dlab.kafka.enabled=true")
fi
if [ "$GC" = "zgc" ]; then
  JVM_OPTS+=("-XX:+UseZGC" "-XX:+ZGenerational")
else
  JVM_OPTS+=("-XX:+UseG1GC")
fi
if [ -n "$GCLOG" ]; then
  JVM_OPTS+=("-Xlog:gc*:file=$GCLOG:time,uptime,level,tags")
fi
if [ -n "$JFR" ]; then
  JVM_OPTS+=("-XX:StartFlightRecording=filename=$JFR,settings=profile,dumponexit=true")
fi
APP_ARGS=("--server.port=$PORT")
if [ "$LAB" = "true" ]; then APP_ARGS+=("--booknest.lab.enabled=true"); fi
if [ "$LEAKY" = "true" ]; then APP_ARGS+=("--booknest.cache.mode=leaky"); fi
if [ "$VTHREADS" = "true" ]; then APP_ARGS+=("--spring.threads.virtual.enabled=true"); fi
if [ -n "$SEED_BOOKS" ]; then APP_ARGS+=("--booknest.seed.books=$SEED_BOOKS"); fi

cd "$PROJECT_DIR"
log "starting: heap=$HEAP gc=$GC lab=$LAB leaky=$LEAKY virtual-threads=$VTHREADS port=$PORT"
BOOKNEST_ADMIN_TOKEN="$TOKEN" nohup java "${JVM_OPTS[@]}" -jar target/booknest.jar "${APP_ARGS[@]}" \
  >> "$RUN_DIR/logs/booknest.log" 2>&1 < /dev/null &
echo "$!" > "$RUN_DIR/booknest.pid"
unset TOKEN

BASE_URL="http://127.0.0.1:$PORT"
if wait_ready 90; then
  log "ready: $BASE_URL  (pid $(sed -n '1p' "$RUN_DIR/booknest.pid"), log .run/logs/booknest.log)"
  log "admin token file: .run/admin-token (mode 600; never printed; delete the .run folder when finished)"
  exit 0
fi
if app_pid >/dev/null 2>&1; then
  log "the application did not become ready before the readiness check expired; last log lines:"
else
  log "the JVM exited before the application became ready; last log lines:"
fi
tail -n 20 "$RUN_DIR/logs/booknest.log" >&2 || true
bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
exit 1
